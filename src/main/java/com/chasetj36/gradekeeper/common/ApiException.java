package com.chasetj36.gradekeeper.common;

/**
 * 业务异常。
 *
 * <p>携带一个 HTTP 状态码和可选的错误码，由 Servlet 顶层捕获后转成 {@link ApiResult}。
 * 这样 Service 层可以专注判断"能不能做"，不必关心 response 怎么拼。
 *
 * <p>{@code data} 用于需要回传明细的失败：逐行校验不通过时，前端要按行显示
 * "谁、填了多少、为什么不行"，只有一句总述不够用。
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;
    private final Object data;

    public ApiException(int status, String message) {
        this(status, null, message, null);
    }

    public ApiException(int status, String code, String message) {
        this(status, code, message, null);
    }

    public ApiException(int status, String code, String message, Object data) {
        super(message);
        this.status = status;
        this.code = code;
        this.data = data;
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public Object getData() {
        return data;
    }

    /** 400：请求参数不合法 */
    public static ApiException badRequest(String message) {
        return new ApiException(400, message);
    }

    /** 400 并携带逐行明细，供前端按行渲染错误 */
    public static ApiException badRequest(String code, String message, Object data) {
        return new ApiException(400, code, message, data);
    }

    /** 401：未登录，或账号口令不匹配 */
    public static ApiException unauthorized(String message) {
        return new ApiException(401, message);
    }

    /** 403：已登录但无权访问 */
    public static ApiException forbidden(String message) {
        return new ApiException(403, message);
    }

    /** 403 并携带错误码，供前端分支判断 */
    public static ApiException forbidden(String code, String message) {
        return new ApiException(403, code, message);
    }

    /** 404：资源不存在 */
    public static ApiException notFound(String message) {
        return new ApiException(404, message);
    }

    /**
     * 409：请求与当前状态冲突。
     *
     * <p>与 400 的区别在于"同一个请求换到另一个时刻可能是合法的"——
     * 版本过期、成绩单已确认都属于这一类，前端要给出的处置也不同：
     * 400 让用户改内容，409 让用户看最新值再决定。
     */
    public static ApiException conflict(String code, String message) {
        return new ApiException(409, code, message);
    }

    public static ApiException conflict(String code, String message, Object data) {
        return new ApiException(409, code, message, data);
    }
}
