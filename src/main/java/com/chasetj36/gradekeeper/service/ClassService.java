package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.PasswordUtil;
import com.chasetj36.gradekeeper.dao.AccountDao;
import com.chasetj36.gradekeeper.dao.ClassDao;
import com.chasetj36.gradekeeper.dao.StudentDao;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Clazz;
import com.chasetj36.gradekeeper.model.StudentBrief;
import com.chasetj36.gradekeeper.model.StudentCreate;
import com.chasetj36.gradekeeper.model.StudentForm;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * 班级与学生档案维护。
 *
 * <p>放在一个类里不是偷懒：两条主线共用同一套判断——名称唯一、被引用就不能删。
 * 拆成两个服务后，改名与删除要各自再查一遍对方表，反而容易漏。
 *
 * <ul>
 *   <li>班级 S04 新建 / S05 改名 / S06 删除</li>
 *   <li>学生 S07 添加 / S09 修正 / S10 删除</li>
 * </ul>
 */
public class ClassService {

    /** student.account_id 与 account.display_name 都是 VARCHAR(50)，超长会被 MySQL 拒掉 */
    private static final int NAME_MAX = 50;

    /** student.student_no 是 VARCHAR(20) */
    private static final int STUDENT_NO_MAX = 20;

    /**
     * 登录名追加后缀时的尝试上限。
     *
     * <p>正常情况一两次就够；给上限是为了万一后缀全被占（比如有人拿学号批量建过账号）
     * 时能报一句人能看懂的话，而不是死循环。
     */
    private static final int LOGIN_TRY_LIMIT = 20;

    private final ClassDao classDao = new ClassDao();
    private final StudentDao studentDao = new StudentDao();
    private final AccountDao accountDao = new AccountDao();

    /**
     * 在指定班级添加学生，并同步建立登录账号（S07）。
     *
     * <p>账号、档案、班级归属三件事必须同生共死：只写了账号没写档案，
     * 目录里看不到这个人，他却能登录；只写了档案没写账号，名单上有名字却登不进去。
     * 因此两步写在同一笔事务里，任一步失败整体回滚。
     *
     * @return 新建学生的关键信息，含只在本次返回的初始口令
     */
    public Map<String, Object> addStudent(long classId, StudentCreate form) {
        if (form == null) {
            throw ApiException.badRequest("请求内容为空");
        }

        String studentNo = checkStudentNo(form.getStudentNo());
        String name = checkName(form.getName());

        return inTransaction(conn -> {
            Clazz clazz = classDao.findById(conn, classId);
            if (clazz == null) {
                throw ApiException.notFound("班级不存在：" + classId);
            }

            if (studentDao.studentNoTaken(conn, studentNo)) {
                throw ApiException.conflict("STUDENT_NO_TAKEN",
                        "学号 " + studentNo + " 已被占用，请核对后换一个（BR03）");
            }

            // 登录名默认取学号；已被占用（改过学号的老学生、或与教师登录名撞上）
            // 就追加后缀，并把最终值返回给教师，否则他没法告诉学生该用哪个名字登录
            String loginName = availableLogin(conn, studentNo);
            String initialPassword = PasswordUtil.generateInitial();

            long accountId;
            try {
                accountId = accountDao.insertStudent(conn, loginName,
                        PasswordUtil.hash(initialPassword), name);
                studentDao.insert(conn, accountId, studentNo, classId);
            } catch (IllegalStateException e) {
                // 预检与写入之间还有窗口：两个教师同时录同一学号时靠唯一键兜底
                if (e.getCause() instanceof SQLIntegrityConstraintViolationException) {
                    throw ApiException.conflict("STUDENT_NO_TAKEN",
                            "学号 " + studentNo + " 已被占用，请核对后换一个（BR03）");
                }
                throw e;
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("studentNo", studentNo);
            result.put("displayName", name);
            result.put("accountId", accountId);
            result.put("classId", clazz.getId());
            result.put("className", clazz.getName());
            result.put("loginName", loginName);
            // 明文只在这里出现一次，之后库里只有哈希（需求 4.3 教学初始口令）
            result.put("initialPassword", initialPassword);
            return result;
        }, "添加学生失败：" + studentNo);
    }

    /**
     * 修正学生的学号、姓名与当前班级（S09）。
     *
     * <p>三件事必须一起成功：改了姓名没改学号、或档案改了账号没改，都会让目录与登录对不上。
     * 因此合并成一笔事务，任一判断不通过就整体回滚，原资料保持不变（S09 验收第 2 条）。
     *
     * <p>刻意不碰的三个值：登录名创建后不再改变（BR03，S09 验收第 3 条要求即使用户夹带也不改）、
     * course_member.class_snapshot_id 记的是加入课程时的班级（BR05），
     * 以及 grade 里已有的成绩——转班不等于重新分组成绩。
     */
    public StudentBrief studentDetails(long accountId) {
        try(Connection c=DBUtil.getConnection()) {
            StudentBrief student=studentDao.findBriefById(c,accountId);
            if(student==null)throw ApiException.notFound("学生不存在");
            return student;
        }catch(SQLException e){throw new IllegalStateException("读取学生资料失败",e);}
    }

    public Map<String, Object> updateStudent(long accountId, StudentForm form) {
        if (form == null) {
            throw ApiException.badRequest("请求内容为空");
        }

        String studentNo = checkStudentNo(form.getStudentNo());
        String name = checkName(form.getName());
        if (form.getClassId() == null) {
            throw ApiException.badRequest("CLASS_REQUIRED", "请选择当前班级", null);
        }

        return inTransaction(conn -> {
            StudentBrief before = studentDao.findBriefById(conn, accountId);
            if (before == null) {
                throw ApiException.notFound("学生不存在：" + accountId);
            }

            // 只判"是否被别人占用"：学号没有改动时不能算冲突，否则只改姓名也会被自己的旧学号拦住
            if (studentDao.studentNoTakenByOther(conn, studentNo, accountId)) {
                throw ApiException.conflict("STUDENT_NO_TAKEN",
                        "学号 " + studentNo + " 已被其他学生占用，请核对后换一个");
            }

            Clazz target = classDao.findById(conn, form.getClassId());
            if (target == null) {
                throw ApiException.badRequest("CLASS_NOT_FOUND",
                        "目标班级不存在（可能刚被其他教师删除），请刷新后重新选择", null);
            }

            accountDao.updateDisplayName(conn, accountId, name);
            studentDao.update(conn, accountId, studentNo, target.getId());
            if (form.getGender()!=null) {
                String gender=ContactProfileService.gender(form.getGender());
                try(var statement=conn.prepareStatement("UPDATE student SET gender=? WHERE account_id=?")) {
                    statement.setString(1,gender);statement.setLong(2,accountId);statement.executeUpdate();
                } catch(SQLException e) { throw new IllegalStateException("更新性别失败",e); }
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("accountId", accountId);
            result.put("studentNo", studentNo);
            result.put("displayName", name);
            result.put("classId", target.getId());
            result.put("className", target.getName());
            // 学号可能已经变了，登录名仍是建号时那一个：把它回给前端，教师才不会让学生拿新学号登录
            result.put("loginName", before.getLoginName());
            result.put("previousClassName", before.getClassName());
            return result;
        }, "修改学生资料失败：" + accountId);
    }

    /**
     * 删除误建的学生（S10）。
     *
     * <p>两道门槛：没有课程成员关系、没有成绩记录。任一成立就拒绝并说清是哪一类、多少条，
     * 因为这两种引用在界面上的解除入口都不在本页，教师需要知道该先去哪。
     *
     * <p>档案与账号一笔事务里一起删：只删账号会留下孤儿档案（外键级联会带走，但顺序就不受控了），
     * 只删档案则人从目录上消失却还能登录。删除途中任何一步失败都整体回滚，
     * 不会出现"账号在、档案没了"的残缺数据（S10 验收第 3 条）。
     */
    public Map<String, Object> deleteStudent(long accountId) {
        return inTransaction(conn -> {
            StudentBrief student = studentDao.findBriefById(conn, accountId);
            if (student == null) {
                throw ApiException.notFound("学生不存在：" + accountId);
            }

            String blocker = describeStudentBlocker(conn, accountId);
            if (blocker != null) {
                throw ApiException.conflict("STUDENT_IN_USE", blocker);
            }

            int accounts;
            try {
                studentDao.delete(conn, accountId);
                accounts = accountDao.deleteStudentAccount(conn, accountId);
            } catch (IllegalStateException e) {
                // 检查与删除之间有人把这个学生加进了课程：外键会挡住，翻成同一句人能看懂的话
                if (e.getCause() instanceof SQLIntegrityConstraintViolationException) {
                    String late = describeStudentBlocker(conn, accountId);
                    throw ApiException.conflict("STUDENT_IN_USE",
                            late != null ? late : "该学生刚被加入课程，请刷新后再试");
                }
                throw e;
            }

            if (accounts == 0) {
                // 档案删了、账号没删：靠事务回滚把档案还回去，而不是留个半成品
                throw ApiException.conflict("STUDENT_IN_USE",
                        "该账号不是学生账号，已取消删除");
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("accountId", accountId);
            result.put("studentNo", student.getStudentNo());
            result.put("displayName", student.getDisplayName());
            return result;
        }, "删除学生失败：" + accountId);
    }

    /** @return null 表示两道门槛都通过，可以删 */
    private String describeStudentBlocker(Connection conn, long accountId) {
        int courses = studentDao.countCourseRefs(conn, accountId);
        if (courses > 0) {
            return "该学生已在 " + courses + " 门课程中，请先在课程工作台把他移出后再删除（S10）。";
        }

        int grades = studentDao.countGradeRefs(conn, accountId);
        if (grades > 0) {
            return "该学生有 " + grades + " 条成绩记录，删除会破坏成绩单完整性，已拒绝。";
        }
        return null;
    }

    /**
     * 一笔事务的通用外壳。
     *
     * <p>三个写操作（加、改、删学生）都是"先判断再写两张表"，判断不通过必须整体回滚。
     * 这段开关自动提交、提交、回滚、复原的代码写三遍最容易在不同分支上出现细微差异，
     * 因此收成一处。
     */
    private <T> T inTransaction(Function<Connection, T> work, String failMessage) {
        try (Connection conn = DBUtil.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.apply(conn);
                conn.commit();
                return result;
            } catch (RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                    // 回滚失败没有补救手段，原始异常更重要
                }
                throw e;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // 连接即将归还连接池，自动提交状态由池重置
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException(failMessage, e);
        }
    }

    /**
     * 新建班级（S04）。
     *
     * <p>班级是共享目录，不归属某个教师：S04 的验收写的是"其他教师刷新后也能看到"，
     * 所以这里不写 teacher_id，clazz 表也没有这个列。
     */
    public Clazz createClass(String rawName) {
        String name = checkClassName(rawName);

        try (Connection conn = DBUtil.getConnection()) {
            Long owner = classDao.findIdByName(conn, name);
            // 预检给出人能读懂的提示；真正保证唯一的是 uk_clazz_name
            if (owner != null) {
                throw ApiException.conflict("CLASS_NAME_TAKEN",
                        "已有班级叫「" + name + "」，请换一个名称");
            }

            long id;
            try {
                id = classDao.insert(conn, name);
            } catch (IllegalStateException e) {
                if (e.getCause() instanceof SQLIntegrityConstraintViolationException) {
                    throw ApiException.conflict("CLASS_NAME_TAKEN",
                            "已有班级叫「" + name + "」，请换一个名称");
                }
                throw e;
            }

            Clazz created = new Clazz();
            created.setId(id);
            created.setName(name);
            created.setStudentCount(0);
            return created;
        } catch (SQLException e) {
            throw new IllegalStateException("新建班级失败：" + name, e);
        }
    }

    /**
     * 改班级名称（S05）。
     *
     * <p>只改名称这一列。学生归属、课程分组、成绩单存的都是 clazz.id，
     * 改名字不动 id，三者自然保持不变——这正是 S05 要求的结果。
     */
    public Clazz renameClass(long id, String rawName) {
        String name = checkClassName(rawName);

        try (Connection conn = DBUtil.getConnection()) {
            Clazz clazz = classDao.findById(conn, id);
            if (clazz == null) {
                throw ApiException.notFound("班级不存在：" + id);
            }

            Long owner = classDao.findIdByName(conn, name);
            // 改成一个一模一样的名字（含大小写差异）不算冲突，直接当成功返回，
            // 否则教师只是点开看一眼就保存，也会被自己的名字拦住
            if (owner != null && owner != id) {
                throw ApiException.conflict("CLASS_NAME_TAKEN",
                        "已有班级叫「" + name + "」，请换一个名称");
            }

            try {
                classDao.updateName(conn, id, name);
            } catch (IllegalStateException e) {
                if (e.getCause() instanceof SQLIntegrityConstraintViolationException) {
                    throw ApiException.conflict("CLASS_NAME_TAKEN",
                            "已有班级叫「" + name + "」，请换一个名称");
                }
                throw e;
            }

            clazz.setName(name);
            return clazz;
        } catch (SQLException e) {
            throw new IllegalStateException("修改班级名称失败：" + id, e);
        }
    }

    /**
     * 删除班级（S06）。
     *
     * <p>三道门槛，缺一不可：班里有学生、被课程成员分组引用、被成绩单引用，
     * 任意一条成立就拒绝。前两条是 S06 的字面要求，第三条来自表结构——
     * grade_sheet.class_id 是 RESTRICT 外键，不先挡住就会在 DELETE 上抛 SQL 异常，
     * 变成一句没人看得懂的 500。
     */
    public Map<String, Object> deleteClass(long id) {
        try (Connection conn = DBUtil.getConnection()) {
            Clazz clazz = classDao.findById(conn, id);
            if (clazz == null) {
                throw ApiException.notFound("班级不存在：" + id);
            }

            String blocker = describeBlocker(conn, id);
            if (blocker != null) {
                throw ApiException.conflict("CLASS_IN_USE", blocker);
            }

            int removed = classDao.delete(conn, id);
            if (removed == 0) {
                // 检查与删除之间有人加了学生或建了成绩单：重算一次，把真实原因说出来
                String late = describeBlocker(conn, id);
                throw ApiException.conflict("CLASS_IN_USE",
                        late != null ? late : "班级刚被改动，请刷新后再试");
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", clazz.getId());
            result.put("name", clazz.getName());
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("删除班级失败：" + id, e);
        }
    }

    /**
     * 说清楚为什么不能删：只报"不能删除"教师没法处理，必须给出是哪一类、多少个。
     *
     * @return null 表示三道门槛都通过，可以删
     */
    private String describeBlocker(Connection conn, long id) {
        int students = classDao.countStudents(conn, id);
        if (students > 0) {
            return "该班级还有 " + students + " 名学生，请先把学生转到其他班级或删除。";
        }

        int members = classDao.countMemberRefs(conn, id);
        if (members > 0) {
            return "该班级被 " + members + " 条课程成员记录引用，"
                    + "请先在相应课程中移出这些学生后再删除班级。";
        }

        int sheets = classDao.countSheetRefs(conn, id);
        if (sheets > 0) {
            return "该班级被 " + sheets + " 张成绩单引用，删除会破坏已有成绩记录。";
        }
        return null;
    }

    /**
     * 班级名称：非空、不超过 50 字符。
     *
     * <p>clazz.name 是 VARCHAR(50) 且唯一。这里不限制字符集，
     * 因为学校命名习惯差异很大（"软工2501"、"2025级软工1班"、"Software-2501"都有）。
     */
    private String checkClassName(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            throw ApiException.badRequest("请填写班级名称");
        }
        if (value.length() > NAME_MAX) {
            throw ApiException.badRequest("班级名称不能超过 " + NAME_MAX + " 个字符");
        }
        return value;
    }

    /**
     * 取一个没被占用的登录名：先试学号本身，再试 学号-2、学号-3……
     *
     * <p>后缀用连字符而不是直接拼数字，是为了让"2026010101"和"20260101012"看起来仍是两个值，
     * 否则学号相邻的两个人在名单上容易看串行。
     */
    private String availableLogin(Connection conn, String base) {
        if (!accountDao.loginTaken(conn, base)) {
            return base;
        }
        for (int i = 2; i <= LOGIN_TRY_LIMIT; i++) {
            String candidate = base + "-" + i;
            if (!accountDao.loginTaken(conn, candidate)) {
                return candidate;
            }
        }
        throw ApiException.conflict("LOGIN_NAME_TAKEN",
                "学号 " + base + " 对应的登录名已被大量占用，请先核对目录里是否已有该学生");
    }

    /**
     * 学号：非空、不超过 20 字符、不含空白。
     *
     * <p>需求 4.3 只约定"由教师录入、全局唯一"，没规定字符集，因此这里不限制字母或数字，
     * 只挡掉会让登录出问题的两种输入：超长（库里存不下）和含空白（登录页会把首尾空格
     * 当成分隔符，学生照抄带空格的名字永远登不进去）。
     */
    private String checkStudentNo(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            throw ApiException.badRequest("请填写学号");
        }
        if (value.length() > STUDENT_NO_MAX) {
            throw ApiException.badRequest("学号不能超过 " + STUDENT_NO_MAX + " 个字符");
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.isWhitespace(value.charAt(i))) {
                throw ApiException.badRequest("学号中不能包含空格");
            }
        }
        return value;
    }

    private String checkName(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            throw ApiException.badRequest("请填写姓名");
        }
        if (value.length() > NAME_MAX) {
            throw ApiException.badRequest("姓名不能超过 " + NAME_MAX + " 个字符");
        }
        return value;
    }
}
