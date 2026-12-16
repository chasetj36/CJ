package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.common.WebUtil;
import com.chasetj36.gradekeeper.dao.CourseDao;
import com.chasetj36.gradekeeper.model.Course;
import com.chasetj36.gradekeeper.model.CourseCreate;
import com.chasetj36.gradekeeper.model.CourseMembersForm;
import com.chasetj36.gradekeeper.model.CourseSettings;
import com.chasetj36.gradekeeper.model.GradeComponents;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.model.SheetCreate;
import com.chasetj36.gradekeeper.service.CourseService;
import com.chasetj36.gradekeeper.service.SheetService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 课程接口。
 *
 * <ul>
 *   <li>{@code GET /api/courses} —— 本人创建的课程，含成员数与各分组成绩单状态</li>
 *   <li>{@code GET /api/courses/{id}} —— 课程工作台：课程信息 + 按加入时班级分组的成员与分数</li>
 *   <li>{@code POST /api/courses} —— 新建课程（S12）</li>
 *   <li>{@code POST /api/courses/{id}/members} —— 按班批量加入成员（S15）</li>
 *   <li>{@code PUT /api/courses/{id}} —— 修正课程代码或名称（S14）</li>
 *   <li>{@code DELETE /api/courses/{id}} —— 删除课程，成员数须为 0（S13）</li>
 *   <li>{@code DELETE /api/courses/{id}/members/{studentId}} —— 移出误加入的成员（S17）</li>
 *   <li>{@code POST /api/courses/{id}/sheets} —— 为某个分组建立成绩单</li>
 *   <li>{@code PUT /api/courses/{id}/settings} —— 仅修改本人指定课程的录分口径</li>
 *   <li>{@code PUT /api/courses/settings} —— 批量设置录分口径（S33）</li>
 * </ul>
 *
 * <p>只返回本人创建的课程（BR15）。这里不用"先查出来再过滤"，
 * 而是把 teacher_id 作为查询条件带下去，别人的课程在 SQL 层就不会出现。
 */
@WebServlet(name = "courseServlet", urlPatterns = "/api/courses/*")
public class CourseServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final CourseDao courseDao = new CourseDao();
    private final SheetService sheetService = new SheetService();
    private final CourseService courseService = new CourseService();

    /**
     * 课程修改接口：
     * <ul>
     *   <li>{@code PUT /api/courses/settings} —— 批量设置录分口径（S33）</li>
     *   <li>{@code PUT /api/courses/{id}} —— 修正课程代码或名称（S14）</li>
     * </ul>
     *
     * <p>{@code /settings} 与「某门课的 id」都是单段路径，只能靠字面值区分。
     * 先判 settings 再走解析：id 位置上是非数字时应当 400，而不是被当成未知接口 404。
     */
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }

        if ("/settings".equals(pathInfo)) {
            CourseSettings body = WebUtil.readJson(req, CourseSettings.class);
            JsonUtil.write(resp, ApiResult.ok(courseService.setSettings(user.getAccountId(), body)));
            return;
        }

        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length == 2 && "settings".equals(parts[1]) && !parts[0].isEmpty()) {
            long courseId = parseId(parts[0], "课程 id");
            CourseSettings body = WebUtil.readJson(req, CourseSettings.class);
            JsonUtil.write(resp, ApiResult.ok(
                    courseService.setSettings(user.getAccountId(), courseId, body)));
            return;
        }
        if (parts.length == 2 && "component-scheme".equals(parts[1]) && !parts[0].isEmpty()) {
            long courseId = parseId(parts[0], "课程 id");
            GradeComponents.SchemeChange body = WebUtil.readJson(req, GradeComponents.SchemeChange.class);
            JsonUtil.write(resp, ApiResult.ok(courseService.setComponentScheme(user.getAccountId(), courseId, body)));
            return;
        }
        if (parts.length == 1 && !parts[0].isEmpty()) {
            long courseId = parseId(parts[0], "课程 id");
            CourseCreate body = WebUtil.readJson(req, CourseCreate.class);
            JsonUtil.write(resp, ApiResult.ok(
                    courseService.renameCourse(user.getAccountId(), courseId, body)));
            return;
        }

        throw ApiException.notFound("接口不存在：" + pathInfo);
    }

    /**
     * {@code DELETE /api/courses/{id}} —— 删除课程（S13）。
     *
     * <p>没有请求体：删哪一门全在路径里，"确认过了"这件事由前端弹窗负责，
     * 后端不认第二个参数，免得出现"以为在删 A 实际传了 B"的空间。
     */
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }

        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length == 3 && "members".equals(parts[1]) && !parts[0].isEmpty()) {
            // DELETE /api/courses/{id}/members/{studentId} —— 移出误加入的成员（S17）
            long courseId = parseId(parts[0], "课程 id");
            long studentId = parseId(parts[2], "学生 id");
            JsonUtil.write(resp, ApiResult.ok(
                    courseService.leaveMember(user.getAccountId(), courseId, studentId)));
            return;
        }

        if (parts.length != 1 || parts[0].isEmpty()) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }

        long courseId = parseId(parts[0], "课程 id");
        JsonUtil.write(resp, ApiResult.ok(
                courseService.deleteCourse(user.getAccountId(), courseId)));
    }

    /**
     * 两条 POST：
     * <ul>
     *   <li>{@code POST /api/courses} —— 新建课程（原型 S12）</li>
     *   <li>{@code POST /api/courses/{id}/sheets} —— 为某个分组建立成绩单</li>
     * </ul>
     *
     * <p>建单挂在课程下而不是成绩单下：此时还没有成绩单，没有 {@code /sheets/{id}} 可用。
     * 班级 id 放在请求体里，因为它属于"建什么"而不属于"建在哪"。
     *
     * <p>建课用集合路径、建单用带 id 的路径，两者靠 pathInfo 的形状分开，
     * 不需要再加一个 /new 之类的占位段。
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            CourseCreate body = WebUtil.readJson(req, CourseCreate.class);
            JsonUtil.write(resp, ApiResult.ok(
                    courseService.createCourse(user.getAccountId(), body)));
            return;
        }

        String[] parts = pathInfo.length() <= 1
                ? new String[0]
                : pathInfo.substring(1).split("/");
        if (parts.length != 2 || parts[0].isEmpty()) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }

        // 两条二级动作共用 /api/courses/{id}/ 这段前缀，靠末段区分：
        // members 是"往课程里加人"（S15 按班批量、S16 单独一名），
        // sheets 是"给某个分组建单"。请求体带 classIds 还是 studentId
        // 由 service 判断，这里不重复一套分支。
        if ("members".equals(parts[1])) {
            long courseId = parseId(parts[0], "课程 id");
            CourseMembersForm body = WebUtil.readJson(req, CourseMembersForm.class);
            JsonUtil.write(resp, ApiResult.ok(
                    courseService.joinMembers(user.getAccountId(), courseId, body)));
            return;
        }

        if (!"sheets".equals(parts[1])) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }

        long courseId = parseId(parts[0], "课程 id");
        SheetCreate body = WebUtil.readJson(req, SheetCreate.class);
        JsonUtil.write(resp, ApiResult.ok(
                sheetService.createSheet(user.getAccountId(), courseId,
                        body == null ? null : body.getClassId())));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            JsonUtil.write(resp, ApiResult.ok(courseDao.listByTeacher(user.getAccountId())));
            return;
        }

        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length == 1 && !parts[0].isEmpty()) {
            long courseId = parseId(parts[0], "课程 id");
            Course course = courseDao.loadWorkspace(courseId);
            if (course == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            // 存在但不属于本人：分开回 403 而不是笼统 404，
            // 便于排查"看错了课程 id"和"这是别人的课"两种完全不同的情况
            if (course.getTeacherId() != user.getAccountId()) {
                throw ApiException.forbidden("无权访问该课程");
            }
            JsonUtil.write(resp, ApiResult.ok(course));
            return;
        }

        throw ApiException.notFound("接口不存在：" + pathInfo);
    }
}
