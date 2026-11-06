package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.common.WebUtil;
import com.chasetj36.gradekeeper.model.StudentForm;
import com.chasetj36.gradekeeper.service.ClassService;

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
 *   <li>{@code PUT /api/students/{id}} —— 修正学号、姓名、当前班级（S09）</li>
 *   <li>{@code DELETE /api/students/{id}} —— 删除误建的学生与账号（S10）</li>
 * </ul>
 */
@WebServlet(name = "studentServlet", urlPatterns = "/api/students/*")
public class StudentServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ClassService classService = new ClassService();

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
