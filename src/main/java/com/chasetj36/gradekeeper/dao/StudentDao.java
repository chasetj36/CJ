package com.chasetj36.gradekeeper.dao;

import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.StudentBrief;
import com.chasetj36.gradekeeper.model.StudentSearchHit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生档案数据访问。
 */
public class StudentDao {

    /**
     * 按当前班级取学生，按学号排序。
     *
     * <p>这里查的是 student.class_id，也就是"学生现在在哪个班"，用于班级目录浏览。
     * 课程里的分组要看 course_member.class_snapshot_id，两者含义不同（BR05），
     * 不要拿这个查询去算课程成员。
     */
    private static final String SQL_BY_CLASS =
            "SELECT s.account_id, s.student_no, a.display_name, a.login_name, s.class_id, c.name AS class_name, s.gender,s.phone,s.email,s.contact_version, DATE_FORMAT(s.contact_updated_at,'%Y-%m-%d %H:%i:%s') AS contact_updated_at "
                    + "FROM student s "
                    + "JOIN account a ON a.id = s.account_id "
                    + "JOIN clazz c ON c.id = s.class_id "
                    + "WHERE s.class_id = ? "
                    + "ORDER BY s.student_no ASC";

    /**
     * 按账号 id 取单个学生，用于修改与删除前的现状核对。
     *
     * <p>比 {@link #SQL_BY_CLASS} 多取一列 login_name：改完学号要让教师看到
     * "登录名仍是原来那个"，否则他会以为学生从此用新学号登录。
     */
    private static final String SQL_FIND_BY_ID =
            "SELECT s.account_id, s.student_no, a.display_name, a.login_name, s.class_id, c.name AS class_name, s.gender,s.phone,s.email,s.contact_version, DATE_FORMAT(s.contact_updated_at,'%Y-%m-%d %H:%i:%s') AS contact_updated_at "
                    + "FROM student s "
                    + "JOIN account a ON a.id = s.account_id "
                    + "JOIN clazz c ON c.id = s.class_id "
                    + "WHERE s.account_id = ?";

    /**
     * 在共享学生目录里按学号或姓名搜人，并顺带标出"是否已在某门课程里"（S16）。
     *
     * <p>三个要点：
     * 一是范围是全校学生，不限班级——S16 讲的就是"后来补充加入的学生"，
     * 他可能来自任何班；
     * 二是用 left join 而不是把已在课程的人过滤掉，否则教师搜不到人时
     * 只会以为这人不存在，而实际上他早就加过了，真正的原因看不到；
     * 三是结果按"未加入的排前面"排序，教师最常见的操作是从上往下挑。
     *
     * <p>{@code LIKE} 的 % 与 _ 在参数里做了转义：学号与姓名里出现这两个字符
     * 概率很低，但一旦出现，不转义就会变成"搜 a 却列出全库"。
     */
    private static final String SQL_SEARCH =
            "SELECT s.account_id, s.student_no, a.display_name, s.class_id, c.name AS class_name, "
                    + "(cm.student_id IS NOT NULL) AS in_course "
                    + "FROM student s "
                    + "JOIN account a ON a.id = s.account_id "
                    + "JOIN clazz c ON c.id = s.class_id "
                    + "LEFT JOIN course_member cm "
                    + "ON cm.course_id = ? AND cm.student_id = s.account_id "
                    + "WHERE s.student_no LIKE ? ESCAPE '\\\\' OR a.display_name LIKE ? ESCAPE '\\\\' "
                    + "ORDER BY in_course ASC, s.student_no ASC "
                    + "LIMIT ?";

    public List<StudentSearchHit> search(Connection conn, long courseId, String keyword, int limit) {
        List<StudentSearchHit> result = new ArrayList<>();
        String like = "%" + escapeLike(keyword) + "%";
        try (PreparedStatement ps = conn.prepareStatement(SQL_SEARCH)) {
            ps.setLong(1, courseId);
            ps.setString(2, like);
            ps.setString(3, like);
            ps.setInt(4, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    StudentSearchHit hit = new StudentSearchHit();
                    hit.setAccountId(rs.getLong("account_id"));
                    hit.setStudentNo(rs.getString("student_no"));
                    hit.setDisplayName(rs.getString("display_name"));
                    hit.setClassId(rs.getLong("class_id"));
                    hit.setClassName(rs.getString("class_name"));
                    hit.setInCourse(rs.getBoolean("in_course"));
                    result.add(hit);
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("搜索学生失败：" + keyword, e);
        }
    }

    /** 把 LIKE 的通配符转成普通字符，反斜杠本身要先转 */
    private static String escapeLike(String raw) {
        return raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public List<StudentBrief> listByClass(long classId) {
        try (Connection conn = DBUtil.getConnection()) {
            return listByClass(conn, classId);
        } catch (SQLException e) {
            throw new IllegalStateException("按班级查询学生失败：" + classId, e);
        }
    }

    /**
     * 同上，但复用调用方已有的连接。
     *
     * <p>批量加入成员（S15）要在同一个事务里现取名单、再写 course_member：
     * 用独立连接会读到事务外的一瞬间，名单与快照就可能对不上。
     */
    public List<StudentBrief> listByClass(Connection conn, long classId) {
        List<StudentBrief> result = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SQL_BY_CLASS)) {
            ps.setLong(1, classId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapBrief(rs));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("按班级查询学生失败：" + classId, e);
        }
    }

    /**
     * 按账号 id 取学生档案。
     *
     * @return 查不到（账号不存在，或这个账号是教师）返回 null
     */
    public StudentBrief findBriefById(Connection conn, long accountId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapBrief(rs) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("按主键查询学生失败：" + accountId, e);
        }
    }

    private StudentBrief mapBrief(ResultSet rs) throws SQLException {
        StudentBrief s = new StudentBrief();
        s.setAccountId(rs.getLong("account_id"));
        s.setStudentNo(rs.getString("student_no"));
        s.setDisplayName(rs.getString("display_name"));
        s.setLoginName(rs.getString("login_name"));
        s.setClassId(rs.getLong("class_id"));
        s.setClassName(rs.getString("class_name"));
        s.setGender(rs.getString("gender"));s.setPhone(rs.getString("phone"));s.setEmail(rs.getString("email"));
        s.setContactVersion(rs.getInt("contact_version"));s.setContactUpdatedAt(rs.getString("contact_updated_at"));
        return s;
    }

    /**
     * 学号是否已被占用（加学生前的预检）。
     *
     * <p>预检只是为了让提示快一点、准一点；真正保证唯一的是 uk_student_no，
     * 两个教师同时提交同一个学号时，后一个会在 INSERT 上撞键，
     * 由调用方按 409 处理，不能只依赖这一次查询。
     */
    public boolean studentNoTaken(Connection conn, String studentNo) {
        String sql = "SELECT 1 FROM student WHERE student_no = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询学号是否占用失败：" + studentNo, e);
        }
    }

    /**
     * 写学生档案。与账号在同一个事务里，任一失败一起回滚（S07 验收第 4 条）。
     */
    public void insert(Connection conn, long accountId, String studentNo, long classId) {
        String sql = "INSERT INTO student (account_id, student_no, class_id) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, accountId);
            ps.setString(2, studentNo);
            ps.setLong(3, classId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("写入学生档案失败：" + studentNo, e);
        }
    }

    /**
     * 学号是否已被 <b>别的</b> 学生占用。
     *
     * <p>改名场景不能直接用 {@link #studentNoTaken}：学生只改姓名、学号原样提交时，
     * 那次查询会查到他自己，于是"没动学号"也被判成冲突。
     */
    public boolean studentNoTakenByOther(Connection conn, String studentNo, long accountId) {
        String sql = "SELECT 1 FROM student WHERE student_no = ? AND account_id <> ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentNo);
            ps.setLong(2, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询学号是否占用失败：" + studentNo, e);
        }
    }

    /**
     * 改学号与当前班级。
     *
     * <p>只动这两列。course_member.class_snapshot_id 是"加入课程时的班级"，
     * 转班后不跟着改（BR05），已有成绩也按成绩单挂在原分组上，因此都不在这里。
     */
    public int update(Connection conn, long accountId, String studentNo, long classId) {
        String sql = "UPDATE student SET student_no = ?, class_id = ? WHERE account_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentNo);
            ps.setLong(2, classId);
            ps.setLong(3, accountId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("更新学生档案失败：" + accountId, e);
        }
    }

    /** 该学生被多少条课程成员记录引用（S10 的第一道门槛） */
    public int countCourseRefs(Connection conn, long accountId) {
        return count(conn, "SELECT COUNT(*) FROM course_member WHERE student_id = ?", accountId);
    }

    /** 该学生有多少条成绩记录（S10 的第二道门槛） */
    public int countGradeRefs(Connection conn, long accountId) {
        return count(conn, "SELECT COUNT(*) FROM grade WHERE student_id = ?", accountId);
    }

    /**
     * 删学生档案。
     *
     * <p>只删 student 这一行；account 由调用方一并删掉，两行同在一笔事务里。
     * 反过来让外键级联（删 account 带掉 student）也行，但那样"删掉的是一份档案还是一个账号"
     * 就藏在表结构里了，读代码时看不出来。
     */
    public int delete(Connection conn, long accountId) {
        String sql = "DELETE FROM student WHERE account_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, accountId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("删除学生档案失败：" + accountId, e);
        }
    }

    private int count(Connection conn, String sql, long accountId) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("统计学生引用失败：" + accountId, e);
        }
    }
}
