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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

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

    @InjectMocks
    private OrderService orderService;

    private PlaceOrderRequest request;
    private FlowerSnapshot flower;

    @BeforeEach
    void setUp() {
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
}
