package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.common.WebUtil;
import com.chasetj36.gradekeeper.model.GradeSubmit;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.service.SheetService;
import com.chasetj36.gradekeeper.service.ExamAssessmentService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 成绩单写入与历史接口。
 *
 * <ul>
 *   <li>{@code PUT  /api/sheets/{id}} —— 暂存，允许还有未录入项</li>
 *   <li>{@code POST /api/sheets/{id}/confirm} —— 最终确认，之后整张单只读</li>
 *   <li>{@code POST /api/sheets/{id}/unlock} —— 解锁退回草稿（BR19）</li>
 *   <li>{@code GET  /api/sheets/{id}/history} —— 变更历史，最新在前（BR17/BR18）</li>
 * </ul>
 *
 * <p>读写分在两个 Servlet 里：查询走 {@link CourseServlet}（课程工作台的读接口），
 * 这里只负责写与单张单的历史。分开的好处是写接口的权限、事务、错误码都集中在一处。
 */
@WebServlet(name = "sheetServlet", urlPatterns = "/api/sheets/*")
public class SheetServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final SheetService sheetService = new SheetService();
    private final ExamAssessmentService exams = new ExamAssessmentService();

    /**
     * 变更历史。
     *
     * <p>放在这个 Servlet 而不是跟课程查询放一起：历史属于"这张单"，权限口径
     * 和写接口完全一致（必须本人），跟着写接口走不容易哪天被漏掉校验。
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);
        String[] parts = partsOf(req);
        if (parts.length == 2 && "exam-records".equals(parts[1])) {
            resp.setHeader("Cache-Control", "no-store");
            JsonUtil.write(resp, ApiResult.ok(exams.records(user.getAccountId(), parseId(parts[0], "成绩单 id"), false)));
            return;
        }
        if (parts.length == 2 && "correction-requests".equals(parts[1])) {
            long sheetId = parseId(parts[0], "成绩单 id");
            resp.setHeader("Cache-Control", "no-store");
            JsonUtil.write(resp, ApiResult.ok(sheetService.teacherCorrections(user.getAccountId(), sheetId)));
            return;
        }
        if (parts.length == 2 && "publications".equals(parts[1])) {
            long sheetId = parseId(parts[0], "成绩单 id");
            String before = req.getParameter("before");
            String version = req.getParameter("version");
            JsonUtil.write(resp, ApiResult.ok(sheetService.publications(user.getAccountId(), sheetId,
                    before == null ? null : parseId(before, "分页位置"),
                    version == null ? null : parseId(version, "公布版本"))));
            return;
        }
        if (parts.length != 2 || !"history".equals(parts[1])) {
            throw ApiException.notFound("接口不存在：" + req.getPathInfo());
        }
        long sheetId = parseId(parts[0], "成绩单 id");
        String limitText = req.getParameter("limit");
        String beforeText = req.getParameter("before");
        if (limitText == null && beforeText == null) {
            JsonUtil.write(resp, ApiResult.ok(sheetService.history(user.getAccountId(), sheetId)));
            return;
        }
        long limit = limitText == null ? 50 : parseId(limitText, "每页条数");
        if (limit < 1 || limit > 100) {
            throw ApiException.badRequest("每页条数必须在 1 到 100 之间");
        }
        Long before = beforeText == null ? null : parseId(beforeText, "历史分页位置");
        if (before != null && before <= 0) {
            throw ApiException.badRequest("历史分页位置不合法");
        }
        JsonUtil.write(resp, ApiResult.ok(sheetService.historyPage(user.getAccountId(), sheetId, before, (int) limit)));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);
        String[] parts = partsOf(req);
        if (parts.length == 2 && "leaderboard".equals(parts[1])) {
            long id = parseId(parts[0], "成绩单 id");
            var setting = WebUtil.readJson(req, SheetService.LeaderboardSetting.class);
            JsonUtil.write(resp, ApiResult.ok(sheetService.setLeaderboardVisibility(user.getAccountId(), id, setting)));
            return;
        }
        if (parts.length != 1) {
            throw ApiException.notFound("接口不存在：" + req.getPathInfo());
        }
        long sheetId = parseId(parts[0], "成绩单 id");
        GradeSubmit body = WebUtil.readJson(req, GradeSubmit.class);
        JsonUtil.write(resp, ApiResult.ok(sheetService.saveDraft(user.getAccountId(), sheetId, body)));
    }

    /**
     * 两个带动作的写接口。
     *
     * <p>用路径段区分而不是塞进请求体：动作决定权限与事务边界，
     * 放在 URL 上一眼能看出调的是哪件事，日志里也直接可读。
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);
        String[] parts = partsOf(req);
        if (parts.length != 2) {
            throw ApiException.notFound("接口不存在：" + req.getPathInfo());
        }
        long sheetId = parseId(parts[0], "成绩单 id");
        String action = parts[1];
        if ("exam-records".equals(action)) {
            exams.record(user.getAccountId(), sheetId, WebUtil.readJson(req, ExamAssessmentService.Entry.class));
            JsonUtil.write(resp, ApiResult.ok(null));
            return;
        }
        GradeSubmit body = WebUtil.readJson(req, GradeSubmit.class);
        if ("confirm".equals(action)) {
            JsonUtil.write(resp, ApiResult.ok(sheetService.confirm(user.getAccountId(), sheetId, body)));
        } else if ("correction-preview".equals(action)) {
            JsonUtil.write(resp, ApiResult.ok(sheetService.correctionPreview(user.getAccountId(), sheetId, body)));
        } else if ("correction-requests".equals(action)) {
            JsonUtil.write(resp, ApiResult.ok(sheetService.requestCorrection(user.getAccountId(), sheetId, body)));
        } else if ("unlock".equals(action)) {
            JsonUtil.write(resp, ApiResult.ok(sheetService.unlock(user.getAccountId(), sheetId, body)));
        } else {
            throw ApiException.notFound("接口不存在：" + req.getPathInfo());
        }
    }

    private String[] partsOf(HttpServletRequest req) {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            throw ApiException.notFound("缺少成绩单 id");
        }
        return pathInfo.substring(1).split("/");
    }
}
