package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.common.WebUtil;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.service.RegistrarService;
import com.chasetj36.gradekeeper.service.ExamAssessmentService;
import com.chasetj36.gradekeeper.service.SheetService;
import com.chasetj36.gradekeeper.dao.GradeCorrectionDao;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(name = "registrarServlet", urlPatterns = "/api/registrar/*")
public class RegistrarServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final RegistrarService service = new RegistrarService();
    private final SheetService sheets = new SheetService();
    private final ExamAssessmentService exams = new ExamAssessmentService();

    private long registrar(HttpServletRequest req) {
        SessionUser user = SessionUser.require(req);
        if (!user.isRegistrar()) throw ApiException.forbidden("该功能仅教务人员可用");
        return user.getAccountId();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long accountId = registrar(req);
        resp.setHeader("Cache-Control", "no-store");
        String path = req.getPathInfo();
        String[] parts = path == null ? new String[0] : path.split("/");
        if (parts.length == 3 && "exam-records".equals(parts[1])) {
            JsonUtil.write(resp, ApiResult.ok(exams.records(accountId, parseId(parts[2], "成绩单 id"), true)));
        } else if ("/archive-events".equals(path)) {
            JsonUtil.write(resp, ApiResult.ok(service.archiveEvents(accountId)));
        } else if ("/courses".equals(path)) {
            JsonUtil.write(resp, ApiResult.ok(service.listCourses(accountId)));
        } else if ("/corrections".equals(req.getPathInfo())) {
            JsonUtil.write(resp, ApiResult.ok(sheets.pendingCorrections(accountId, "true".equals(req.getParameter("history")))));
        } else {
            throw ApiException.notFound("教务接口不存在");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long accountId = registrar(req);
        String path = req.getPathInfo();
        String[] parts = path == null ? new String[0] : path.split("/");
        if (parts.length == 3 && "exam-records".equals(parts[1])) {
            exams.publish(accountId, parseId(parts[2], "成绩单 id"), WebUtil.readJson(req, ExamAssessmentService.Decision.class));
            JsonUtil.write(resp, ApiResult.ok(null));
        } else if (parts.length == 3 && "corrections".equals(parts[1])) {
            var decision = WebUtil.readJson(req, GradeCorrectionDao.Decision.class);
            sheets.resolveCorrection(accountId, parseId(parts[2], "申请 id"), decision);
            JsonUtil.write(resp, ApiResult.ok(null));
        } else if (parts.length == 4 && "courses".equals(parts[1]) && "archive".equals(parts[3])) {
            var change = WebUtil.readJson(req, RegistrarService.ArchiveChange.class);
            service.setArchive(accountId, parseId(parts[2], "课程 id"), change);
            JsonUtil.write(resp, ApiResult.ok(null));
        } else {
            throw ApiException.notFound("教务接口不存在");
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long accountId = registrar(req);
        String path = req.getPathInfo();
        String[] parts = path == null ? new String[0] : path.split("/");
        if (parts.length != 4 || !"courses".equals(parts[1]) || !"deadline".equals(parts[3])) {
            throw ApiException.notFound("教务接口不存在");
        }
        long courseId = parseId(parts[2], "课程 id");
        var change = WebUtil.readJson(req, RegistrarService.DeadlineChange.class);
        JsonUtil.write(resp, ApiResult.ok(service.setDeadline(accountId, courseId, change)));
    }
}
