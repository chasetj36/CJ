package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Account;
import com.chasetj36.gradekeeper.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * 账号表数据访问。
 *
 * <p>全部使用 PreparedStatement，不做字符串拼接。登录名直接来自用户输入，
 * 拼进 SQL 就是教科书级注入漏洞。
 */
public class AccountDao {

    private static final String COLUMNS =
            "id, login_name, password_hash, role, display_name, must_change_pwd, created_at, updated_at";

    /**
     * 按登录名查账号，包含口令哈希，仅供登录校验使用。
     *
     * @return 查不到返回 null
     */
    public Account findByLoginName(String loginName) {
        String sql = "SELECT " + COLUMNS + " FROM account WHERE login_name = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, loginName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("按登录名查询账号失败：" + loginName, e);
        }
    }

    /**
     * 按主键查账号。
     */
    public Account findById(long id) {
        String sql = "SELECT " + COLUMNS + " FROM account WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("按主键查询账号失败：" + id, e);
        }
    }

    /**
     * 改写口令，并同时清掉"仍需修改初始口令"标记（BR16：改过就算完成）。
     *
     * @return 受影响行数，正常为 1
     */
    public int updatePassword(long accountId, String newHash) {
        String sql = "UPDATE account SET password_hash = ?, must_change_pwd = 0 WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setLong(2, accountId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("更新账号口令失败：" + accountId, e);
        }
    }

    private Account map(ResultSet rs) throws SQLException {
        Account a = new Account();
        a.setId(rs.getLong("id"));
        a.setLoginName(rs.getString("login_name"));
        a.setPasswordHash(rs.getString("password_hash"));
        a.setRole(Role.of(rs.getString("role")));
        a.setDisplayName(rs.getString("display_name"));
        a.setMustChangePwd(rs.getBoolean("must_change_pwd"));
        a.setCreatedAt(toLocal(rs.getTimestamp("created_at")));
        a.setUpdatedAt(toLocal(rs.getTimestamp("updated_at")));
        return a;
    }

    private static java.time.LocalDateTime toLocal(Timestamp ts) {
        return ts == null ? null : ts.toLocalDateTime();
    }
}
