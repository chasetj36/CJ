package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.common.WebUtil;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.model.StudentForm;
import com.chasetj36.gradekeeper.service.ClassService;
import com.chasetj36.gradekeeper.service.CourseService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 单个学生的资料维护。
 *
 * <p>路径是扁平的 {@code /api/students/{id}}，不挂在班级下面：
 * 修改与删除都是"针对这个学生"，而 S09 允许顺手把他转到别的班——
 * 若写成 {@code /api/classes/{classId}/students/{id}}，路径里的班级和请求体里的班级
 * 会出现两个都可能变的 id，调用方一写错就变成"改 A 班的 a 却把他塞进 B 班"。
 *
 * <p>列表与新增仍留在 {@link ClassServlet}：它们天然是对某个班级提的请求。
 *
 * <ul>
 *   <li>{@code GET /api/students?keyword=&courseId=} —— 在共享学生目录里搜人（S16）</li>
 *   <li>{@code GET /api/students/{id}} —— 读取学生详情与最新联系方式</li>
 *   <li>{@code PUT /api/students/{id}} —— 修正学号、姓名、当前班级及性别</li>
 *   <li>{@code DELETE /api/students/{id}} —— 删除误建的学生与账号（S10）</li>
 * </ul>
 *
 * <p>搜索挂在学生目录而不是课程下面，是因为它的输入是"人"：教师记得的是
 * 学号或姓名，不记得谁在哪个班。但它必须带上 {@code courseId}——
 * 结果要标出"这个人已在课程中"，没有课程就无法回答这一列。
 */
@WebServlet(name = "studentServlet", urlPatterns = "/api/students/*")
public class StudentServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ClassService classService = new ClassService();
    private final CourseService courseService = new CourseService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireTeacher(req);

        // 教师可读取学生详情；集合路径保留按课程搜索的原有行为。
        String pathInfo = req.getPathInfo();
        if (pathInfo != null && !"/".equals(pathInfo) && !pathInfo.isEmpty()) {
            long id=parseId(singleSegment(req),"学生 id");
            JsonUtil.write(resp,ApiResult.ok(classService.studentDetails(id)));
            return;
        }

        long courseId = parseId(req.getParameter("courseId"), "课程 id");
        JsonUtil.write(resp, ApiResult.ok(
                courseService.searchStudents(user.getAccountId(), courseId,
                        req.getParameter("keyword"))));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireTeacher(req);

        long accountId = parseId(singleSegment(req), "学生 id");
        StudentForm body = WebUtil.readJson(req, StudentForm.class);
        JsonUtil.write(resp, ApiResult.ok(classService.updateStudent(accountId, body)));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireTeacher(req);

        long accountId = parseId(singleSegment(req), "学生 id");
        JsonUtil.write(resp, ApiResult.ok(classService.deleteStudent(accountId)));
    }
}
