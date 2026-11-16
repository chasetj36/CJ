package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.service.CourseService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 教师看板接口（S25、S30）。只读，不改任何数据。
 *
 * <ul>
 *   <li>{@code GET /api/dashboard} —— 本人全部课程的统计与待录入清单</li>
 *   <li>{@code GET /api/dashboard?courseId=1} —— 只统计这一门</li>
 * </ul>
 *
 * <p>课程过滤参数存在的理由是验收本身：S25 与 S30 都写了"请求他人课程的统计则被拒绝"。
 * 接口若根本不接受课程参数，这道拦截就无从证明，只能靠"反正查不到"来解释，
 * 而"查不到"与"被拒绝"在排查时是两种完全不同的现象。
 *
 * <p>不提供写接口：看板是纯读页面，确认与录分都在课程工作台做。
 */
@WebServlet(name = "dashboardServlet", urlPatterns = {"/api/dashboard", "/api/dashboard/insights"})
public class DashboardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final CourseService courseService = new CourseService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);

        if ("/api/dashboard/insights".equals(req.getServletPath())) {
            JsonUtil.write(resp, ApiResult.ok(new com.chasetj36.gradekeeper.dao.DashboardInsightsDao().load(user.getAccountId())));
            return;
        }

        String raw = req.getParameter("courseId");
        Long courseId = null;
        if (raw != null && !raw.trim().isEmpty()) {
            courseId = parseId(raw.trim(), "课程 id");
        }

        JsonUtil.write(resp, ApiResult.ok(
                courseService.dashboard(user.getAccountId(), courseId)));
    }
}
