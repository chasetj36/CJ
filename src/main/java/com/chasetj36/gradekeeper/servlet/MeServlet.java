package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.model.SessionUser;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 当前登录人信息。
 *
 * <pre>GET /api/me</pre>
 *
 * <p>前端每次进页面先问一次这个接口：通了就按返回的角色渲染侧栏，
 * 返回 401 就说明会话已经没了，直接退回登录页。
 */
@WebServlet("/api/me")
public class MeServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = SessionUser.require(req);
        JsonUtil.write(resp, ApiResult.ok(user));
    }
}
