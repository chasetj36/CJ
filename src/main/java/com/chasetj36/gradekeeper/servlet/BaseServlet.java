package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Servlet 基类，统一异常出口。
 *
 * <p>子类只写正常流程，抛出来的 {@link ApiException} 由这里翻译成对应状态码与统一响应结构，
 * 不必每个方法都套一层 try-catch。未预料的异常一律记日志、对外只回一句通用提示，
 * 避免把堆栈和 SQL 片段漏给浏览器。
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) {
        try {
            super.service(req, resp);
        } catch (ApiException e) {
            writeQuietly(resp, e.getStatus(), e.getCode(), e.getMessage());
        } catch (Exception e) {
            log("处理 " + req.getMethod() + " " + req.getRequestURI() + " 时发生异常", e);
            writeQuietly(resp, 500, null, "服务异常，请稍后重试");
        }
    }

    /**
     * 响应已经开始输出时再改状态码会抛异常，这里吞掉即可——日志里已有完整堆栈。
     */
    private void writeQuietly(HttpServletResponse resp, int status, String code, String message) {
        if (resp.isCommitted()) {
            return;
        }
        try {
            ApiResult<?> body = code == null ? ApiResult.fail(message) : ApiResult.fail(code, message);
            JsonUtil.write(resp, status, body);
        } catch (IOException e) {
            log("写出错误响应失败", e);
        }
    }
}
