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
 * 会话入口。
 *
 * <pre>
 * POST   /api/session   登录
 * DELETE /api/session   退出登录
 * </pre>
 */
@WebServlet("/api/session")
public class SessionServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final LoginService loginService = new LoginService();

    /** 请求体结构，只在本类内用得上，做成静态内部类即可 */
    public static class LoginRequest {
        String loginName;
        String password;
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        LoginRequest body = WebUtil.readJson(req, LoginRequest.class);
        if (body == null) {
            throw ApiException.badRequest("请求内容为空");
        }

        SessionUser user = loginService.login(body.loginName, body.password);

        // 登录成功即换一个会话 ID。原来的会话可能是攻击者事先埋好的（会话固定攻击），
        // 换掉之后他手里的旧 ID 就作废了。
        HttpSession old = req.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = req.getSession(true);
        req.changeSessionId();
        session.setAttribute(SessionUser.ATTR, user);
        session.setMaxInactiveInterval(30 * 60);

        JsonUtil.write(resp, ApiResult.ok("登录成功", user));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        JsonUtil.write(resp, ApiResult.ok("已退出登录", null));
    }
}
