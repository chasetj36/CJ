package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Account;
import com.chasetj36.gradekeeper.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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

    /**
     * 登录名是否已被占用（再加学生时用来决定要不要追加后缀）。
     *
     * <p>只能回答"被占用"，不能区分占用者是谁：占用者可能是教师（登录名是姓名全拼），
     * 也可能是改过学号的老学生——他的登录名还停留在旧学号上，登录名创建后不再改变（BR03）。
     */
    public boolean loginTaken(Connection conn, String loginName) {
        String sql = "SELECT 1 FROM account WHERE login_name = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, loginName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询登录名是否占用失败：" + loginName, e);
        }
    }

    /**
     * 新建学生账号，返回自增主键。
     *
     * <p>must_change_pwd 固定写 1：教学初始口令只在添加那一刻展示一次，
     * 学生首次登录必须改成自己的口令（BR16），否则教师手里的口令一直有效。
     */
    public long insertStudent(Connection conn, String loginName, String passwordHash, String displayName) {
        String sql = "INSERT INTO account (login_name, password_hash, role, display_name, must_change_pwd) "
                + "VALUES (?, ?, 'student', ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, loginName);
            ps.setString(2, passwordHash);
            ps.setString(3, displayName);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("新建账号未返回主键：" + loginName);
                }
                return keys.getLong(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("新建学生账号失败：" + loginName, e);
        }
    }

    /** 改姓名（S09）。姓名只存在 account.display_name，student 表不重复存一份 */
    public int updateDisplayName(Connection conn, long accountId, String displayName) {
        String sql = "UPDATE account SET display_name = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, displayName);
            ps.setLong(2, accountId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("更新账号姓名失败：" + accountId, e);
        }
    }

    /**
     * 删除学生账号（S10）。
     *
     * <p>带上 {@code role = 'student'} 是防止路径里的 id 恰好是个教师账号：
     * 那样一次误操作就把另一位教师的账号连人带课一起删掉。
     */
    public int deleteStudentAccount(Connection conn, long accountId) {
        String sql = "DELETE FROM account WHERE id = ? AND role = 'student'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, accountId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("删除学生账号失败：" + accountId, e);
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
