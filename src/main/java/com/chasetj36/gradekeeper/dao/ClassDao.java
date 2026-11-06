package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Clazz;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 班级表数据访问。
 */
public class ClassDao {

    /**
     * 人数用 LEFT JOIN 现算，不在 clazz 表里冗余计数。
     *
     * <p>用 LEFT JOIN 而非 INNER JOIN：软工2404 这种空班级没有学生行，
     * 内连接会把它整条过滤掉，列表里少一个班，看起来像数据丢了。
     *
     * <p>GROUP BY 列全列出是为了兼容 MySQL 8 默认开启的 ONLY_FULL_GROUP_BY，
     * 只写 c.id 在严格模式下会直接报错。
     */
    private static final String SQL_LIST =
            "SELECT c.id, c.name, c.major, c.grade_year, c.class_no, "
                    + "       COUNT(s.account_id) AS student_count "
                    + "FROM clazz c "
                    + "LEFT JOIN student s ON s.class_id = c.id "
                    + "GROUP BY c.id, c.name, c.major, c.grade_year, c.class_no "
                    + "ORDER BY c.grade_year DESC, c.class_no ASC, c.id ASC";

    private static final String SQL_FIND_BY_ID =
            "SELECT id, name, major, grade_year, class_no FROM clazz WHERE id = ?";

    /**
     * 全部班级，按年级倒序、班号正序，与原型左侧列表一致。
     */
    public List<Clazz> listAll() {
        List<Clazz> result = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_LIST);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Clazz c = map(rs);
                c.setStudentCount(rs.getInt("student_count"));
                result.add(c);
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("查询班级列表失败", e);
        }
    }

    /**
     * 按主键查班级，不查人数。
     *
     * <p>查学生列表前先用它确认班级存在，否则一个不存在的 id 会返回空数组，
     * 前端分不清"这个班没人"还是"这个班不存在"。
     *
     * @return 查不到返回 null
     */
    public Clazz findById(long id) {
        try (Connection conn = DBUtil.getConnection()) {
            return findById(conn, id);
        } catch (SQLException e) {
            throw new IllegalStateException("按主键查询班级失败：" + id, e);
        }
    }

    /**
     * 在调用方的事务连接里查班级。
     *
     * <p>添加学生要先确认班级存在再写库，两步必须在同一个事务里：
     * 用独立连接查完就归还，中间这段时间班级被别人删掉，学生就会挂到不存在班级上。
     */
    public Clazz findById(Connection conn, long id) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("按主键查询班级失败：" + id, e);
        }
    }

    private Clazz map(ResultSet rs) throws SQLException {
        Clazz c = new Clazz();
        c.setId(rs.getLong("id"));
        c.setName(rs.getString("name"));
        c.setMajor(rs.getString("major"));
        int gradeYear = rs.getInt("grade_year");
        c.setGradeYear(rs.wasNull() ? null : gradeYear);
        c.setClassNo(rs.getString("class_no"));
        return c;
    }
}
