package com.chasetj36.gradekeeper.common;

/**
 * 统一响应结构。
 *
 * <p>前端只认这三个字段，不再猜测各接口的返回形状：
 * <pre>
 * { "success": true, "message": "骨架自检通过", "data": { ... } }
 * { "success": false, "message": "数据库连接失败: ...", "data": null }
 * </pre>
 */
public final class ApiResult<T> {

    private final boolean success;
    private final String code;
    private final String message;
    private final T data;

    private ApiResult(boolean success, String code, String message, T data) {
        this.success = success;
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(true, null, "ok", data);
    }

    public static <T> ApiResult<T> ok(String message, T data) {
        return new ApiResult<>(true, null, message, data);
    }

    public static <T> ApiResult<T> fail(String message) {
        return new ApiResult<>(false, null, message, null);
    }

    /**
     * 带机器可读错误码的失败响应。
     *
     * <p>message 是给人看的文案，随时可能改；code 是给前端分支判断用的，一旦定下就不再变。
     * 例如首次登录强制改密时返回 {@code PWD_CHANGE_REQUIRED}，
     * 前端据此跳转账号设置页，而不是去匹配中文提示。
     */
    public static <T> ApiResult<T> fail(String code, String message) {
        return new ApiResult<>(false, code, message, null);
    }

    /**
     * 失败且带明细。
     *
     * <p>逐行校验不通过时用这个：{@code message} 是一句总述，{@code data} 里放
     * 每一行的具体原因，前端据此渲染"姓名 + 填的值 + 为什么不行"。
     */
    public static <T> ApiResult<T> fail(String code, String message, T data) {
        return new ApiResult<>(false, code, message, data);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }
}
