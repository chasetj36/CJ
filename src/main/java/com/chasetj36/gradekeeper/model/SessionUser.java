package com.chasetj36.gradekeeper.model;

import com.chasetj36.gradekeeper.common.ApiException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.Serializable;

/**
 * 登录态快照，登录成功后放进 HttpSession，同时也是 /api/me 的响应体。
 *
 * <p>实现 Serializable 是必要的：Tomcat 默认在关闭时会尝试把会话序列化到
 * work 目录，重启后恢复。若不实现，关闭容器时会刷一屏不可序列化警告，
 * 且重启即掉线。
 *
 * <p>刻意不含口令哈希，也不含手机邮箱一类敏感字段——
 * 这个对象会被直接序列化成 JSON 发到浏览器。
 */
public class SessionUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Session 中存放本对象的键名，过滤器与 Servlet 共用同一常量，避免拼错 */
    public static final String ATTR = "gk.session.user";

    private final long accountId;
    private final String loginName;
    private final String displayName;
    private final Role role;
    private final boolean mustChangePwd;

    public SessionUser(long accountId, String loginName, String displayName,
                       Role role, boolean mustChangePwd) {
        this.accountId = accountId;
        this.loginName = loginName;
        this.displayName = displayName;
        this.role = role;
        this.mustChangePwd = mustChangePwd;
    }

    public static SessionUser from(Account a) {
        return new SessionUser(a.getId(), a.getLoginName(), a.getDisplayName(),
                a.getRole(), a.isMustChangePwd());
    }

    /**
     * 从会话中取出当前用户，未登录返回 null（不抛异常，便于过滤器自行决定跳转还是返回 401）。
     */
    public static SessionUser current(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(ATTR);
        return value instanceof SessionUser su ? su : null;
    }

    /**
     * 取当前用户，未登录直接抛 401。
     */
    public static SessionUser require(HttpServletRequest req) {
        SessionUser su = current(req);
        if (su == null) {
            throw ApiException.unauthorized("尚未登录或登录已过期，请重新登录");
        }
        return su;
    }

    public boolean isTeacher() {
        return role == Role.TEACHER;
    }

    public boolean isRegistrar() { return role == Role.REGISTRAR; }

    public long getAccountId() {
        return accountId;
    }

    public String getLoginName() {
        return loginName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Role getRole() {
        return role;
    }

    /**
     * 取数据库口径的角色字符串（teacher / student）。
     *
     * <p>注意 Gson 按字段序列化，响应体里 role 字段的值是枚举名 TEACHER / STUDENT；
     * 本方法用于服务端拼 SQL 或写日志，不参与 JSON 输出。
     */
    public String getRoleCode() {
        return role == null ? null : role.getCode();
    }

    public String getRoleLabel() {
        return role == null ? null : role.getLabel();
    }

    public boolean isMustChangePwd() {
        return mustChangePwd;
    }
}
