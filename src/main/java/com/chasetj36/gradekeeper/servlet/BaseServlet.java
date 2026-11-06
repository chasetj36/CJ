package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.model.SessionUser;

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
            writeQuietly(resp, e.getStatus(), e.getCode(), e.getMessage(), e.getData());
        } catch (Exception e) {
            log("处理 " + req.getMethod() + " " + req.getRequestURI() + " 时发生异常", e);
            writeQuietly(resp, 500, null, "服务异常，请稍后重试", null);
        }
    }

    /**
     * 取当前登录的教师，学生调用直接 403。
     *
     * <p>登录态由 AuthFilter 统一把关，这里只管角色。两者要分开：
     * 过滤器回答"有没有登录"，具体接口回答"这个角色能不能做这件事"，
     * 否则每加一个接口都要回去改过滤器的白名单。
     */
    protected SessionUser requireTeacher(HttpServletRequest req) {
        SessionUser user = SessionUser.require(req);
        if (!user.isTeacher()) {
            throw ApiException.forbidden("该功能仅教师可用");
        }
        return user;
    }

    /**
     * 取当前登录的学生，教师调用直接 403。
     *
     * <p>学生端接口不加这一道，教师也能调用，就会读到"以教师账号为学生"的空结果；
     * 那种空返回看起来像没有数据，实际是角色错了，排查时最容易走偏。
     */
    protected SessionUser requireStudent(HttpServletRequest req) {
        SessionUser user = SessionUser.require(req);
        if (user.isTeacher()) {
            throw ApiException.forbidden("该功能仅学生可用");
        }
        return user;
    }

    /**
     * 解析路径里的 id，非数字按 400 处理。
     *
     * <p>不用 {@code Long.parseLong} 直接抛：那样会落到顶层 catch 变成 500，
     * 排查时看不出是参数问题。
     */
    protected long parseId(String raw, String what) {
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(what + " 不合法：" + raw);
        }
    }

    /**
     * 取出路径里唯一那一段：{@code /5} 取到 "5"。
     *
     * <p>PUT 与 DELETE 只认 {@code /{id}} 这一种形状，多一段少一段都按接口不存在处理，
     * 免得 {@code /5/students} 这类误写被当成"改 5 号"而悄悄生效。
     */
    protected String singleSegment(HttpServletRequest req) {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }
        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length != 1) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }
        return parts[0];
    }

    /**
     * 响应已经开始输出时再改状态码会抛异常，这里吞掉即可——日志里已有完整堆栈。
     */
    private void writeQuietly(HttpServletResponse resp, int status, String code, String message, Object data) {
        if (resp.isCommitted()) {
            return;
        }
        try {
            ApiResult<Object> body = code == null
                    ? ApiResult.fail(message)
                    : ApiResult.fail(code, message, data);
            JsonUtil.write(resp, status, body);
        } catch (IOException e) {
            log("写出错误响应失败", e);
        }
    }
}
