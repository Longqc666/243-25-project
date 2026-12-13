package com.example.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 花朵（花束）商品。
 *
 * <p>字段与 {@code database/migration_v2.sql} 中的 {@code flower} 表对齐：
 * 商家归属用 {@code employee.id}，{@code stock} 表示“可预订数量”，
 * 上下架状态由发布/上架/下架接口维护，不接受前端直接传值。</p>
 */
public class Flower {
    private Integer id;

    private String name;

    private String meaning;

    private BigDecimal price;

    /** 可预订数量 */
    private Integer stock;

    private String image;

    /** 商家归属，取当前登录员工的 employee.id */
    private Integer merchantId;

    /** 所属商家名称，仅查询时联表带出，不是 flower 表字段 */
    private String merchantName;

    private FlowerStatus status;

    /** 花材分类：玫瑰、百合、向日葵…… */
    private String category;

    /** 适用场景：表白、道歉、祝福…… */
    private String occasion;

    private String color;

    /** 节日档期，例如情人节、母亲节 */
    private String festival;

    /** 最早可送达日期 */
    private LocalDate earliestDeliveryDate;

    /** 上架时间；下架后保留最后一次上架时间 */
    private LocalDateTime listedAt;

    /** 乐观锁版本号，每次更新 +1 */
    private Long version;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMeaning() {
        return meaning;
    }

    public void setMeaning(String meaning) {
        this.meaning = meaning;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    public Integer getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(Integer merchantId) {
        this.merchantId = merchantId;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = merchantName;
    }

    public FlowerStatus getStatus() {
        return status;
    }

    public void setStatus(FlowerStatus status) {
        this.status = status;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getOccasion() {
        return occasion;
    }

    public void setOccasion(String occasion) {
        this.occasion = occasion;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getFestival() {
        return festival;
    }

    public void setFestival(String festival) {
        this.festival = festival;
    }

    public LocalDate getEarliestDeliveryDate() {
        return earliestDeliveryDate;
    }

    public void setEarliestDeliveryDate(LocalDate earliestDeliveryDate) {
        this.earliestDeliveryDate = earliestDeliveryDate;
    }

    public LocalDateTime getListedAt() {
        return listedAt;
    }

    public void setListedAt(LocalDateTime listedAt) {
        this.listedAt = listedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
