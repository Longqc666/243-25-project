package com.example.dto;

import java.math.BigDecimal;

/**
 * 下单时读取的花束快照（含乐观锁版本）。
 * 只用于校验与快照，不直接暴露给前端。
 */
public class FlowerSnapshot {

    private Integer id;

    private String name;

    private BigDecimal price;

    private Integer stock;

    private String status;

    private Integer version;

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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
