package com.example.auth;

public enum Role {
    ADMIN("admin"),
    EMPLOYEE("employee"),
    CUSTOMER("customer");

    private final String tableName;

    Role(String tableName) {
        this.tableName = tableName;
    }

    public String getTableName() {
        return tableName;
    }
}
