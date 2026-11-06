package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.common.WebUtil;
import com.chasetj36.gradekeeper.dao.ClassDao;
import com.chasetj36.gradekeeper.dao.StudentDao;
import com.chasetj36.gradekeeper.model.ClassForm;
import com.chasetj36.gradekeeper.model.StudentCreate;
import com.chasetj36.gradekeeper.service.ClassService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 班级目录接口。
 *
 * <p>路径共用一个 Servlet，靠 pathInfo 与请求方法分流：
 * <ul>
 *   <li>{@code GET /api/classes} —— 班级列表，含每班人数</li>
 *   <li>{@code GET /api/classes/{id}/students} —— 指定班级的学生</li>
 *   <li>{@code POST /api/classes} —— 新建班级（S04）</li>
 *   <li>{@code PUT /api/classes/{id}} —— 改班级名称（S05）</li>
 *   <li>{@code DELETE /api/classes/{id}} —— 删除班级（S06）</li>
 *   <li>{@code POST /api/classes/{id}/students} —— 在指定班级添加学生并建账号（S07）</li>
 * </ul>
 * 之所以不用多个 Servlet 加查询参数，是因为"某班的学生"本身是班级的下级资源，
 * 路径里带上父 id 更直观，也省得前端记参数名。
 *
 * <p>全部要求教师身份：学生登录后连班级目录的接口也不该拿到别人的名单。
 */
@WebServlet(name = "classServlet", urlPatterns = "/api/classes/*")
public class ClassServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final ClassDao classDao = new ClassDao();
    private final StudentDao studentDao = new StudentDao();
    private final ClassService classService = new ClassService();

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

    /**
     * 两个创建动作都走 POST，靠路径区分：
     * {@code POST /api/classes} 新建班级（S04），
     * {@code POST /api/classes/{id}/students} 添加学生（S07）。
     *
     * <p>添加学生的返回里带最终登录名与本次的教学初始口令。初始口令只这一次返回，
     * 库里存的是哈希，之后任何接口都取不回明文，教师必须在弹窗里当场抄给学生。
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireTeacher(req);

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            ClassForm body = WebUtil.readJson(req, ClassForm.class);
            JsonUtil.write(resp, ApiResult.ok(classService.createClass(body == null ? null : body.getName())));
            return;
        }

        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length != 2 || !"students".equals(parts[1])) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }

        long classId = parseId(parts[0], "班级 id");
        StudentCreate body = WebUtil.readJson(req, StudentCreate.class);
        JsonUtil.write(resp, ApiResult.ok(classService.addStudent(classId, body)));
    }

    /** {@code PUT /api/classes/{id}} —— 改班级名称（S05） */
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireTeacher(req);

        long classId = parseId(singleSegment(req), "班级 id");
        ClassForm body = WebUtil.readJson(req, ClassForm.class);
        JsonUtil.write(resp, ApiResult.ok(classService.renameClass(classId, body == null ? null : body.getName())));
    }

    /** {@code DELETE /api/classes/{id}} —— 删除班级（S06），班内有人或被引用时拒绝 */
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        requireTeacher(req);

        long classId = parseId(singleSegment(req), "班级 id");
        JsonUtil.write(resp, ApiResult.ok(classService.deleteClass(classId)));
    }

    /**
     * 取出路径里唯一那一段：{@code /5} 取到 "5"。
     *
     * <p>PUT 与 DELETE 只认 {@code /{id}} 这一种形状，多一段少一段都按接口不存在处理，
     * 免得 {@code /5/students} 这类误写被当成"改班级 5"而悄悄生效。
     */
    private String singleSegment(HttpServletRequest req) {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }
        String[] parts = pathInfo.substring(1).split("/");
        if (parts.length != 1) {
            throw ApiException.notFound("接口不存在：" + pathInfo);
        }
        return parts[0];
    }
}
