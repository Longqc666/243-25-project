package com.example.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 仅返回订单展示字段。旧订单沿用原花名、金额和时间。 */
public record Orders(int id, Integer customerId, String customerName, String orderNo, String flowerName,
                     Integer quantity, BigDecimal unitPriceSnapshot, BigDecimal amount, String status,
                     LocalDate deliveryDate, String fulfillmentType, LocalDateTime time,
                     LocalDateTime cancelledAt) {}
