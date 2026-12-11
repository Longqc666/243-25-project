package com.example.common;

import java.util.List;

/**
 * 发布、检索、详情共用的字段取值域。
 *
 * <p>与 {@code database/README.md} 的「字段值域」保持一致：前端下拉、迁移脚本、
 * 这里三处要同时改。发布时后端按本表校验，避免前端自由输入写出检索对不上的值。</p>
 */
public final class FlowerDictionary {

    private FlowerDictionary() {
    }

    /** 花材分类，与演示数据中的存量值保持一致。 */
    public static final List<String> CATEGORIES = List.of(
            "玫瑰", "百合", "向日葵", "郁金香", "康乃馨", "满天星", "绣球", "洋桔梗", "紫罗兰", "其他");

    /** 颜色统一存全称，检索按包含匹配。 */
    public static final List<String> COLORS = List.of(
            "红色", "白色", "黄色", "粉色", "紫色", "蓝色", "橙色");

    /** 适用场景。 */
    public static final List<String> OCCASIONS = List.of(
            "表白", "道歉", "祝福", "生日", "纪念日", "探望", "商务", "其他");

    public static boolean isValidCategory(String value) {
        return value == null || CATEGORIES.contains(value);
    }

    public static boolean isValidColor(String value) {
        return value == null || COLORS.contains(value);
    }

    public static boolean isValidOccasion(String value) {
        return value == null || OCCASIONS.contains(value);
    }
}
