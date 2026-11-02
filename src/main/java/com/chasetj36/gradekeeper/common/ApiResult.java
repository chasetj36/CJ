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
    private final String message;
    private final T data;

    private ApiResult(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(true, "ok", data);
    }

    public static <T> ApiResult<T> ok(String message, T data) {
        return new ApiResult<>(true, message, data);
    }

    public static <T> ApiResult<T> fail(String message) {
        return new ApiResult<>(false, message, null);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }
}
