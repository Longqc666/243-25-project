package com.example.entity;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单明细。对应表 order_item。
 * unitPriceSnapshot 是下单时的单价快照（B-08），写入后不再随花束改价变化。
 */
public class OrderItem {

    private Integer id;

    private Integer orderId;

    private Integer flowerId;

    /** 花束名称快照，避免改名后历史订单显示错误 */
    private String flowerNameSnapshot;

    /** 成交单价快照（元/束） */
    private BigDecimal unitPriceSnapshot;

    /** 数量（束），1—99 */
    private Integer quantity;

    /** 行金额 = unitPriceSnapshot × quantity */
    private BigDecimal amount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public Integer getFlowerId() {
        return flowerId;
    }

    public void setFlowerId(Integer flowerId) {
        this.flowerId = flowerId;
    }

    public String getFlowerNameSnapshot() {
        return flowerNameSnapshot;
    }

    public void setFlowerNameSnapshot(String flowerNameSnapshot) {
        this.flowerNameSnapshot = flowerNameSnapshot;
    }

    public BigDecimal getUnitPriceSnapshot() {
        return unitPriceSnapshot;
    }

    public void setUnitPriceSnapshot(BigDecimal unitPriceSnapshot) {
        this.unitPriceSnapshot = unitPriceSnapshot;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
