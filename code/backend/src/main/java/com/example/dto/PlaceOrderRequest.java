package com.example.dto;

import java.time.LocalDate;

/**
 * 下单请求。customerId 不在此处：一律取自登录态（见 CurrentUser）。
 */
public class PlaceOrderRequest {

    private Integer flowerId;

    private Integer quantity;

    private LocalDate deliveryDate;

    /** SELF_PICKUP / DELIVERY */
    private String fulfillmentType;

    /** 客户端生成的幂等键 */
    private String idempotencyKey;

    public Integer getFlowerId() {
        return flowerId;
    }

    public void setFlowerId(Integer flowerId) {
        this.flowerId = flowerId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public LocalDate getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(LocalDate deliveryDate) {
        this.deliveryDate = deliveryDate;
    }

    public String getFulfillmentType() {
        return fulfillmentType;
    }

    public void setFulfillmentType(String fulfillmentType) {
        this.fulfillmentType = fulfillmentType;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }
}
