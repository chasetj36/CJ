package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.dao.MyDao;
import com.chasetj36.gradekeeper.model.SessionUser;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 学生端「我的课程与成绩」。
 *
 * <pre>GET /api/my/grades</pre>
 *
 * <p>只读，且只返回本人加入的课程。分数取的是确认时冻结的 published_score，
 * 不是 grade.score——教师解锁改分但尚未重新确认时，学生看到的仍是上一次公布的成绩（BR19）。
 *
 * <p>返回的课程数组里没有任何统计口径：没有人数进度、没有平均分、没有及格与否。
 * 及格线是教师端的录分参数（BR20），学生端只呈现分数本身。
 */
@WebServlet(name = "myGradesServlet", urlPatterns = "/api/my/grades")
public class MyGradesServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final MyDao myDao = new MyDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = requireStudent(req);
        JsonUtil.write(resp, ApiResult.ok(myDao.listCourses(user.getAccountId())));
    }

    /**
     * 这个路径下没有写操作。
     *
     * <p>不覆盖 doPost 时容器会回 405，前端拿到的是 HTML 错误页，
     * JSON 解析直接报错；显式回 404 与其他写接口的口径一致。
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) {
        throw ApiException.notFound("接口不存在：" + req.getPathInfo());
    }
}
