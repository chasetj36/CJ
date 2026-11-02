package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.dao.CourseDao;
import com.chasetj36.gradekeeper.model.Course;
import com.chasetj36.gradekeeper.model.SessionUser;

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
 * </ul>
 *
 * <p>只返回本人创建的课程（BR15）。这里不用"先查出来再过滤"，
 * 而是把 teacher_id 作为查询条件带下去，别人的课程在 SQL 层就不会出现。
 */
@WebServlet(name = "courseServlet", urlPatterns = "/api/courses/*")
public class CourseServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final CourseDao courseDao = new CourseDao();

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
