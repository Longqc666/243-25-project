package com.example.exception;

public class CustomException extends RuntimeException {
    private String msg;

    /** 业务错误码，沿用 {@code Result.code}：400 参数错误、401 未登录、403 越权、404 不存在、409 冲突。 */
    private String code;

    public CustomException(String msg) {
        this(msg, "500");
    }

    public CustomException(String msg, String code) {
        super(msg);
        this.msg = msg;
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
