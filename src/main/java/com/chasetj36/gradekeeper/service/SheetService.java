package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.GradeSheetDao;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.ChangeEntry;
import com.chasetj36.gradekeeper.model.GradeSubmit;
import com.chasetj36.gradekeeper.model.ScoreError;
import com.chasetj36.gradekeeper.model.SheetState;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 成绩录入的业务规则。
 *
 * <p>四件事必须一起成立，所以放在一个事务里：改分数、加版本号、写变更历史、重算汇总。
 * 少了最后一步，看板上的统计就会落后于明细；少了版本号，并发保存会互相覆盖（BR12）。
 */
public class SheetService {

    /**
     * 变更历史一次最多返回多少条。
     *
     * <p>历史本身全量保留、不清理（BR18），限制的只是单次查询。
     * 一门课一学期改上百次是正常的，界面没法一屏放下，也没必要全搬。
     */
    private static final int HISTORY_LIMIT = 200;

    private final GradeSheetDao dao;
    private final ConnectionProvider connections;

    public SheetService() {
        this(new GradeSheetDao(), DBUtil::getConnection);
    }

    SheetService(GradeSheetDao dao, ConnectionProvider connections) {
        this.dao = dao;
        this.connections = connections;
    }

    interface ConnectionProvider {
        Connection open() throws SQLException;
    }

    /**
     * 为某个分组建立成绩单。
     *
     * <p>这是成绩单生命周期的起点：分组是"课程 + 加入时的班级"（BR05 快照口径），
     * 一个分组只能有一张单（BR03），所以先查后建，靠唯一键兜住并发。
     *
     * <p>建单必须同时做三件事，少一件这张单就是坏的：
     * 写入 {@code grade_sheet} 表头、按成员铺 {@code grade} 空行、重算汇总。
     * 不铺行，录分时 {@code upsert} 会插入成功，但汇总的 member_count 只数得出已有行，
     * 人数会少算；不重算汇总，看板上这张单根本没有记录。
     *
     * <p>建单不写变更历史：{@code change_log} 记的是分数的新旧值，
     * 建一张全是 NULL 的单没有发生变化，写进去只会在历史里多一条没有信息量的行。
     * 建单时间与建单人由 {@code grade_sheet.created_at} 与接口调用者本身承担。
     */
    public SheetState createSheet(long teacherId, long courseId, Long classId) {
        if (classId == null) {
            throw ApiException.badRequest("缺少分组参数，无法建立成绩单");
        }

        return inTransaction(conn -> {
            // 顺序与写接口一致：先回答"课程在不在"（404），再回答"是不是你的"（403）
            Long owner = dao.courseTeacher(conn, courseId);
            if (owner == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (owner != teacherId) {
                throw ApiException.forbidden("无权在该课程下建立成绩单");
            }

            int memberCount = dao.classMemberCount(conn, courseId, classId);
            if (memberCount == 0) {
                throw ApiException.badRequest("该分组在本课程下没有成员，无法建立成绩单");
            }

            if (dao.findSheetId(conn, courseId, classId) != null) {
                throw ApiException.conflict("SHEET_EXISTS",
                        "该分组已有成绩单，无需重复建立");
            }

            long sheetId = dao.insertSheet(conn, courseId, classId);
            int seeded = dao.seedGrades(conn, sheetId, courseId, classId);
            if (seeded != memberCount) {
                // 行数与成员数对不上说明快照口径被破坏，宁可整笔回滚也不留一张缺人的单
                throw new IllegalStateException(
                        "建单铺行数与成员数不一致：期望 " + memberCount + "，实际 " + seeded);
            }

            dao.refreshSummary(conn, sheetId);
            return dao.loadState(conn, sheetId);
        });
    }

    /**
     * 暂存：允许还有未录入项，只要求本次填的内容合法（第 3 节"暂存"的定义）。
     *
     * <p>不合法时整笔拒绝，一条都不写——半张单比没保存更糟，
     * 教师会以为已经存上了。
     */
    public SheetState saveDraft(long teacherId, long sheetId, GradeSubmit body) {
        if (body == null || body.getVersion() == null) {
            throw ApiException.badRequest("缺少版本号，无法判断是否与他人冲突，请刷新页面重试");
        }

        return inTransaction(conn -> {
            GradeSheetDao.Header h = requireEditable(conn, teacherId, sheetId, body.getVersion());

            Map<Long, GradeSheetDao.Member> members = dao.members(conn, h.getCourseId(), h.getClassId());
            Map<Long, BigDecimal> saved = dao.scores(conn, sheetId);

            Map<Long, BigDecimal> accepted = validateRows(body, members, h);

            if (dao.touchVersion(conn, sheetId, h.getVersion()) == 0) {
                throw ApiException.conflict("VERSION_CONFLICT",
                        "本成绩单已被其他窗口更新，本次暂存被拒绝，没有保存任何内容");
            }

            String batchId = UUID.randomUUID().toString();
            writeChanges(conn, teacherId, sheetId, h, saved, accepted, batchId);

            dao.refreshSummary(conn, sheetId);
            return dao.loadState(conn, sheetId);
        });
    }

    /**
     * 最终确认：该班全部成员的成绩齐备且合法才能确认，确认后整张单锁定只读。
     *
     * <p>"齐备"是指每个人都有非空分数，0 分算已录入——这一点和"未录入"必须分清，
     * 否则 0 分的学生会被当成没填，永远确认不了。
     */
    public SheetState confirm(long teacherId, long sheetId, GradeSubmit body) {
        if (body == null || body.getVersion() == null) {
            throw ApiException.badRequest("缺少版本号，无法判断是否与他人冲突，请刷新页面重试");
        }

        return inTransaction(conn -> {
            GradeSheetDao.Header h = requireEditable(conn, teacherId, sheetId, body.getVersion());

            Map<Long, GradeSheetDao.Member> members = dao.members(conn, h.getCourseId(), h.getClassId());
            if (members.isEmpty()) {
                throw ApiException.badRequest("这个分组还没有成员，没有可确认的成绩单");
            }

            Map<Long, BigDecimal> saved = dao.scores(conn, sheetId);
            Map<Long, BigDecimal> accepted = validateRows(body, members, h);
            Map<Long, BigDecimal> finalScores = new LinkedHashMap<>(saved);
            finalScores.putAll(accepted);
            List<String> missing = new ArrayList<>();
            for (GradeSheetDao.Member m : members.values()) {
                if (finalScores.get(m.getStudentId()) == null) {
                    missing.add(m.getDisplayName());
                }
            }
            if (!missing.isEmpty()) {
                throw ApiException.badRequest("INCOMPLETE_SHEET",
                        "还有 " + missing.size() + " 人没有录入成绩，不能最终确认（0 分算已录入）",
                        Map.of("missing", missing, "count", missing.size()));
            }

            // 本次未提交的旧分数也须符合当前课程规则。
            List<ScoreError> finalErrors = new ArrayList<>();
            for (GradeSheetDao.Member m : members.values()) {
                String problem = checkScore(finalScores.get(m.getStudentId()), h);
                if (problem != null) {
                    finalErrors.add(new ScoreError(m.getStudentId(), m.getStudentNo(),
                            m.getDisplayName(), plain(finalScores.get(m.getStudentId())), problem));
                }
            }
            if (!finalErrors.isEmpty()) {
                throw ApiException.badRequest("INVALID_SCORES", "成绩未通过当前录分规则，未公布任何修改",
                        Map.of("errors", finalErrors));
            }

            if (dao.confirm(conn, sheetId, h.getVersion(), teacherId) == 0) {
                throw ApiException.conflict("VERSION_CONFLICT",
                        "本成绩单已被其他窗口更新，本次确认被拒绝，没有做任何修改");
            }

            String batchId = UUID.randomUUID().toString();
            writeChanges(conn, teacherId, sheetId, h, saved, accepted, batchId);

            // 确认即公布：把当前分数冻结进 published_score，学生端只读这一列。
            // 与改状态同事务，要么两件事都成，要么都不成——
            // 若漏了这一步，学生会看到"已公布但没有分数"，比不公布更难解释。
            dao.recordPublication(conn, sheetId, body.getPublicationNote());
            dao.publishScores(conn, sheetId);
            dao.notifyPublication(conn, sheetId);

            dao.log(conn, h.getCourseId(), h.getClassId(), sheetId, batchId,
                    teacherId, "confirm", null, "draft", "confirmed", null);

            dao.refreshSummary(conn, sheetId);
            return dao.loadState(conn, sheetId);
        });
    }

    /**
     * 解锁：把已确认的成绩单退回草稿，允许重新录分（BR19）。
     *
     * <p>解锁不是"取消公布"。确认痕迹（确认人、确认时间）原样保留，学生端在
     * 重新确认之前仍然看到上一次公布的分数——只是教师这边恢复可编辑。
     * 所以这里<b>不重算汇总</b>：明细一行都没变，重算只会白跑一次存储过程。
     *
     * <p>解锁本身也要二次确认（原型 S32）。界面上的确认弹窗挡不住脚本重放，
     * 所以服务端照样校验状态与版本号，不能因为"用户已经点过一次"就放宽。
     */
    public SheetState unlock(long teacherId, long sheetId, GradeSubmit body) {
        if (body == null || body.getVersion() == null) {
            throw ApiException.badRequest("缺少版本号，无法判断是否与他人冲突，请刷新页面重试");
        }

        return inTransaction(conn -> {
            GradeSheetDao.Header h = requireOwned(conn, teacherId, sheetId);

            // 已经不是已确认态还来解锁，多半是另一个窗口刚解锁过。
            // 用 409 而不是静默成功：前端据此提示"别人已经解锁了"，而不是假装自己做成了。
            if (!"confirmed".equals(h.getStatus())) {
                throw ApiException.conflict("SHEET_NOT_LOCKED",
                        "本成绩单当前不是已确认状态，无需解锁（可能已在其他窗口解锁）");
            }
            if (h.getVersion() != body.getVersion()) {
                throw ApiException.conflict("VERSION_CONFLICT",
                        "本成绩单已被其他窗口更新，本次解锁被拒绝，没有做任何修改");
            }
            if (dao.unlock(conn, sheetId, body.getVersion()) == 0) {
                throw ApiException.conflict("VERSION_CONFLICT",
                        "本成绩单已被其他窗口更新，本次解锁被拒绝，没有做任何修改");
            }

            dao.log(conn, h.getCourseId(), h.getClassId(), sheetId, UUID.randomUUID().toString(),
                    teacherId, "unlock", null, "confirmed", "draft", null);

            return dao.loadState(conn, sheetId);
        });
    }

    /**
     * 一张成绩单的变更历史，最新在前。
     *
     * <p>只读，所以单独开连接、不加行锁——教师翻历史的时候不该把这张单锁住，
     * 否则同一门课的另一个窗口连暂存都做不了。
     *
     * <p>权限判断和写接口一致：先回答"有没有这张单"（404），再回答"是不是你的"（403）。
     */
    public List<ChangeEntry> history(long teacherId, long sheetId) {
        try (Connection conn = connections.open()) {
            GradeSheetDao.Header h = dao.header(conn, sheetId);
            if (h == null) {
                throw ApiException.notFound("成绩单不存在：" + sheetId);
            }
            if (h.getTeacherId() != teacherId) {
                throw ApiException.forbidden("无权查看该成绩单的变更历史");
            }
            return dao.history(conn, sheetId, HISTORY_LIMIT);
        } catch (SQLException e) {
            throw new IllegalStateException("读取变更历史失败", e);
        }
    }

    /** 暂存与确认共用逐行校验，任何一行不合法都拒绝整笔请求。 */
    private Map<Long, BigDecimal> validateRows(GradeSubmit body,
            Map<Long, GradeSheetDao.Member> members, GradeSheetDao.Header h) {
        List<ScoreError> errors = new ArrayList<>();
        Map<Long, BigDecimal> accepted = new LinkedHashMap<>();

        List<GradeSubmit.Row> rows = body.getRows() == null ? new ArrayList<>() : body.getRows();
        for (GradeSubmit.Row row : rows) {
            if (row == null || row.getStudentId() == null) {
                throw ApiException.badRequest("成绩行缺少学生编号，本次未保存");
            }
            if (accepted.containsKey(row.getStudentId())) {
                throw ApiException.badRequest("同一学生重复提交，本次未保存");
            }
            GradeSheetDao.Member member = members.get(row.getStudentId());
            if (member == null) {
                errors.add(new ScoreError(row.getStudentId(), null, null, row.getScore(),
                        "不属于本班，无法录入"));
                continue;
            }

            String raw = row.getScore() == null ? "" : row.getScore().trim();
            if (raw.isEmpty()) {
                // 空串与 null 都表示未录入；写进去是 NULL，不是 0
                accepted.put(row.getStudentId(), null);
                continue;
            }

            BigDecimal value;
            try {
                value = new BigDecimal(raw);
            } catch (NumberFormatException e) {
                errors.add(new ScoreError(row.getStudentId(), member.getStudentNo(),
                        member.getDisplayName(), raw, "不是有效数字"));
                continue;
            }

            String problem = checkScore(value, h);
            if (problem != null) {
                errors.add(new ScoreError(row.getStudentId(), member.getStudentNo(),
                        member.getDisplayName(), raw, problem));
                continue;
            }
            accepted.put(row.getStudentId(), value);
        }

        if (!errors.isEmpty()) {
            // 携带逐行明细：前端要按行显示"谁、填了多少、为什么不行"（原型 S19）
            throw ApiException.badRequest("INVALID_SCORES",
                    "以下填写不合法，本笔成绩单未保存其中任何一部分",
                    Map.of("errors", errors));
        }

        return accepted;
    }

    private void writeChanges(Connection conn, long teacherId, long sheetId, GradeSheetDao.Header h,
            Map<Long, BigDecimal> saved, Map<Long, BigDecimal> accepted, String batchId) {
        for (Map.Entry<Long, BigDecimal> entry : accepted.entrySet()) {
            BigDecimal before = saved.get(entry.getKey());
            BigDecimal after = entry.getValue();
            if (sameScore(before, after)) {
                continue;
            }

            dao.upsertGrade(conn, sheetId, entry.getKey(), after, teacherId);

            // 首次录入、改分、清空是三种不同动作，变更历史要能分清
            String action = before == null ? "stage" : (after == null ? "clear" : "update");
            dao.log(conn, h.getCourseId(), h.getClassId(), sheetId, batchId, teacherId,
                    action, entry.getKey(), plain(before), plain(after), null);
        }

    }

    /**
     * 分数的口径校验，返回 null 表示合法。
     *
     * <p>小数位比较用去掉末尾零之后的有效位数：库里存的是 DECIMAL(6,2)，
     * 59.9 读出来是 59.90，如果直接按 scale 比，教师什么都没改也会被判成"两位小数"。
     */
    private String checkScore(BigDecimal value, GradeSheetDao.Header h) {
        if (value.signum() < 0) {
            return "分数不能为负数";
        }
        if (value.compareTo(h.getMaxScore()) > 0) {
            return "超过 " + h.getMaxScore().stripTrailingZeros().toPlainString() + " 分上限";
        }
        int scale = Math.max(0, value.stripTrailingZeros().scale());
        if (scale > h.getDecimalPlaces()) {
            return h.getDecimalPlaces() == 0
                    ? "只能填整数"
                    : "最多保留 " + h.getDecimalPlaces() + " 位小数";
        }
        return null;
    }

    /**
     * 取出成绩单并确认归属，不做状态判断。
     *
     * <p>顺序是有意的：先回答"有没有这张单"（404），再回答"是不是你的"（403）。
     * 反过来会让没权限的人从错误码里探出单子是否存在。
     */
    private GradeSheetDao.Header requireOwned(Connection conn, long teacherId, long sheetId) {
        GradeSheetDao.Header h = dao.lockHeader(conn, sheetId);
        if (h == null) {
            throw ApiException.notFound("成绩单不存在：" + sheetId);
        }
        if (h.getTeacherId() != teacherId) {
            throw ApiException.forbidden("无权修改该成绩单");
        }
        return h;
    }

    /**
     * 在归属之上再要求"现在能改"：未确认、版本对得上。
     *
     * <p>两个失败都用 409：这不是用户填错了内容（400），而是别人的操作改变了他看到的界面，
     * 让他先看最新值再决定。混成 400 前端只能给一句笼统提示。
     */
    private GradeSheetDao.Header requireEditable(Connection conn, long teacherId, long sheetId, int version) {
        GradeSheetDao.Header h = requireOwned(conn, teacherId, sheetId);
        if ("confirmed".equals(h.getStatus())) {
            throw ApiException.conflict("SHEET_LOCKED",
                    "该成绩单已最终确认，需先解锁才能修改");
        }
        if (h.getVersion() != version) {
            throw ApiException.conflict("VERSION_CONFLICT",
                    "本成绩单已被其他窗口更新，为避免覆盖他人已保存的结果，本次操作被拒绝");
        }
        return h;
    }

    private boolean sameScore(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return a == null && b == null;
        }
        return a.compareTo(b) == 0;
    }

    /** 变更历史里存的是字符串，统一用两位小数，便于前后对照 */
    private String plain(BigDecimal value) {
        return value == null ? null : value.setScale(2, java.math.RoundingMode.UNNECESSARY).toPlainString();
    }

    private <T> T inTransaction(TxWork<T> work) {
        try (Connection conn = connections.open()) {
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
                    // 回滚失败没有更好的补救手段，原始异常更重要，直接往上抛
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
            throw new IllegalStateException("成绩单保存失败", e);
        }
    }

    private interface TxWork<T> {
        T run(Connection conn);
    }
}
