package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.CourseDao;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Course;
import com.chasetj36.gradekeeper.model.CourseCreate;
import com.chasetj36.gradekeeper.model.CourseSettings;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 课程维护：新建课程（S12）与录分口径（BR20）。
 *
 * <p>口径三项存放在 course 表上，与课程一对一，没有单独的默认值表；
 * 因此原型的"全局设置"在实现上就是"把本人名下所有课程改成同一组值"。
 * 每门课仍各自保存自己的值，某门课日后单独调过也不会被别人的设置牵连。
 */
public class CourseService {

    /**
     * DECIMAL(6,2) 能存到的最大值。
     *
     * <p>这个上限不拦，MySQL 在非严格模式下会把超出的值截断成边界值，
     * 教师填了 100000 却发现上限变成 9999.99，中间没有任何提示。
     */
    private static final BigDecimal MAX_LIMIT = new BigDecimal("9999.99");

    private final CourseDao dao = new CourseDao();

    /** 课程代码规则：2-20 位大写字母、数字或连字符（BR03） */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9-]{2,20}$");

    /** 表里 name 是 VARCHAR(100)，超长会被 MySQL 拒掉并抛一个看不懂的异常 */
    private static final int NAME_MAX = 100;

    /** 教师名下还没有任何课程时，新建课程用的口径，与库默认值一致 */
    private static final BigDecimal DEFAULT_MAX = new BigDecimal("100.00");
    private static final int DEFAULT_DECIMALS = 1;
    private static final BigDecimal DEFAULT_PASS = new BigDecimal("60.00");

    /**
     * 新建课程（原型 S12）。
     *
     * <p>只收代码与名称两项：归属教师取自登录态，录分口径沿用本人最近一门课，
     * 这样建完课列表页的「录分设置」仍然是一致的，不会一建课就冒出"各门不一致"。
     *
     * <p>代码不做大小写自动转换。转成大写看着省事，但用户填的是 java-web、
     * 存进去变成 JAVA-WEB，之后按原来的记忆去搜就搜不到——宁可退回一步让他改。
     */
    public Course createCourse(long teacherId, CourseCreate form) {
        if (form == null) {
            throw ApiException.badRequest("请求内容为空");
        }

        String code = checkCode(form.getCode());
        String name = checkName(form.getName());

        try (Connection conn = DBUtil.getConnection()) {
            if (dao.codeTaken(conn, code)) {
                throw ApiException.conflict("COURSE_CODE_TAKEN",
                        "该课程代码已被占用，请更换一个（BR03）");
            }

            Course last = dao.latestSettingsOf(conn, teacherId);
            BigDecimal max = last == null ? DEFAULT_MAX : last.getMaxScore();
            int decimals = last == null ? DEFAULT_DECIMALS : last.getDecimalPlaces();
            BigDecimal pass = last == null ? DEFAULT_PASS : last.getPassScore();

            long id;
            try {
                id = dao.insertCourse(conn, code, name, teacherId, max, decimals, pass);
            } catch (IllegalStateException e) {
                // 上面的检查与写入之间有个窗口：两个人同时建同一个代码时，
                // 谁先查都查不到，最后靠 uk_course_code 兜底，这里把它翻成人话
                if (e.getCause() instanceof SQLIntegrityConstraintViolationException) {
                    throw ApiException.conflict("COURSE_CODE_TAKEN",
                            "该课程代码已被占用，请更换一个（BR03）");
                }
                throw e;
            }
            return dao.findById(id);
        } catch (SQLException e) {
            throw new IllegalStateException("新建课程失败：" + code, e);
        }
    }

    /**
     * 修正课程代码或名称（S14）。
     *
     * <p>只有代码与名称两项可改：归属教师在建课时定死，口径由「录分设置」统一管，
     * 三者各有自己的入口，不挤在同一个弹窗里。
     *
     * <p>已有成员与已确认的成绩单都不受改名影响——成绩单里存的是 course_id，
     * 代码和名称只是课程自己的标签，改标签不会动到任何一条成绩。
     */
    public Course renameCourse(long teacherId, long courseId, CourseCreate form) {
        if (form == null) {
            throw ApiException.badRequest("请求内容为空");
        }

        String code = checkCode(form.getCode());
        String name = checkName(form.getName());

        try (Connection conn = DBUtil.getConnection()) {
            Course existing = dao.findById(conn, courseId);
            if (existing == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (existing.getTeacherId() != teacherId) {
                throw ApiException.forbidden("无权修改该课程");
            }

            // 代码没动就不必查重：否则改名称时，自己的旧代码会把自己拦下来
            if (!code.equals(existing.getCode()) && dao.codeTakenByOther(conn, code, courseId)) {
                throw ApiException.conflict("COURSE_CODE_TAKEN",
                        "该课程代码已被占用，请更换一个（BR03）");
            }

            try {
                dao.updateCourse(conn, courseId, teacherId, code, name);
            } catch (IllegalStateException e) {
                if (e.getCause() instanceof SQLIntegrityConstraintViolationException) {
                    // 查重与写入之间被人抢注同一个代码，靠 uk_course_code 兜底
                    throw ApiException.conflict("COURSE_CODE_TAKEN",
                            "该课程代码已被占用，请更换一个（BR03）");
                }
                throw e;
            }
            return dao.findById(conn, courseId);
        } catch (SQLException e) {
            throw new IllegalStateException("修改课程失败：" + courseId, e);
        }
    }

    /**
     * 删除课程（S13）。
     *
     * <p>成员数为 0 才允许删，哪怕这些成员一条成绩都没录：课程一旦有成员，
     * 删掉就等于替教师撤销了他还没做完的工作，这个决定不该由一次误点替人做。
     *
     * <p>成员、成绩单、成绩、汇总由外键级联清掉；变更历史没有外键，留着。
     * 历史里那条 course_id 会指向已不存在的课程，但审计记录本来就不再回查业务表（BR17）。
     */
    public Map<String, Object> deleteCourse(long teacherId, long courseId) {
        try (Connection conn = DBUtil.getConnection()) {
            Course existing = dao.findById(conn, courseId);
            if (existing == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (existing.getTeacherId() != teacherId) {
                throw ApiException.forbidden("无权删除该课程");
            }

            int members = dao.countMembers(conn, courseId);
            if (members > 0) {
                throw ApiException.conflict("COURSE_HAS_MEMBERS",
                        "「" + existing.getCode() + "」还有 " + members
                                + " 名成员，请先移除全部成员再删除");
            }

            if (dao.deleteCourse(conn, courseId, teacherId) == 0) {
                // 检查与删除之间又加进了人：重新数一次，按真实人数回话而不是笼统说失败
                int now = dao.countMembers(conn, courseId);
                throw ApiException.conflict("COURSE_HAS_MEMBERS",
                        "「" + existing.getCode() + "」现有 " + now
                                + " 名成员，请先移除全部成员再删除");
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", courseId);
            result.put("code", existing.getCode());
            result.put("name", existing.getName());
            return result;
        } catch (SQLException e) {
            throw new IllegalStateException("删除课程失败：" + courseId, e);
        }
    }

    /** 代码校验，建课与改名共用一套：两边规则一旦分叉，会出现建得进、改不进 */
    private static String checkCode(String raw) {
        String code = raw == null ? "" : raw.trim();
        if (code.isEmpty()) {
            throw ApiException.badRequest("请填写课程代码");
        }
        if (!CODE_PATTERN.matcher(code).matches()) {
            throw ApiException.badRequest("课程代码只能是 2–20 位大写字母、数字或连字符");
        }
        return code;
    }

    private static String checkName(String raw) {
        String name = raw == null ? "" : raw.trim();
        if (name.isEmpty()) {
            throw ApiException.badRequest("请填写课程名称");
        }
        if (name.length() > NAME_MAX) {
            throw ApiException.badRequest("课程名称不能超过 " + NAME_MAX + " 个字符");
        }
        return name;
    }

    /**
     * 批量设置本人全部课程的录分口径。
     *
     * <p>顺序是：先校验参数，再在事务里逐门比对"已录入的最高分"，
     * 全部通过才动笔。不能改到第三门才发现它的上限比已有分数还低——
     * 那时前两门已经写进去了，回滚也不该是唯一补救手段。
     *
     * <p>口径变更本身要留痕（BR17）：一门课带了几个班就写几条 setting 记录，
     * 共用同一个 batch_id，工作台按课程 × 班级查历史时两边都能看到。
     */
    public Map<String, Object> setSettings(long teacherId, CourseSettings form) {
        if (form == null || form.getMaxScore() == null
                || form.getDecimalPlaces() == null || form.getPassScore() == null) {
            throw ApiException.badRequest("请填写分数上限、小数位数与及格线三项");
        }

        BigDecimal max = form.getMaxScore();
        int decimals = form.getDecimalPlaces();
        BigDecimal pass = form.getPassScore();

        if (max.signum() <= 0) {
            throw ApiException.badRequest("分数上限必须大于 0");
        }
        if (max.compareTo(MAX_LIMIT) > 0) {
            throw ApiException.badRequest("分数上限不能超过 " + MAX_LIMIT.toPlainString());
        }
        /*
           库里是 DECIMAL(6,2)，第三位小数会被 MySQL 直接截掉：
           教师填 100.123、界面回显 100.12，中间没有任何提示。
           宁可拒绝，也不接受一个存进去就变样的值。
        */
        if (max.scale() > 2 || pass.scale() > 2) {
            throw ApiException.badRequest("分数上限与及格线最多保留 2 位小数");
        }
        if (decimals < 0 || decimals > 2) {
            throw ApiException.badRequest("小数位数只能是 0、1 或 2");
        }
        if (pass.signum() < 0) {
            throw ApiException.badRequest("及格线不能是负数");
        }
        if (pass.compareTo(max) > 0) {
            throw ApiException.badRequest("及格线不能高于分数上限");
        }

        return inTransaction(conn -> {
            List<Course> mine = dao.settingsOfTeacher(conn, teacherId);
            if (mine.isEmpty()) {
                throw ApiException.badRequest("您还没有课程，没有可设置的录分口径");
            }

            for (Course c : mine) {
                BigDecimal top = dao.maxSavedScore(conn, c.getId());
                if (top != null && top.compareTo(max) > 0) {
                    throw ApiException.badRequest(
                            "「" + c.getCode() + "」已录入最高分 " + plain(top)
                                    + "，分数上限不能低于已保存的分数");
                }
            }

            String newValue = describe(max, decimals, pass);
            String batchId = UUID.randomUUID().toString();
            int updated = 0;

            for (Course c : mine) {
                String oldValue = describe(c.getMaxScore(), c.getDecimalPlaces(), c.getPassScore());
                // 值没变就不写：否则每次点保存都会在历史里堆一条没有信息量的行
                if (oldValue.equals(newValue)) {
                    continue;
                }
                updated += dao.updateSettings(conn, c.getId(), teacherId, max, decimals, pass);
                for (Long classId : dao.classIdsOf(conn, c.getId())) {
                    dao.logSetting(conn, c.getId(), classId, batchId, teacherId, oldValue, newValue);
                }
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("updated", updated);
            result.put("maxScore", plain(max));
            result.put("decimalPlaces", decimals);
            result.put("passScore", plain(pass));
            result.put("batchId", batchId);
            return result;
        });
    }

    /** 留痕用的可读串，如「上限100·小数1位·及格60」；字段是 VARCHAR(50)，够放 */
    private static String describe(BigDecimal max, int decimals, BigDecimal pass) {
        return "上限" + plain(max) + "·小数" + decimals + "位·及格" + plain(pass);
    }

    /** 100.00 存进去读出来还是 100.00，历史与响应里一律去掉无意义的尾零 */
    private static String plain(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        return value.stripTrailingZeros().toPlainString();
    }

    private <T> T inTransaction(TxWork<T> work) {
        try (Connection conn = DBUtil.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                    // 回滚失败没有更好的补救手段，原始异常更重要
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
            throw new IllegalStateException("保存录分口径失败", e);
        }
    }

    private interface TxWork<T> {
        T run(Connection conn);
    }
}
