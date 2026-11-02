package com.chasetj36.gradekeeper.common;

/**
 * 业务异常。
 *
 * <p>携带一个 HTTP 状态码和可选的错误码，由 Servlet 顶层捕获后转成 {@link ApiResult}。
 * 这样 Service 层可以专注判断"能不能做"，不必关心 response 怎么拼。
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;
    private final String code;

    public ApiException(int status, String message) {
        this(status, null, message);
    }

    public ApiException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    /** 400：请求参数不合法 */
    public static ApiException badRequest(String message) {
        return new ApiException(400, message);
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
}
