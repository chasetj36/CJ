package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.dao.ClassDao;
import com.chasetj36.gradekeeper.dao.StudentDao;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 班级目录接口。
 *
 * <p>两个路径共用一个 Servlet，靠 pathInfo 分流：
 * <ul>
 *   <li>{@code GET /api/classes} —— 班级列表，含每班人数</li>
 *   <li>{@code GET /api/classes/{id}/students} —— 指定班级的学生</li>
 * </ul>
 * 之所以不用两个 Servlet 加查询参数，是因为"某班的学生"本身是班级的下级资源，
 * 路径里带上父 id 更直观，也省得前端记参数名。
 *
 * <p>全部要求教师身份：学生登录后连班级目录的接口也不该拿到别人的名单。
 */
@WebServlet(name = "classServlet", urlPatterns = "/api/classes/*")
public class ClassServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ClassDao classDao = new ClassDao();
    private final StudentDao studentDao = new StudentDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireTeacher(req);

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            JsonUtil.write(resp, ApiResult.ok(classDao.listAll()));
            return;
        }

        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length == 2 && "students".equals(parts[1])) {
            long classId = parseId(parts[0], "班级 id");
            // 先确认班级存在：否则不存在的 id 会返回空数组，前端分不清"没人"和"没这个班"
            if (classDao.findById(classId) == null) {
                throw ApiException.notFound("班级不存在：" + classId);
            }
            JsonUtil.write(resp, ApiResult.ok(studentDao.listByClass(classId)));
            return;
        }

        throw ApiException.notFound("接口不存在：" + pathInfo);
    }
}
