package com.example.service;

import com.example.dto.FlowerSnapshot;
import com.example.dto.OrderDetailVO;
import com.example.dto.PlaceOrderRequest;
import com.example.entity.Order;
import com.example.entity.OrderItem;
import com.example.entity.StockChange;
import com.example.exception.CustomException;
import com.example.mapper.OrderMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 预订下单（FR-05 / UC-03）与我的订单（FR-06 / UC-08）。
 * <p>
 * 事务边界：扣库存、写订单、写明细、写库存流水在同一事务内，任一步失败整体回滚。
 * 幂等顺序：先按幂等键判重，再做业务校验与扣减（与顺序图 v0.3 的 M3 → M5 一致）。
 */
@Service
public class OrderService {

    public static final String STATUS_VALID = "VALID";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String FLOWER_ON_SHELF = "ON_SHELF";
    private static final String CHANGE_PLACE_ORDER = "PLACE_ORDER";
    private static final String CHANGE_CANCEL_ORDER = "CANCEL_ORDER";
    /** stock_change.change_type 的取值，数据库 CHECK 只允许 RESERVE / RELEASE / ADJUST */
    private static final String CHANGE_TYPE_RESERVE = "RESERVE";
    private static final String CHANGE_TYPE_RELEASE = "RELEASE";
    private static final DateTimeFormatter ORDER_NO_TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderMapper orderMapper;
    private final Clock clock;

    @Autowired
    public OrderService(OrderMapper orderMapper) {
        this(orderMapper, Clock.system(ZoneId.of("Asia/Shanghai")));
    }

    OrderService(OrderMapper orderMapper, Clock clock) {
        this.orderMapper = orderMapper;
        this.clock = clock;
    }

    @Transactional(rollbackFor = Exception.class)
    public Order placeOrder(PlaceOrderRequest req, Integer customerId) {
        validateRequest(req, customerId);

        // M3 幂等判重：命中即返回首单，不再校验库存、不再扣减
        Order existing = orderMapper.selectByCustomerAndKey(customerId, req.getIdempotencyKey());
        if (existing != null) {
            return existing;
        }

        FlowerSnapshot flower = orderMapper.selectFlower(req.getFlowerId());
        if (flower == null) {
            throw new CustomException("花束不存在");
        }
        if (!FLOWER_ON_SHELF.equals(flower.getStatus())) {
            throw new CustomException("花束已下架，无法预订");
        }
        if (flower.getStock() == null || flower.getStock() < req.getQuantity()) {
            throw new CustomException("库存不足，当前仅剩 " + (flower.getStock() == null ? 0 : flower.getStock()) + " 束");
        }

        // M6 条件扣减：上架 + 余量 + 版本，三条件不满足均影响 0 行
        int stockBefore = flower.getStock();
        int updated = orderMapper.deductStock(flower.getId(), req.getQuantity(), flower.getVersion());
        if (updated == 0) {
            throw new CustomException("该花束刚刚被订走或已变更，请刷新后重试");
        }

        BigDecimal unitPrice = flower.getPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal amount = unitPrice.multiply(BigDecimal.valueOf(req.getQuantity()))
                .setScale(2, RoundingMode.HALF_UP);

        Order order = new Order();
        order.setOrderNo(nextOrderNo());
        order.setCustomerId(customerId);
        order.setStatus(STATUS_VALID);
        order.setTotalAmount(amount);
        order.setDeliveryDate(req.getDeliveryDate());
        order.setFulfillmentType(req.getFulfillmentType());
        order.setIdempotencyKey(req.getIdempotencyKey());
        order.setCreatedAt(LocalDateTime.now());
        orderMapper.insertOrder(order);

        OrderItem item = new OrderItem();
        item.setOrderId(order.getId());
        item.setFlowerId(flower.getId());
        item.setFlowerNameSnapshot(flower.getName());
        item.setUnitPriceSnapshot(unitPrice);
        item.setQuantity(req.getQuantity());
        item.setAmount(amount);
        item.setCreatedAt(LocalDateTime.now());
        orderMapper.insertItem(item);

        StockChange change = new StockChange();
        change.setFlowerId(flower.getId());
        change.setOrderId(order.getId());
        change.setChangeType(CHANGE_TYPE_RESERVE);
        change.setDelta(-req.getQuantity());
        change.setBeforeQty(stockBefore);
        change.setAfterQty(stockBefore - req.getQuantity());
        change.setOperatorId(customerId);
        change.setReason(CHANGE_PLACE_ORDER);
        change.setCreatedAt(LocalDateTime.now());
        orderMapper.insertStockChange(change);

        return order;
    }

    @Transactional(readOnly = true)
    public PageInfo<Order> myOrders(Integer customerId, String status, Integer pageNum, Integer pageSize) {
        int page = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        PageHelper.startPage(page, size);
        List<Order> list = orderMapper.selectByCustomer(customerId, status);
        return PageInfo.of(list);
    }

    @Transactional(readOnly = true)
    public OrderDetailVO detail(Integer customerId, Integer orderId) {
        Order order = orderMapper.selectById(orderId);
        // 统一提示，不暴露订单是否存在（NFR-03）
        if (order == null || !order.getCustomerId().equals(customerId)) {
            throw new CustomException("订单不存在或无权查看");
        }
        return new OrderDetailVO(order, orderMapper.selectItems(orderId));
    }

    /**
     * 取消订单（FR-07 / UC-04）：仅本人、仅有效订单；同一取消键幂等，
     * 状态更新、库存回补、库存流水与状态日志在同一事务内完成。
     */
    @Transactional(rollbackFor = Exception.class)
    public Order cancelOrder(Integer orderId, Integer customerId, String cancelIdempotencyKey) {
        if (orderId == null || orderId < 1) {
            throw new CustomException("订单编号无效", "400");
        }
        String key = cancelIdempotencyKey == null ? null : cancelIdempotencyKey.trim();
        if (key == null || key.isEmpty() || key.length() > 64 || key.getBytes(StandardCharsets.UTF_8).length > 128) {
            throw new CustomException("缺少或非法的取消幂等键", "400");
        }
        if (customerId == null) {
            throw new CustomException("未登录：缺少顾客身份", "401");
        }

        // 先锁定本人订单。同一订单的第二次取消等待第一笔事务提交后再判重。
        Order order = orderMapper.lockOwnedOrder(orderId, customerId);
        if (order == null) {
            throw denied();
        }
        Order replayed = orderMapper.selectByCustomerAndCancelKey(customerId, key);
        if (replayed != null) {
            if (!orderId.equals(replayed.getId()) || !customerId.equals(replayed.getCustomerId())
                    || !STATUS_CANCELLED.equals(replayed.getStatus()) || replayed.getCancelledAt() == null) {
                throw denied();
            }
            // 首次成功后即使已过送达日，仍返回原取消时间。
            return replayed;
        }
        if (STATUS_CANCELLED.equals(order.getStatus())) {
            throw new CustomException("订单已取消", "409");
        }
        if (!STATUS_VALID.equals(order.getStatus()) || order.getDeliveryDate() == null) {
            throw new CustomException("当前状态不可取消", "409");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!now.toLocalDate().isBefore(order.getDeliveryDate())) {
            throw new CustomException("该订单已超出可取消时间", "409");
        }
        try {
            if (orderMapper.cancel(orderId, customerId, key, now) != 1) {
                throw new CustomException("订单状态已变化，请刷新后重试", "409");
            }
        } catch (DuplicateKeyException conflict) {
            // 同一顾客并发对两笔订单使用同一键时，不能返回另一笔订单。
            throw denied();
        }

        List<OrderItem> items = orderMapper.selectItems(orderId);
        if (items.size() != 1) {
            throw new CustomException("订单明细不完整，无法取消", "409");
        }
        OrderItem item = items.get(0);
        Integer quantity = item.getQuantity();
        if (item.getFlowerId() == null || quantity == null || quantity < 1) {
            throw new CustomException("订单明细无效，无法取消", "409");
        }

        // 同一花束的其他订单可能同时下单或取消。持有行锁直到流水、日志提交。
        Integer before = orderMapper.lockStock(item.getFlowerId());
        if (before == null || before < 0 || before > Integer.MAX_VALUE - quantity) {
            throw new CustomException("无法回补库存，请稍后重试");
        }
        requireOne(orderMapper.releaseStock(item.getFlowerId(), quantity));
        StockChange change = new StockChange();
        change.setFlowerId(item.getFlowerId());
        change.setOrderId(orderId);
        change.setChangeType(CHANGE_TYPE_RELEASE);
        change.setDelta(quantity);
        change.setBeforeQty(before);
        change.setAfterQty(before + quantity);
        change.setOperatorId(customerId);
        change.setReason(CHANGE_CANCEL_ORDER);
        change.setCreatedAt(now);
        requireOne(orderMapper.insertStockChange(change));
        requireOne(orderMapper.insertStatusLog(orderId, STATUS_VALID, STATUS_CANCELLED, customerId, now));
        return orderMapper.selectById(orderId);
    }

    private static void requireOne(int affected) {
        if (affected != 1) {
            throw new CustomException("取消失败，请稍后重试");
        }
    }

    private static CustomException denied() {
        return new CustomException("订单不存在或无权操作", "403");
    }

    private void validateRequest(PlaceOrderRequest req, Integer customerId) {        if (customerId == null) {
            throw new CustomException("未登录：缺少顾客身份");
        }
        if (req == null || req.getFlowerId() == null) {
            throw new CustomException("缺少花束标识");
        }
        Integer qty = req.getQuantity();
        if (qty == null || qty < 1 || qty > 99) {
            throw new CustomException("数量应为 1—99 的整数");
        }
        if (req.getDeliveryDate() == null) {
            throw new CustomException("缺少送达日期");
        }
        LocalDate today = LocalDate.now();
        if (!req.getDeliveryDate().isAfter(today)) {
            throw new CustomException("送达日期应晚于今天");
        }
        if (req.getDeliveryDate().isAfter(today.plusDays(30))) {
            throw new CustomException("送达日期不能超过 30 天");
        }
        String type = req.getFulfillmentType();
        if (!"SELF_PICKUP".equals(type) && !"DELIVERY".equals(type)) {
            throw new CustomException("履约方式应为自提或配送");
        }
        if (req.getIdempotencyKey() == null || req.getIdempotencyKey().isBlank()
                || req.getIdempotencyKey().length() > 64) {
            throw new CustomException("缺少或非法的幂等键");
        }
    }

    private String nextOrderNo() {
        return "SO" + LocalDateTime.now().format(ORDER_NO_TS)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }
}
