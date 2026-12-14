package com.example.service;

import com.example.dto.FlowerSnapshot;
import com.example.dto.PlaceOrderRequest;
import com.example.entity.Order;
import com.example.entity.OrderItem;
import com.example.entity.StockChange;
import com.example.exception.CustomException;
import com.example.mapper.OrderMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 下单服务的单元测试：库存条件扣减、幂等、快照与越权。
 * 用 Mockito 隔离数据库，不依赖 MySQL；真实并发与事务回滚由联调环境验证。
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderMapper orderMapper;

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-13T16:00:00Z"),
            ZoneId.of("Asia/Shanghai"));
    private OrderService orderService;

    private PlaceOrderRequest request;
    private FlowerSnapshot flower;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderMapper, CLOCK);
        request = new PlaceOrderRequest();
        request.setFlowerId(1);
        request.setQuantity(2);
        request.setDeliveryDate(LocalDate.now().plusDays(1));
        request.setFulfillmentType("SELF_PICKUP");
        request.setIdempotencyKey("K-001");

        flower = new FlowerSnapshot();
        flower.setId(1);
        flower.setName("香槟玫瑰 11 枝");
        flower.setPrice(new BigDecimal("199.00"));
        flower.setStock(5);
        flower.setStatus("ON_SHELF");
        flower.setVersion(0);
    }

    @Test
    void placeOrder_success_deductsStockAndSnapshotsPrice() {
        when(orderMapper.selectByCustomerAndKey(10, "K-001")).thenReturn(null);
        when(orderMapper.selectFlower(1)).thenReturn(flower);
        when(orderMapper.deductStock(1, 2, 0)).thenReturn(1);

        Order order = orderService.placeOrder(request, 10);

        assertEquals("VALID", order.getStatus());
        assertEquals(0, new BigDecimal("398.00").compareTo(order.getTotalAmount()));
        assertEquals(10, order.getCustomerId());

        ArgumentCaptor<OrderItem> itemCaptor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderMapper).insertItem(itemCaptor.capture());
        OrderItem item = itemCaptor.getValue();
        assertEquals(2, item.getQuantity());
        assertEquals(0, new BigDecimal("199.00").compareTo(item.getUnitPriceSnapshot()));
        assertEquals(0, new BigDecimal("398.00").compareTo(item.getAmount()));
        assertEquals("香槟玫瑰 11 枝", item.getFlowerNameSnapshot());

        ArgumentCaptor<StockChange> changeCaptor = ArgumentCaptor.forClass(StockChange.class);
        verify(orderMapper).insertStockChange(changeCaptor.capture());
        assertEquals(-2, changeCaptor.getValue().getDelta());
        assertEquals("PLACE_ORDER", changeCaptor.getValue().getReason());
    }

    @Test
    void placeOrder_hitsIdempotencyKey_returnsExistingWithoutDeducting() {
        Order existing = new Order();
        existing.setId(99);
        existing.setOrderNo("SO202612120001");
        when(orderMapper.selectByCustomerAndKey(10, "K-001")).thenReturn(existing);

        Order result = orderService.placeOrder(request, 10);

        assertEquals(99, result.getId());
        verify(orderMapper, never()).deductStock(anyInt(), anyInt(), anyInt());
        verify(orderMapper, never()).insertOrder(any());
        verify(orderMapper, never()).insertItem(any());
    }

    @Test
    void placeOrder_insufficientStock_rejectsWithoutWriting() {
        flower.setStock(1);
        when(orderMapper.selectByCustomerAndKey(10, "K-001")).thenReturn(null);
        when(orderMapper.selectFlower(1)).thenReturn(flower);

        assertThrows(CustomException.class, () -> orderService.placeOrder(request, 10));

        verify(orderMapper, never()).deductStock(anyInt(), anyInt(), anyInt());
        verify(orderMapper, never()).insertOrder(any());
    }

    @Test
    void placeOrder_offShelf_rejects() {
        flower.setStatus("OFF_SHELF");
        when(orderMapper.selectByCustomerAndKey(10, "K-001")).thenReturn(null);
        when(orderMapper.selectFlower(1)).thenReturn(flower);

        assertThrows(CustomException.class, () -> orderService.placeOrder(request, 10));
        verify(orderMapper, never()).deductStock(anyInt(), anyInt(), anyInt());
    }

    @Test
    void placeOrder_conditionalUpdateMissed_rollsBackByNotWriting() {
        when(orderMapper.selectByCustomerAndKey(10, "K-001")).thenReturn(null);
        when(orderMapper.selectFlower(1)).thenReturn(flower);
        when(orderMapper.deductStock(1, 2, 0)).thenReturn(0);

        assertThrows(CustomException.class, () -> orderService.placeOrder(request, 10));

        verify(orderMapper, never()).insertOrder(any());
        verify(orderMapper, never()).insertStockChange(any());
    }

    @Test
    void placeOrder_quantityOutOfRange_rejects() {
        request.setQuantity(100);

        assertThrows(CustomException.class, () -> orderService.placeOrder(request, 10));
        verify(orderMapper, never()).selectByCustomerAndKey(anyInt(), anyString());
    }

    @Test
    void detail_otherCustomersOrder_isRejected() {
        Order other = new Order();
        other.setId(7);
        other.setCustomerId(9);
        when(orderMapper.selectById(7)).thenReturn(other);

        assertThrows(CustomException.class, () -> orderService.detail(10, 7));
        verify(orderMapper, never()).selectItems(anyInt());
    }

    @Test
    void cancel_success_releasesStockWritesChangeAndLog() {
        Order valid = order(7, 10, "VALID");
        Order cancelled = order(7, 10, "CANCELLED");
        when(orderMapper.selectByCustomerAndCancelKey(10, "CK-1")).thenReturn(null);
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(valid);
        when(orderMapper.selectById(7)).thenReturn(cancelled);
        when(orderMapper.cancel(eq(7), eq(10), eq("CK-1"), any())).thenReturn(1);

        OrderItem item = new OrderItem();
        item.setFlowerId(1);
        item.setQuantity(2);
        when(orderMapper.selectItems(7)).thenReturn(java.util.List.of(item));

        when(orderMapper.lockStock(1)).thenReturn(3);
        when(orderMapper.releaseStock(1, 2)).thenReturn(1);
        when(orderMapper.insertStockChange(any())).thenReturn(1);
        when(orderMapper.insertStatusLog(eq(7), eq("VALID"), eq("CANCELLED"), eq(10), any())).thenReturn(1);

        Order result = orderService.cancelOrder(7, 10, "CK-1");

        assertEquals("CANCELLED", result.getStatus());
        verify(orderMapper).releaseStock(1, 2);

        ArgumentCaptor<StockChange> change = ArgumentCaptor.forClass(StockChange.class);
        verify(orderMapper).insertStockChange(change.capture());
        assertEquals("RELEASE", change.getValue().getChangeType());
        assertEquals(2, change.getValue().getDelta());
        assertEquals(3, change.getValue().getBeforeQty());
        assertEquals(5, change.getValue().getAfterQty());
        assertEquals(10, change.getValue().getOperatorId());
        assertEquals("CANCEL_ORDER", change.getValue().getReason());

        verify(orderMapper).insertStatusLog(eq(7), eq("VALID"), eq("CANCELLED"), eq(10), any());
    }

    @Test
    void cancel_sameCancelKey_returnsExistingWithoutReleasingAgain() {
        Order cancelled = order(7, 10, "CANCELLED");
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(cancelled);
        when(orderMapper.selectByCustomerAndCancelKey(10, "CK-1")).thenReturn(cancelled);

        Order result = orderService.cancelOrder(7, 10, "CK-1");

        assertEquals("CANCELLED", result.getStatus());
        verify(orderMapper, never()).cancel(anyInt(), anyInt(), anyString(), any());
        verify(orderMapper, never()).releaseStock(anyInt(), anyInt());
    }

    @Test
    void cancel_otherCustomersOrder_isRejected() {
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(null);

        CustomException error = assertThrows(CustomException.class, () -> orderService.cancelOrder(7, 10, "CK-1"));

        assertEquals("403", error.getCode());
        verify(orderMapper, never()).cancel(anyInt(), anyInt(), anyString(), any());
        verify(orderMapper, never()).releaseStock(anyInt(), anyInt());
    }

    @Test
    void cancel_alreadyCancelledWithNewKey_isRejected() {
        when(orderMapper.selectByCustomerAndCancelKey(10, "CK-2")).thenReturn(null);
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(order(7, 10, "CANCELLED"));

        CustomException error = assertThrows(CustomException.class, () -> orderService.cancelOrder(7, 10, "CK-2"));

        assertEquals("409", error.getCode());
        verify(orderMapper, never()).releaseStock(anyInt(), anyInt());
    }

    @Test
    void cancel_conditionalUpdateMissed_rejectsWithoutRelease() {
        when(orderMapper.selectByCustomerAndCancelKey(10, "CK-1")).thenReturn(null);
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(order(7, 10, "VALID"));
        when(orderMapper.cancel(eq(7), eq(10), eq("CK-1"), any())).thenReturn(0);

        assertThrows(CustomException.class, () -> orderService.cancelOrder(7, 10, "CK-1"));

        verify(orderMapper, never()).releaseStock(anyInt(), anyInt());
        verify(orderMapper, never()).insertStatusLog(anyInt(), anyString(), anyString(), anyInt(), any());
    }

    @Test
    void cancel_blankKey_isRejectedBeforeQuery() {
        assertThrows(CustomException.class, () -> orderService.cancelOrder(7, 10, "  "));
        verify(orderMapper, never()).selectByCustomerAndCancelKey(anyInt(), anyString());
    }

    @Test
    void cancel_sameCustomerKeyBoundToDifferentOrder_isRejected() {
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(order(7, 10, "VALID"));
        when(orderMapper.selectByCustomerAndCancelKey(10, "CK-1")).thenReturn(order(8, 10, "CANCELLED"));
        CustomException error = assertThrows(CustomException.class,
                () -> orderService.cancelOrder(7, 10, "CK-1"));
        assertEquals("403", error.getCode());
        verify(orderMapper, never()).cancel(anyInt(), anyInt(), anyString(), any());
    }

    @Test
    void cancel_replayAfterCutoff_returnsOriginalTime() {
        Order original = order(7, 10, "CANCELLED");
        original.setDeliveryDate(LocalDate.now(CLOCK));
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(original);
        when(orderMapper.selectByCustomerAndCancelKey(10, "CK-1")).thenReturn(original);
        Order result = orderService.cancelOrder(7, 10, "CK-1");
        assertEquals(original.getCancelledAt(), result.getCancelledAt());
        verify(orderMapper, never()).releaseStock(anyInt(), anyInt());
    }

    @Test
    void cancel_atShanghaiMidnight_rejectsNewRequest() {
        Order valid = order(7, 10, "VALID");
        valid.setDeliveryDate(LocalDate.of(2026, 12, 14));
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(valid);
        CustomException error = assertThrows(CustomException.class,
                () -> orderService.cancelOrder(7, 10, "CK-1"));
        assertEquals("409", error.getCode());
        assertEquals("该订单已超出可取消时间", error.getMsg());
        verify(orderMapper, never()).cancel(anyInt(), anyInt(), anyString(), any());
    }

    @Test
    void cancel_concurrentKeyConflict_doesNotReturnAnotherOrder() {
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(order(7, 10, "VALID"));
        when(orderMapper.cancel(eq(7), eq(10), eq("CK-1"), any()))
                .thenThrow(new DuplicateKeyException("conflict"));
        CustomException error = assertThrows(CustomException.class,
                () -> orderService.cancelOrder(7, 10, "CK-1"));
        assertEquals("403", error.getCode());
        verify(orderMapper, never()).releaseStock(anyInt(), anyInt());
    }

    private void stubCancellation() {
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(order(7, 10, "VALID"));
        when(orderMapper.cancel(eq(7), eq(10), eq("CK-1"), any())).thenReturn(1);
        OrderItem item = new OrderItem();
        item.setFlowerId(1);
        item.setQuantity(2);
        when(orderMapper.selectItems(7)).thenReturn(java.util.List.of(item));
        when(orderMapper.lockStock(1)).thenReturn(3);
    }

    @Test
    void cancel_missingItem_rejectsOrderWithoutRelease() {
        when(orderMapper.lockOwnedOrder(7, 10)).thenReturn(order(7, 10, "VALID"));
        when(orderMapper.cancel(eq(7), eq(10), eq("CK-1"), any())).thenReturn(1);
        when(orderMapper.selectItems(7)).thenReturn(java.util.List.of());
        assertThrows(CustomException.class, () -> orderService.cancelOrder(7, 10, "CK-1"));
        verify(orderMapper, never()).releaseStock(anyInt(), anyInt());
    }

    @Test
    void cancel_zeroReleasedRows_throwsBeforeChange() {
        stubCancellation();
        when(orderMapper.releaseStock(1, 2)).thenReturn(0);
        assertThrows(CustomException.class, () -> orderService.cancelOrder(7, 10, "CK-1"));
        verify(orderMapper, never()).insertStockChange(any());
    }

    @Test
    void cancel_missingStockChange_throwsBeforeStatusLog() {
        stubCancellation();
        when(orderMapper.releaseStock(1, 2)).thenReturn(1);
        when(orderMapper.insertStockChange(any())).thenReturn(0);
        assertThrows(CustomException.class, () -> orderService.cancelOrder(7, 10, "CK-1"));
        verify(orderMapper, never()).insertStatusLog(anyInt(), anyString(), anyString(), anyInt(), any());
    }

    @Test
    void cancel_missingStatusLog_throwsForRollback() {
        stubCancellation();
        when(orderMapper.releaseStock(1, 2)).thenReturn(1);
        when(orderMapper.insertStockChange(any())).thenReturn(1);
        when(orderMapper.insertStatusLog(eq(7), eq("VALID"), eq("CANCELLED"), eq(10), any())).thenReturn(0);
        assertThrows(CustomException.class, () -> orderService.cancelOrder(7, 10, "CK-1"));
    }

    private Order order(int id, int customerId, String status) {
        Order order = new Order();
        order.setId(id);
        order.setCustomerId(customerId);
        order.setStatus(status);
        order.setDeliveryDate(LocalDate.now(CLOCK).plusDays(1));
        if ("CANCELLED".equals(status)) {
            order.setCancelledAt(LocalDateTime.now(CLOCK).minusMinutes(1));
        }
        return order;
    }
}
