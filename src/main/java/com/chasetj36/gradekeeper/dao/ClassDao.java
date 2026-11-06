package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Clazz;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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

    /**
     * 按名称查班级 id，查不到返回 null。
     *
     * <p>改名时要区分两种情况：新名称就是自己现在的名字（不算冲突，直接放过），
     * 或者被别的班占了（必须拒绝）。所以这里只返回 id，由调用方拿它和自己的 id 比。
     */
    public Long findIdByName(Connection conn, String name) {
        String sql = "SELECT id FROM clazz WHERE name = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("id") : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询班级名称是否占用失败：" + name, e);
        }
    }

    /**
     * 新建班级，返回自增主键。
     *
     * <p>只写 name：原型 S03 的班级条目只显示名称与人数，专业、年级、班号三列
     * 在界面上没有录入入口，凭猜测填值会让排序（年级倒序、班号正序）出现
     * 与实际不符的顺序，宁可留空。
     */
    public long insert(Connection conn, String name) {
        String sql = "INSERT INTO clazz (name) VALUES (?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
                throw new IllegalStateException("新建班级未返回主键：" + name);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("新建班级失败：" + name, e);
        }
    }

    /**
     * 改班级名称。
     *
     * <p>只动 clazz.name。学生归属存在 student.class_id，课程分组存在
     * course_member.class_snapshot_id，成绩单存在 grade_sheet.class_id，
     * 三处都是 id 引用，名称改了它们不受影响，正好对上 S05 的验收口径。
     */
    public int updateName(Connection conn, long id, String name) {
        String sql = "UPDATE clazz SET name = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setLong(2, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("修改班级名称失败：" + id, e);
        }
    }

    /** 班内当前学生数，删除前的第一道判断 */
    public int countStudents(Connection conn, long id) {
        return countBy(conn, "SELECT COUNT(*) FROM student WHERE class_id = ?", id, "统计班级学生数");
    }

    /** 被课程成员分组引用的次数（course_member.class_snapshot_id） */
    public int countMemberRefs(Connection conn, long id) {
        return countBy(conn, "SELECT COUNT(*) FROM course_member WHERE class_snapshot_id = ?", id,
                "统计班级的课程分组引用");
    }

    /** 被成绩单引用的次数（grade_sheet.class_id） */
    public int countSheetRefs(Connection conn, long id) {
        return countBy(conn, "SELECT COUNT(*) FROM grade_sheet WHERE class_id = ?", id, "统计班级的成绩单引用");
    }

    /**
     * 删除班级。
     *
     * <p>三个 NOT EXISTS 不是多余的：从"检查"到"执行"之间存在窗口，
     * 期间可能有别的教师往这个班加学生。把条件写进 DELETE 本身，
     * 那种情况下这条语句一条也删不掉，调用方再统计一次给出提示，
     * 不会因为用旧的检查结果误删。
     */
    public int delete(Connection conn, long id) {
        String sql = "DELETE FROM clazz WHERE id = ? "
                + "AND NOT EXISTS (SELECT 1 FROM student WHERE class_id = ?) "
                + "AND NOT EXISTS (SELECT 1 FROM course_member WHERE class_snapshot_id = ?) "
                + "AND NOT EXISTS (SELECT 1 FROM grade_sheet WHERE class_id = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setLong(2, id);
            ps.setLong(3, id);
            ps.setLong(4, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("删除班级失败：" + id, e);
        }
    }

    private int countBy(Connection conn, String sql, long id, String what) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(what + "失败：" + id, e);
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
