package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.common.PasswordUtil;
import com.chasetj36.gradekeeper.dao.AccountDao;
import com.chasetj36.gradekeeper.dao.ClassDao;
import com.chasetj36.gradekeeper.dao.StudentDao;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Clazz;
import com.chasetj36.gradekeeper.model.StudentCreate;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 班级与学生档案维护。
 *
 * <p>目前只有添加学生（S07）。班级的新建、改名、删除（S04—S06）将来也挂在这里，
 * 因为它们共用"班级名称唯一"和"有人就不能删"这两条规则。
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

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentNo", studentNo);
        result.put("displayName", name);

        try (Connection conn = DBUtil.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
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

                conn.commit();

                result.put("accountId", accountId);
                result.put("classId", clazz.getId());
                result.put("className", clazz.getName());
                result.put("loginName", loginName);
                // 明文只在这里出现一次，之后库里只有哈希（需求 4.3 教学初始口令）
                result.put("initialPassword", initialPassword);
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
            throw new IllegalStateException("添加学生失败：" + studentNo, e);
        }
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
