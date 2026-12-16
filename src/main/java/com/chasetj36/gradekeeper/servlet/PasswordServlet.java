package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.common.WebUtil;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.service.LoginService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 本人修改登录口令（BR16）。
 *
 * <pre>PUT /api/password</pre>
 *
 * <p>改完不踢下线：会话里的 mustChangePwd 直接换成 false，
 * 否则首次登录的学生改完口令还是被拦在同一个地方。
 */
@WebServlet("/api/password")
public class PasswordServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final LoginService loginService = new LoginService();

    public static class ChangePasswordRequest {
        String oldPassword;
        String newPassword;
        String confirmPassword;
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser current = SessionUser.require(req);

        ChangePasswordRequest body = WebUtil.readJson(req, ChangePasswordRequest.class);
        if (body == null) {
            throw ApiException.badRequest("请求内容为空");
        }

        SessionUser updated = loginService.changePassword(
                current.getAccountId(),
                body.oldPassword,
                body.newPassword,
                body.confirmPassword);

        HttpSession session = req.getSession(false);
        if (session != null) {
            session.setAttribute(SessionUser.ATTR, updated);
            resp.setHeader("X-Initial-Password-Changed", Boolean.toString(current.isMustChangePwd()));
        }

        JsonUtil.write(resp, ApiResult.ok("口令已修改，下次登录请使用新口令", updated));
    }
}
