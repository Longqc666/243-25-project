package com.example.dto;

import com.example.entity.Order;
import com.example.entity.OrderItem;

import java.util.List;

/**
 * 我的订单详情：订单头 + 明细。
 */
public class OrderDetailVO {

    private Order order;

    private List<OrderItem> items;

    public OrderDetailVO() {
    }

    public OrderDetailVO(Order order, List<OrderItem> items) {
        this.order = order;
        this.items = items;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void setItems(List<OrderItem> items) {
        this.items = items;
    }
}
