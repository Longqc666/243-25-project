package com.example.entity;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * 库存变更流水。对应表 stock_change。
 * 只追加：下单扣减 delta 为负、取消回补为正。
 */
public class StockChange {

    private Integer id;

    private Integer flowerId;

    private Integer orderId;

    /** 变更类型：RESERVE / RELEASE / ADJUST，对应 stock_change.change_type */
    private String changeType;

    /** 变更前数量 */
    private Integer beforeQty;

    /** 变更后数量 */
    private Integer afterQty;

    /** 操作人 id（下单/取消时的顾客，商家调整时的员工） */
    private Integer operatorId;

    /** 变化量：扣减为负、回补为正 */
    private Integer delta;

    /** 变更原因：PLACE_ORDER / CANCEL_ORDER / MERCHANT_ADJUST */
    private String reason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getFlowerId() {
        return flowerId;
    }

    public void setFlowerId(Integer flowerId) {
        this.flowerId = flowerId;
    }

    public Integer getOrderId() {
        return orderId;
    }

    public void setOrderId(Integer orderId) {
        this.orderId = orderId;
    }

    public String getChangeType() {
        return changeType;
    }

    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }

    public Integer getBeforeQty() {
        return beforeQty;
    }

    public void setBeforeQty(Integer beforeQty) {
        this.beforeQty = beforeQty;
    }

    public Integer getAfterQty() {
        return afterQty;
    }

    public void setAfterQty(Integer afterQty) {
        this.afterQty = afterQty;
    }

    public Integer getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Integer operatorId) {
        this.operatorId = operatorId;
    }

    public Integer getDelta() {
        return delta;
    }

    public void setDelta(Integer delta) {
        this.delta = delta;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
