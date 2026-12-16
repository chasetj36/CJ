package com.chasetj36.gradekeeper.servlet;

import com.chasetj36.gradekeeper.common.*;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.service.CommunicationService;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;

@WebServlet(name="communicationServlet", urlPatterns={"/api/reviews/*","/api/notifications/*"})
public class CommunicationServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final CommunicationService service = new CommunicationService();
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (req.getPathInfo()!=null && !"/".equals(req.getPathInfo())) throw ApiException.notFound("接口不存在");
        SessionUser user = SessionUser.require(req);
        resp.setHeader("Cache-Control", "no-store");
        JsonUtil.write(resp, ApiResult.ok("/api/reviews".equals(req.getServletPath())
                ? service.reviews(user) : service.notifications(user)));
    }
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        SessionUser user = SessionUser.require(req);
        String tail = req.getPathInfo();
        if ("/api/reviews".equals(req.getServletPath())) {
            CommunicationService.Form form = WebUtil.readJson(req, CommunicationService.Form.class);
            if (tail==null || "/".equals(tail)) JsonUtil.write(resp, ApiResult.ok(service.submit(user,form)));
            else {
                String[] parts = tail.substring(1).split("/",-1);
                if (parts.length!=2 || !"reply".equals(parts[1])) throw ApiException.notFound("接口不存在");
                JsonUtil.write(resp,ApiResult.ok(service.reply(user,parseId(parts[0],"申请编号"),form)));
            }
        } else {
            if ("/read-all".equals(tail)) JsonUtil.write(resp,ApiResult.ok(service.markRead(user,null)));
            else {
                String[] parts = tail==null ? new String[0] : tail.substring(1).split("/",-1);
                if (parts.length!=2 || !"read".equals(parts[1])) throw ApiException.notFound("接口不存在");
                JsonUtil.write(resp,ApiResult.ok(service.markRead(user,parseId(parts[0],"通知编号"))));
            }
        }
    }
}
