package com.example.entity;

import java.math.BigDecimal;
import java.util.Set;

public record FlowerSearchCriteria(String keyword, String theme, String color, String festival,
                                   BigDecimal minPrice, BigDecimal maxPrice, String sort) {
    private static final Set<String> SORT_OPTIONS = Set.of("newest", "price_asc", "price_desc");

    public FlowerSearchCriteria {
        keyword = literalContains(keyword);
        theme = literalContains(theme);
        color = filterTerm(color);
        festival = filterTerm(festival);
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("最低价格不能大于最高价格");
        }
        if (!SORT_OPTIONS.contains(sort)) {
            throw new IllegalArgumentException("请选择有效的排序方式");
        }
    }

    public static BigDecimal parsePrice(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String amount = value.strip();
        if (!amount.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("请输入有效的价格，最多保留两位小数");
        }
        return new BigDecimal(amount);
    }

    private static String literalContains(String value) {
        String term = filterTerm(value);
        if (term == null) {
            return null;
        }
        return "%" + term.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private static String filterTerm(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String term = value.strip();
        if (term.length() > 100) {
            throw new IllegalArgumentException("筛选文字最多输入 100 个字符");
        }
        return term;
    }
}
