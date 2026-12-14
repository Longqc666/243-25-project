package com.example.mapper;

import com.example.dto.FlowerSnapshot;
import com.example.entity.Order;
import com.example.entity.OrderItem;
import com.example.entity.StockChange;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderMapper {

    /** 幂等查询：同一顾客 + 同一幂等键只应有一单 */
    Order selectByCustomerAndKey(@Param("customerId") Integer customerId,
                                 @Param("idempotencyKey") String idempotencyKey);

    Order lockOwnedOrder(@Param("id") Integer id, @Param("customerId") Integer customerId);

    /** 取消幂等查询：同一顾客 + 同一取消键只应产生一次取消效果 */
    Order selectByCustomerAndCancelKey(@Param("customerId") Integer customerId,
                                       @Param("cancelIdempotencyKey") String cancelIdempotencyKey);

    /** 读取花束快照（价格、剩余量、状态、版本），用于校验与快照 */
    FlowerSnapshot selectFlower(@Param("flowerId") Integer flowerId);

    /**
     * 条件扣减：只在上架、剩余量足够、版本一致时生效。
     * 返回 0 表示条件未命中（库存不足 / 下架 / 版本冲突）。
     */
    int deductStock(@Param("flowerId") Integer flowerId,
                    @Param("quantity") Integer quantity,
                    @Param("version") Integer version);

    int insertOrder(Order order);

    int insertItem(OrderItem item);

    int insertStockChange(StockChange change);

    Order selectById(@Param("id") Integer id);

    List<Order> selectByCustomer(@Param("customerId") Integer customerId,
                                 @Param("status") String status);

    List<OrderItem> selectItems(@Param("orderId") Integer orderId);

    /** 条件取消：仅本人、仅有效、未写入过取消键时才成功；返回 0 表示条件未命中 */
    int cancel(@Param("id") Integer id,
               @Param("customerId") Integer customerId,
               @Param("cancelIdempotencyKey") String cancelIdempotencyKey,
               @Param("cancelledAt") LocalDateTime cancelledAt);

    Integer lockStock(@Param("flowerId") Integer flowerId);

    /** 取消回补库存，版本 +1 */
    int releaseStock(@Param("flowerId") Integer flowerId, @Param("quantity") Integer quantity);

    /** 追加订单状态日志 */
    int insertStatusLog(@Param("orderId") Integer orderId,
                        @Param("fromStatus") String fromStatus,
                        @Param("toStatus") String toStatus,
                        @Param("operatorId") Integer operatorId,
                        @Param("createdAt") LocalDateTime createdAt);
}
