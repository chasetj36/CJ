package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.GradeSheetDao;
import com.chasetj36.gradekeeper.dao.GradeCorrectionDao;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.ChangeEntry;
import com.chasetj36.gradekeeper.model.GradeSubmit;
import com.chasetj36.gradekeeper.model.GradeComponents;
import com.chasetj36.gradekeeper.model.SheetPublications;
import com.chasetj36.gradekeeper.model.ScoreError;
import com.chasetj36.gradekeeper.model.SheetState;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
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

    private static final int LEGACY_HISTORY_LIMIT = 200;
    private static final int MAX_HISTORY_PAGE_SIZE = 100;

    public record HistoryPage(List<ChangeEntry> items, String nextBefore) {}

    private final GradeSheetDao dao;
    private final GradeCorrectionDao corrections = new GradeCorrectionDao();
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
            ensureNoPendingCorrection(conn, h);

            Map<Long, GradeSheetDao.Member> members = dao.members(conn, h.getCourseId(), h.getClassId());
            Map<Long, BigDecimal> saved = dao.scores(conn, sheetId);

            Accepted accepted = validateRows(body, members, h, saved);

            if (dao.touchVersion(conn, sheetId, h.getVersion()) == 0) {
                throw ApiException.conflict("VERSION_CONFLICT",
                        "本成绩单已被其他窗口更新，本次暂存被拒绝，没有保存任何内容");
            }

            String batchId = UUID.randomUUID().toString();
            writeChanges(conn, teacherId, sheetId, h, saved, accepted, body.getUsualWeight(), batchId);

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
        requireVersion(body);
        return inTransaction(conn -> {
            GradeSheetDao.Header h = requireEditable(conn, teacherId, sheetId, body.getVersion());
            if (h.hasPublication() && h.getRegistrarId() != null) {
                throw ApiException.conflict("CORRECTION_REVIEW_REQUIRED", "更正已公布成绩须提交教务审批");
            }
            SheetState state = publish(conn, h, teacherId, body, preparePublication(conn, h, body));
            dao.notifyPublication(conn, sheetId);
            return state;
        });
    }

    private void requireVersion(GradeSubmit body) {
        if (body == null || body.getVersion() == null) {
            throw ApiException.badRequest("缺少成绩单版本号，请刷新页面重试");
        }
    }

    private record PreparedPublication(Map<Long, GradeSheetDao.Member> members, Map<Long, BigDecimal> saved,
            Accepted accepted, Map<Long, BigDecimal> finalScores) {}

    private PreparedPublication preparePublication(Connection conn, GradeSheetDao.Header h, GradeSubmit body) {
        long sheetId = h.getSheetId();
        Map<Long, GradeSheetDao.Member> members = dao.members(conn, h.getCourseId(), h.getClassId());
        if (members.isEmpty()) {
            throw ApiException.badRequest("这个分组还没有成员，没有可确认的成绩单");
        }

        Map<Long, BigDecimal> saved = dao.scores(conn, sheetId);
        Accepted accepted = validateRows(body, members, h, saved);
        Map<Long, BigDecimal> finalScores = new LinkedHashMap<>(saved);
        finalScores.putAll(accepted.scores());
        List<String> missing = new ArrayList<>();
        var examPublished = h.getRegistrarId() == null ? java.util.Set.<Long>of() : dao.examPublishedStudents(conn, sheetId);
        for (GradeSheetDao.Member m : members.values()) {
            if (finalScores.get(m.getStudentId()) == null && !examPublished.contains(m.getStudentId())) {
                missing.add(m.getDisplayName());
            }
        }
        if (!missing.isEmpty()) {
            throw ApiException.badRequest("INCOMPLETE_SHEET",
                    "还有 " + missing.size() + " 人没有录入成绩，不能最终确认（0 分算已录入）",
                    Map.of("missing", missing, "count", missing.size()));
        }

        // 旧成绩保留录入时的精度，只有实际改动的分数按当前精度校验。
        List<ScoreError> finalErrors = new ArrayList<>();
        for (GradeSheetDao.Member m : members.values()) {
            BigDecimal score = finalScores.get(m.getStudentId());
            if (score == null) continue;
            String problem = checkScore(score, h, sameScore(saved.get(m.getStudentId()), score));
            if (problem != null) {
                finalErrors.add(new ScoreError(m.getStudentId(), m.getStudentNo(),
                        m.getDisplayName(), plain(finalScores.get(m.getStudentId())), problem));
            }
        }
        if (!finalErrors.isEmpty()) {
            throw ApiException.badRequest("INVALID_SCORES", "成绩未通过当前录分规则，未公布任何修改",
                    Map.of("errors", finalErrors));
        }
        return new PreparedPublication(members, saved, accepted, finalScores);
    }

    private SheetState publish(Connection conn, GradeSheetDao.Header h, long actor, GradeSubmit body, PreparedPublication prepared) {
        if (dao.confirm(conn, h.getSheetId(), h.getVersion(), actor) == 0) {
            throw ApiException.conflict("VERSION_CONFLICT",
                    "本成绩单已被其他窗口更新，本次确认被拒绝，没有做任何修改");
        }

        String batchId = UUID.randomUUID().toString();
        writeChanges(conn, actor, h.getSheetId(), h, prepared.saved(), prepared.accepted(), body.getUsualWeight(), batchId);

        // 确认即公布：把当前分数冻结进 published_score，学生端只读这一列。
        // 与改状态同事务，要么两件事都成，要么都不成——
        // 若漏了这一步，学生会看到"已公布但没有分数"，比不公布更难解释。
        dao.recordPublication(conn, h.getSheetId(), body.getPublicationNote());
        dao.publishScores(conn, h.getSheetId());

        dao.log(conn, h.getCourseId(), h.getClassId(), h.getSheetId(), batchId,
                actor, "confirm", null, "draft", "confirmed", null);

        dao.refreshSummary(conn, h.getSheetId());
        return dao.loadState(conn, h.getSheetId());
    }

    public List<GradeCorrectionDao.Change> correctionPreview(long teacherId, long sheetId, GradeSubmit body) {
        requireVersion(body);
        return inTransaction(conn -> {
            var h = requireEditable(conn, teacherId, sheetId, body.getVersion());
            requireManagedPublication(h);
            return correctionChanges(conn, h, preparePublication(conn, h, body));
        });
    }

    public long requestCorrection(long teacherId, long sheetId, GradeSubmit body) {
        requireVersion(body);
        String reason = body.getPublicationNote() == null ? "" : body.getPublicationNote().strip();
        if (reason.isEmpty() || reason.length() > 500) throw ApiException.badRequest("请填写 500 字以内的更正说明");
        body.setPublicationNote(reason);
        return inTransaction(conn -> {
            var h = requireEditable(conn, teacherId, sheetId, body.getVersion());
            requireManagedPublication(h);
            ensureNoPendingCorrection(conn, h);
            var changes = correctionChanges(conn, h, preparePublication(conn, h, body));
            if (changes.isEmpty()) throw ApiException.badRequest("本次成绩及分项与上次公布一致");
            return corrections.insert(conn, h, teacherId, body, changes);
        });
    }

    public List<GradeCorrectionDao.Review> teacherCorrections(long teacherId, long sheetId) {
        return inTransaction(conn -> {
            requireReadOwner(conn, teacherId, sheetId);
            return corrections.bySheet(conn, sheetId);
        });
    }

    public List<GradeCorrectionDao.Review> pendingCorrections(long registrar, boolean history) {
        return inTransaction(conn -> corrections.byRegistrar(conn, registrar, history));
    }

    public void resolveCorrection(long registrar, long id, GradeCorrectionDao.Decision decision) {
        if (decision == null || decision.approve() == null) throw ApiException.badRequest("请选择审批结果");
        String note = approvalText(decision.note());
        String studentNote = approvalText(decision.studentNote());
        if (studentNote.length() > 500 || (!decision.approve() && studentNote.isEmpty())) {
            throw ApiException.badRequest("驳回须填写学生可见说明，最多 500 字");
        }
        if (note.length() > 500 || (!decision.approve() && note.isEmpty())) {
            throw ApiException.badRequest("驳回须说明原因，审批意见最多 500 字");
        }
        inTransaction(conn -> {
            var request = corrections.forReviewer(conn, registrar, id);
            var h = requireOwned(conn, request.teacherId(), request.sheetId());
            if (!Long.valueOf(registrar).equals(h.getRegistrarId())) throw ApiException.forbidden("该申请不在您的教务管理范围内");
            // 先以条件更新争取唯一处理权。后续公布或通知失败时同事务回滚。
            corrections.resolve(conn, id, registrar, decision.approve(), note, studentNote.isEmpty() ? null : studentNote);
            if (decision.approve()) {
                GradeSubmit body = request.body();
                requireEditable(conn, request.teacherId(), h.getSheetId(), body.getVersion());
                var prepared = preparePublication(conn, h, body);
                var changes = correctionChanges(conn, h, prepared);
                if (!changes.equals(request.changes())) {
                    throw ApiException.conflict("CORRECTION_CHANGED", "实际差异已变化，请退回教师重新提交");
                }
                // 整班版本共用公布说明，个人处理说明只在本人进度接口中提供。
                body.setPublicationNote("本次正式成绩已由教务核准，个人变更请查看成绩处理进度。");
                publish(conn, h, registrar, body, prepared);
                dao.notifyApprovedCorrection(conn, h.getSheetId(), changes);
            } else {
                try {
                    CommunicationService.notifyRejectedCorrection(conn, h.getCourseId(), request.changes());
                } catch (java.sql.SQLException e) {
                    throw new IllegalStateException("写入更正驳回通知失败", e);
                }
            }
            return null;
        });
    }

    private static String approvalText(String text) {
        return text == null ? "" : text.replace('\u00a0', ' ').replace('\u202f', ' ').strip();
    }

    private void requireManagedPublication(GradeSheetDao.Header h) {
        if (!h.hasPublication() || h.getRegistrarId() == null) {
            throw ApiException.badRequest("本成绩单无需走更正审批");
        }
    }

    private void ensureNoPendingCorrection(Connection conn, GradeSheetDao.Header h) {
        if (h.getRegistrarId() != null && corrections.hasPending(conn, h.getSheetId())) {
            throw ApiException.conflict("CORRECTION_PENDING", "此成绩单已有待审批的更正申请，请等待教务处理");
        }
    }

    private List<GradeCorrectionDao.Change> correctionChanges(Connection conn, GradeSheetDao.Header h, PreparedPublication prepared) {
        Map<Long, GradeComponents> savedParts = dao.components(conn, h.getSheetId());
        Map<Long, SheetPublications.Row> previous = new LinkedHashMap<>();
        try {
            var versions = dao.publicationVersions(conn, h.getSheetId(), null, 1);
            if (!versions.isEmpty()) {
                dao.publication(conn, h.getSheetId(), versions.get(0).version()).rows()
                        .forEach(row -> previous.put(row.studentId(), row));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("读取更正前的公布记录失败", e);
        }
        Map<Long, BigDecimal> originalTotals = dao.publishedScores(conn, h.getSheetId());
        List<GradeCorrectionDao.Change> result = new ArrayList<>();
        for (var member : prepared.members().values()) {
            long id = member.getStudentId();
            BigDecimal oldTotal = originalTotals.get(id);
            BigDecimal newTotal = prepared.finalScores().get(id);
            var old = previous.remove(id);
            var oldParts = old == null ? null : old.components();
            var newParts = prepared.accepted().components().get(id);
            if (newParts == null && sameScore(prepared.saved().get(id), newTotal)) newParts = savedParts.get(id);
            if (!sameScore(oldTotal, newTotal) || !java.util.Objects.equals(oldParts, newParts)) {
                result.add(new GradeCorrectionDao.Change(id, member.getStudentNo(), member.getDisplayName(),
                        plain(oldTotal), plain(newTotal), describe(oldParts), describe(newParts)));
            }
        }
        for (var old : previous.values()) {
            result.add(new GradeCorrectionDao.Change(old.studentId(), old.studentNo(), old.name(),
                    old.score(), null, describe(old.components()), null));
        }
        return result;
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
            if (h.getArchivedAt() != null) throw ApiException.conflict("COURSE_ARCHIVED", "课程已归档，请联系教务");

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
        return readHistory(teacherId, sheetId, null, LEGACY_HISTORY_LIMIT);
    }

    public HistoryPage historyPage(long teacherId, long sheetId, Long beforeId, int limit) {
        if (limit < 1 || limit > MAX_HISTORY_PAGE_SIZE) {
            throw ApiException.badRequest("每页条数必须在 1 到 100 之间");
        }
        List<ChangeEntry> entries = readHistory(teacherId, sheetId, beforeId, limit + 1);
        if (entries.size() <= limit) {
            return new HistoryPage(entries, null);
        }
        return new HistoryPage(List.copyOf(entries.subList(0, limit)),
                Long.toString(entries.get(limit - 1).getId()));
    }

    private static final int PUBLICATION_PAGE_SIZE = 20;

    public SheetPublications.Page publications(long teacherId, long sheetId, Long before, Long version) {
        if ((before != null && (before < 1 || version != null)) || (version != null && version < 0)) {
            throw ApiException.badRequest("公布记录查询参数不合法");
        }
        try (Connection conn = connections.open()) {
            requireReadOwner(conn, teacherId, sheetId);
            if (version != null) {
                var snapshot = dao.publication(conn, sheetId, version);
                if (snapshot == null) throw ApiException.notFound("该成绩单没有这个公布版本");
                return new SheetPublications.Page(List.of(), null, snapshot);
            }

            var found = dao.publicationVersions(conn, sheetId, before, PUBLICATION_PAGE_SIZE + 1);
            boolean more = found.size() > PUBLICATION_PAGE_SIZE;
            var versions = more ? List.copyOf(found.subList(0, PUBLICATION_PAGE_SIZE)) : found;
            Long nextBefore = more ? versions.get(versions.size() - 1).version() : null;
            var latest = versions.isEmpty() ? null : dao.publication(conn, sheetId, versions.get(0).version());
            return new SheetPublications.Page(versions, nextBefore, latest);
        } catch (SQLException e) {
            throw new IllegalStateException("读取成绩公布记录失败", e);
        }
    }

    public record LeaderboardSetting(Boolean visible) {}

    /** Applies to the assigned class only and never changes the publication or draft. */
    public LeaderboardSetting setLeaderboardVisibility(long teacherId, long sheetId, LeaderboardSetting setting) {
        if (setting == null || setting.visible() == null) {
            throw ApiException.badRequest("请指定是否开放班级成绩榜");
        }
        return inTransaction(conn -> {
            GradeSheetDao.Header header = requireOwned(conn, teacherId, sheetId);
            if (setting.visible() && !header.hasPublication()) {
                throw ApiException.conflict("LEADERBOARD_UNPUBLISHED", "成绩首次公布后才能开放班级成绩榜");
            }
            dao.setLeaderboardVisibility(conn, sheetId, setting.visible());
            return setting;
        });
    }

    private List<ChangeEntry> readHistory(long teacherId, long sheetId, Long beforeId, int limit) {
        try (Connection conn = connections.open()) {
            GradeSheetDao.Header header = requireReadOwner(conn, teacherId, sheetId);
            LocalDateTime beforeTime = null;
            if (beforeId != null) {
                beforeTime = dao.historyCursorTime(conn, header, beforeId);
                if (beforeTime == null) {
                    throw ApiException.badRequest("历史分页位置已失效，请从第一页重新查看");
                }
            }
            return dao.history(conn, header, beforeTime, beforeId, limit);
        } catch (SQLException e) {
            throw new IllegalStateException("读取变更历史失败", e);
        }
    }

    private GradeSheetDao.Header requireReadOwner(Connection conn, long teacherId, long sheetId) {
        GradeSheetDao.Header header = dao.header(conn, sheetId);
        if (header == null) throw ApiException.notFound("成绩单不存在：" + sheetId);
        if (header.getTeacherId() != teacherId) throw ApiException.forbidden("无权查看该成绩单的历史记录");
        return header;
    }

    /** 暂存与确认共用逐行校验，任何一行不合法都拒绝整笔请求。 */
    private record Accepted(Map<Long, BigDecimal> scores, Map<Long, GradeComponents> components) {}

    private Accepted validateRows(GradeSubmit body,
            Map<Long, GradeSheetDao.Member> members, GradeSheetDao.Header h, Map<Long, BigDecimal> saved) {
        List<ScoreError> errors = new ArrayList<>();
        Map<Long, BigDecimal> accepted = new LinkedHashMap<>();

        Map<Long, GradeComponents> components = new LinkedHashMap<>();
        Integer defaultWeight = body.getUsualWeight();
        if (defaultWeight != null && !validWeight(defaultWeight)) {
            throw ApiException.badRequest("课程默认权重须为 0 到 100 的整数");
        }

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
            if (row.getComponents() != null) {
                try {
                    GradeComponents value = normalizeComponents(row.getComponents(), h);
                    BigDecimal total = calculateTotal(value, h);
                    if (!raw.isEmpty() && !sameScore(total, new BigDecimal(raw))) {
                        throw new IllegalArgumentException("总评与分项计算结果不一致，请重新带入");
                    }
                    accepted.put(row.getStudentId(), total);
                    components.put(row.getStudentId(), value);
                } catch (NumberFormatException error) {
                    errors.add(new ScoreError(row.getStudentId(), member.getStudentNo(), member.getDisplayName(), raw, "总评不是有效数字"));
                } catch (IllegalArgumentException error) {
                    errors.add(new ScoreError(row.getStudentId(), member.getStudentNo(), member.getDisplayName(), raw, error.getMessage()));
                }
                continue;
            }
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

            String problem = checkScore(value, h, sameScore(saved.get(row.getStudentId()), value));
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

        if (defaultWeight != null && components.values().stream().noneMatch(value -> defaultWeight.equals(value.usualWeight()))) {
            throw ApiException.badRequest("保存课程权重时至少需带入一项采用该权重的分项成绩");
        }
        return new Accepted(accepted, components);
    }

    private static boolean validWeight(Integer weight) {
        return weight != null && weight >= 0 && weight <= 100;
    }

    private static GradeComponents normalizeComponents(GradeComponents value, GradeSheetDao.Header header) {
        var scheme = header.getComponentScheme();
        if (value.parts() != null) {
            if (scheme == null || value.parts().stream().anyMatch(java.util.Objects::isNull)
                    || !scheme.equals(value.parts().stream().map(GradeComponents.Part::definition).toList())) {
                throw new IllegalArgumentException("分项方案已更新，请刷新后按当前方案重新录入");
            }
            List<GradeComponents.Part> parts = new ArrayList<>();
            for (GradeComponents.Part part : value.parts()) {
                parts.add(new GradeComponents.Part(part.name(), part.weight(),
                        component(part.score(), part.weight() > 0, header.getMaxScore(), part.name())));
            }
            return new GradeComponents(null, null, null, List.copyOf(parts));
        }
        if (scheme != null) throw new IllegalArgumentException("请按当前课程的分项方案录入");
        Integer weight = value.usualWeight();
        if (!validWeight(weight)) throw new IllegalArgumentException("平时权重须为 0 到 100 的整数");
        return new GradeComponents(
                component(value.usualScore(), weight > 0, header.getMaxScore(), "平时成绩"),
                component(value.examScore(), weight < 100, header.getMaxScore(), "期末成绩"), weight);
    }

    private static BigDecimal component(BigDecimal value, boolean required, BigDecimal maximum, String label) {
        if (value == null && !required) return null;
        if (value == null || value.signum() < 0 || value.compareTo(maximum) > 0
                || value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(label + "须填写 0 到 " + maximum.stripTrailingZeros().toPlainString() + " 之间的分数，最多两位小数");
        }
        return value.setScale(2);
    }

    private static BigDecimal calculateTotal(GradeComponents value, GradeSheetDao.Header header) {
        BigDecimal numerator;
        if (value.parts() == null) {
            int weight = value.usualWeight();
            numerator = weightedPart(value.usualScore(), weight).add(weightedPart(value.examScore(), 100 - weight));
        } else {
            numerator = value.parts().stream().map(part -> weightedPart(part.score(), part.weight()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        int scale = header.getDecimalPlaces();
        BigDecimal total = numerator.movePointLeft(2).setScale(scale, java.math.RoundingMode.HALF_UP);
        return total.min(header.getMaxScore().setScale(scale, java.math.RoundingMode.DOWN));
    }

    private static BigDecimal weightedPart(BigDecimal score, int weight) {
        return score == null ? BigDecimal.ZERO : score.multiply(BigDecimal.valueOf(weight));
    }

    private void writeChanges(Connection conn, long teacherId, long sheetId, GradeSheetDao.Header h,
            Map<Long, BigDecimal> saved, Accepted accepted, Integer defaultWeight, String batchId) {
        Map<Long, GradeComponents> original = accepted.scores().isEmpty() ? Map.of() : dao.components(conn, sheetId);
        for (Map.Entry<Long, BigDecimal> entry : accepted.scores().entrySet()) {
            long studentId = entry.getKey();
            BigDecimal before = saved.get(studentId);
            BigDecimal after = entry.getValue();
            GradeComponents previous = original.get(studentId);
            GradeComponents next = accepted.components().get(studentId);
            if (sameScore(before, after) && (next == null || next.equals(previous))) continue;

            dao.upsertGrade(conn, sheetId, studentId, after, teacherId);
            if (previous != null || next != null) dao.writeComponents(conn, sheetId, studentId, next);

            String action = before == null ? "stage" : (after == null ? "clear" : "update");
            String reason = previous == null && next == null ? null : describe(previous) + " → " + describe(next);
            if (reason != null && reason.length() > 200) reason = reason.substring(0, 199) + "…";
            dao.log(conn, h.getCourseId(), h.getClassId(), sheetId, batchId, teacherId,
                    action, studentId, plain(before), plain(after), reason);
        }
        if (defaultWeight != null && defaultWeight != h.getUsualWeight()) {
            dao.updateUsualWeight(conn, h.getCourseId(), defaultWeight);
            dao.log(conn, h.getCourseId(), h.getClassId(), sheetId, batchId, teacherId,
                    "setting", null, "平时权重 " + h.getUsualWeight() + "%", "平时权重 " + defaultWeight + "%", "修改课程默认权重");
        }
    }

    private String describe(GradeComponents value) {
        if (value == null) return "直接登记总评";
        if (value.parts() != null) return value.parts().stream()
                .map(part -> part.name() + " " + (part.score() == null ? "—" : plain(part.score())) + "（" + part.weight() + "%）")
                .collect(java.util.stream.Collectors.joining("，"));
        return "平时 " + (value.usualScore() == null ? "—" : plain(value.usualScore()))
                + "（" + value.usualWeight() + "%），期末 "
                + (value.examScore() == null ? "—" : plain(value.examScore())) + "（" + (100 - value.usualWeight()) + "%）";
    }

    /**
     * 分数的口径校验，返回 null 表示合法。
     *
     * <p>小数位比较用去掉末尾零之后的有效位数：库里存的是 DECIMAL(6,2)，
     * 59.9 读出来是 59.90，如果直接按 scale 比，教师什么都没改也会被判成"两位小数"。
     */
    private String checkScore(BigDecimal value, GradeSheetDao.Header h, boolean unchanged) {
        if (value.signum() < 0) {
            return "分数不能为负数";
        }
        if (value.compareTo(h.getMaxScore()) > 0) {
            return "超过 " + h.getMaxScore().stripTrailingZeros().toPlainString() + " 分上限";
        }
        int scale = Math.max(0, value.stripTrailingZeros().scale());
        if (!unchanged && scale > h.getDecimalPlaces()) {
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
        if (h.getArchivedAt() != null) throw ApiException.conflict("COURSE_ARCHIVED", "课程已归档，请联系教务");
        if (!h.hasPublication() && h.getEntryDeadline() != null
                && !java.time.LocalDateTime.now(RegistrarService.CAMPUS_ZONE).isBefore(h.getEntryDeadline())) {
            throw ApiException.conflict("ENTRY_DEADLINE_PASSED", "已超过本课程录分截止时间，请联系教务");
        }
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
