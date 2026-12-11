package com.example.entity;

/**
 * 顾客详情页的读模型：在花束基础字段上补商家名称。
 *
 * <p>状态、场景、最早送达日期等字段已在 {@link Flower} 中定义，这里不再重复声明，
 * 避免同名字段把父类属性遮住导致 MyBatis 映射和 JSON 序列化取错值。</p>
 */
public class FlowerCatalogEntry extends Flower {
    private String merchantName;

    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = merchantName;
    }
}
