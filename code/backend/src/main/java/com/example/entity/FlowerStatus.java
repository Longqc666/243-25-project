package com.example.entity;

/**
 * 花束上下架状态，与 {@code flower.status} 的 VARCHAR 值一一对应。
 *
 * <p>发布默认 {@link #OFF_SHELF}；只有 {@link #ON_SHELF} 且库存大于 0 的花束才会出现在顾客检索中。</p>
 */
public enum FlowerStatus {
    /** 待上架 / 已下架，顾客不可见。 */
    OFF_SHELF,
    /** 已上架，顾客可见（库存大于 0 时才可被检索和下单）。 */
    ON_SHELF
}
