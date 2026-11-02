package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.PasswordUtil;
import com.chasetj36.gradekeeper.dao.AccountDao;
import com.chasetj36.gradekeeper.model.Account;
import com.chasetj36.gradekeeper.model.SessionUser;

/**
 * 登录与口令相关业务。
 */
public class LoginService {

    /**
     * 账号不存在时拿来空跑一次的哈希串。
     *
     * <p>作用是抹平"账号不存在"与"口令错误"两条分支的耗时差。若账号不存在就直接返回，
     * 该分支会比真实校验快上几十毫秒，攻击者据此可以枚举出哪些登录名有效。
     * 这里让它照样算一次 31 万轮迭代，两条路径耗时接近。
     */
    private static final String DUMMY_HASH =
            "pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=";

    /** 账号不存在与口令错误共用同一句提示，不告诉对方是哪一半错了 */
    private static final String BAD_CREDENTIALS = "账号或口令不正确";

    private final AccountDao accountDao = new AccountDao();

    /**
     * 校验登录。
     *
     * @return 登录成功后的会话用户
     * @throws ApiException 参数为空返回 400，凭据不匹配返回 401
     */
    public SessionUser login(String loginName, String password) {
        String name = loginName == null ? "" : loginName.trim();
        if (name.isEmpty()) {
            throw ApiException.badRequest("请输入账号");
        }
        if (password == null || password.isEmpty()) {
            throw ApiException.badRequest("请输入登录口令");
        }
        if (name.length() > 50) {
            throw ApiException.badRequest("账号长度超出限制");
        }

        Account account = accountDao.findByLoginName(name);
        if (account == null) {
            PasswordUtil.matches(password, DUMMY_HASH);
            throw ApiException.unauthorized(BAD_CREDENTIALS);
        }
        if (!PasswordUtil.matches(password, account.getPasswordHash())) {
            throw ApiException.unauthorized(BAD_CREDENTIALS);
        }
        if (account.getRole() == null) {
            // role 列有 CHECK 约束，走到这里说明数据被绕过约束改过
            throw new ApiException(500, "账号角色数据异常，请联系管理员");
        }
        return SessionUser.from(account);
    }

    /**
     * 本人修改登录口令。
     *
     * <p>失败时原口令保持不变——校验全部通过才写库，不做"先写后验"。
     *
     * @return 更新后的会话用户（mustChangePwd 已置为 false）
     * @throws ApiException 任何一项校验不通过都会抛出，且不改动数据库
     */
    public SessionUser changePassword(long accountId, String oldPassword,
                                      String newPassword, String confirmPassword) {
        if (oldPassword == null || oldPassword.isEmpty()) {
            throw ApiException.badRequest("请输入当前口令");
        }
        if (newPassword == null || newPassword.isEmpty()) {
            throw ApiException.badRequest("请输入新口令");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw ApiException.badRequest("两次输入的新口令不一致");
        }
        String policyError = PasswordUtil.checkPolicy(newPassword);
        if (policyError != null) {
            throw ApiException.badRequest(policyError);
        }

        Account account = accountDao.findById(accountId);
        if (account == null) {
            throw ApiException.notFound("账号不存在");
        }
        if (!PasswordUtil.matches(oldPassword, account.getPasswordHash())) {
            throw ApiException.badRequest("当前口令不正确");
        }

        String newHash = PasswordUtil.hash(newPassword);
        int affected = accountDao.updatePassword(accountId, newHash);
        if (affected != 1) {
            throw new IllegalStateException("更新口令影响行数异常：" + affected);
        }

        return new SessionUser(account.getId(), account.getLoginName(),
                account.getDisplayName(), account.getRole(), false);
    }
}
