package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.CourseDao;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Course;
import com.chasetj36.gradekeeper.model.CourseSettings;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 课程维护。目前只有录分口径（BR20）。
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
