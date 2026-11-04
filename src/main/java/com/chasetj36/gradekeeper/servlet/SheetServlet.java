package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.common.WebUtil;
import com.chasetj36.gradekeeper.model.GradeSubmit;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.service.SheetService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 成绩单写入接口。
 *
 * <ul>
 *   <li>{@code PUT  /api/sheets/{id}} —— 暂存，允许还有未录入项</li>
 *   <li>{@code POST /api/sheets/{id}/confirm} —— 最终确认，之后整张单只读</li>
 * </ul>
 *
 * <p>读写分在两个 Servlet 里：查询走 {@link CourseServlet}（课程工作台的读接口），
 * 这里只负责写。分开的好处是写接口的权限、事务、错误码都集中在一处，
 * 将来加解锁（BR19）也往这里长，不用在只读接口里塞判断。
 */
@WebServlet(name = "sheetServlet", urlPatterns = "/api/sheets/*")
public class SheetServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final SheetService sheetService = new SheetService();

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);
        long sheetId = sheetIdOf(req, 1);
        GradeSubmit body = WebUtil.readJson(req, GradeSubmit.class);
        JsonUtil.write(resp, ApiResult.ok(sheetService.saveDraft(user.getAccountId(), sheetId, body)));
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);
        String[] parts = partsOf(req);
        if (parts.length != 2 || !"confirm".equals(parts[1])) {
            throw ApiException.notFound("接口不存在：" + req.getPathInfo());
        }
        long sheetId = parseId(parts[0], "成绩单 id");
        GradeSubmit body = WebUtil.readJson(req, GradeSubmit.class);
        JsonUtil.write(resp, ApiResult.ok(sheetService.confirm(user.getAccountId(), sheetId, body)));
    }

    /** 只接受 {@code /api/sheets/{id}}，多一段或少一段都是路径写错了 */
    private long sheetIdOf(HttpServletRequest req, int expectedParts) {
        String[] parts = partsOf(req);
        if (parts.length != expectedParts) {
            throw ApiException.notFound("接口不存在：" + req.getPathInfo());
        }
        return parseId(parts[0], "成绩单 id");
    }

    private String[] partsOf(HttpServletRequest req) {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            throw ApiException.notFound("缺少成绩单 id");
        }
        return pathInfo.substring(1).split("/");
    }
}
