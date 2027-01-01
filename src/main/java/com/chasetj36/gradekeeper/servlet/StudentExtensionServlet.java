package com.chasetj36.gradekeeper.servlet;
import com.chasetj36.gradekeeper.common.*;
import com.chasetj36.gradekeeper.model.SessionUser;
import com.chasetj36.gradekeeper.service.StudentExtensionService;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
@WebServlet(name="studentExtensionServlet",urlPatterns={"/api/profile-requests/*","/api/my/publications","/api/my/progress"})
public class StudentExtensionServlet extends BaseServlet{
 private static final long serialVersionUID=1L;
 private final StudentExtensionService service=new StudentExtensionService();
 @Override protected void doGet(HttpServletRequest req,HttpServletResponse resp)throws IOException{
  SessionUser u=SessionUser.require(req);String tail=req.getPathInfo();Object result;
  resp.setHeader("Cache-Control", "no-store");
  if("/api/my/progress".equals(req.getServletPath())){
   result=service.progress(u,parseId(req.getParameter("courseId"),"课程编号"));
  }else if("/api/my/publications".equals(req.getServletPath())){
   String id=req.getParameter("courseId");if(id==null)throw ApiException.badRequest("缺少课程编号");
   String publication=req.getParameter("publicationId");
   result=service.publications(u,parseId(id,"课程编号"),publication==null?null:parseId(publication,"公布记录编号"));
  }else if("/options".equals(tail))result=service.options(u);
  else if(tail==null||"/".equals(tail))result=service.requests(u);
  else throw ApiException.notFound("接口不存在");
  JsonUtil.write(resp,ApiResult.ok(result));
 }
 @Override protected void doPost(HttpServletRequest req,HttpServletResponse resp)throws IOException{
  if(!"/api/profile-requests".equals(req.getServletPath()))throw ApiException.notFound("接口不存在");
  SessionUser u=SessionUser.require(req);
  StudentExtensionService.Form f=WebUtil.readJson(req,StudentExtensionService.Form.class);
  String tail=req.getPathInfo();Object result;
  if(tail==null||"/".equals(tail))result=service.submit(u,f);
  else{String[] p=tail.substring(1).split("/",-1);
   if(p.length!=2||!"process".equals(p[1]))throw ApiException.notFound("接口不存在");
   result=service.process(u,parseId(p[0],"申请编号"),f);
  }
  JsonUtil.write(resp,ApiResult.ok(result));
 }
}
