package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.ApiResult;
import com.chasetj36.gradekeeper.common.JsonUtil;
import com.chasetj36.gradekeeper.dao.MyDao;
import com.chasetj36.gradekeeper.model.MyProfile;
import com.chasetj36.gradekeeper.model.SessionUser;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 本人档案读取与本人联系方式维护。
 *
 * <pre>GET /api/profile
 * PUT /api/profile/contacts</pre>
 *
 * <p>与 {@code /api/me} 分开：那个接口回答"当前是谁、什么角色"，用于侧栏与路由；
 * 这个接口回答"档案上写了什么"，只给学生用。教师账号没有档案，调用直接 403。
 */
@WebServlet(name = "profileServlet", urlPatterns = {"/api/profile", "/api/profile/contacts"})
public class ProfileServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final MyDao myDao = new MyDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if(!"/api/profile".equals(req.getServletPath()))throw ApiException.notFound("接口不存在");
        SessionUser user = requireStudent(req);
        resp.setHeader("Cache-Control", "no-store");
        MyProfile profile = myDao.profile(user.getAccountId());
        if (profile == null) {
            // 账号是学生角色却没有档案行，属于数据缺失而不是权限问题，
            // 用 404 让前端落进原型 S29 的读取失败态，而不是显示一片空白
            throw ApiException.notFound("未找到本人档案，请联系教师");
        }
        JsonUtil.write(resp, ApiResult.ok(profile));
    }
    @Override protected void doPut(HttpServletRequest req,HttpServletResponse resp)throws IOException {
        if(!"/api/profile/contacts".equals(req.getServletPath()))throw ApiException.notFound("接口不存在");
        SessionUser user=requireStudent(req);
        var form=com.chasetj36.gradekeeper.common.WebUtil.readJson(req,com.chasetj36.gradekeeper.service.ContactProfileService.Form.class);
        JsonUtil.write(resp,ApiResult.ok(new com.chasetj36.gradekeeper.service.ContactProfileService().update(user,form)));
    }
}
