package com.chasetj36.gradekeeper.service;

import com.chasetj36.gradekeeper.common.ApiException;
import com.chasetj36.gradekeeper.dao.ClassDao;
import com.chasetj36.gradekeeper.dao.CourseDao;
import com.chasetj36.gradekeeper.dao.StudentDao;
import com.chasetj36.gradekeeper.db.DBUtil;
import com.chasetj36.gradekeeper.model.Clazz;
import com.chasetj36.gradekeeper.model.Course;
import com.chasetj36.gradekeeper.model.CourseCreate;
import com.chasetj36.gradekeeper.model.CourseMembersForm;
import com.chasetj36.gradekeeper.model.CourseSettings;
import com.chasetj36.gradekeeper.model.DashboardRow;
import com.chasetj36.gradekeeper.model.GradeComponents;
import com.chasetj36.gradekeeper.model.MemberJoinResult;
import com.chasetj36.gradekeeper.model.StudentBrief;
import com.chasetj36.gradekeeper.model.StudentSearchHit;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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

    private final CourseDao dao;
    private final ConnectionProvider connections;

    public CourseService() { this(new CourseDao(), DBUtil::getConnection); }

    CourseService(CourseDao dao, ConnectionProvider connections) {
        this.dao = dao;
        this.connections = connections;
    }

    interface ConnectionProvider {
        Connection open() throws SQLException;
    }
    private final ClassDao classDao = new ClassDao();
    private final StudentDao studentDao = new StudentDao();

    /** 课程代码规则：2-20 位大写字母、数字或连字符（BR03） */
    private static final Pattern TERM_PATTERN = Pattern.compile("([1-9][0-9]{3})-([1-9][0-9]{3})-[12]");
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9-]{2,20}$");

    /** 表里 name 是 VARCHAR(100)，超长会被 MySQL 拒掉并抛一个看不懂的异常 */
    private static final int NAME_MAX = 100;

    /**
     * 搜索结果最多 20 条。
     *
     * <p>弹窗里是给教师挑人用的列表，不是花名册：搜"软工"把两百人全倒出来，
     * 反而要滚半天才找得到。真找不到时提示一下"输入更完整的学号或姓名"更省事。
     */
    private static final int SEARCH_LIMIT = 20;

    /**
     * 新建课程（原型 S12）。
     *
     * <p>课程代码在同一学期内唯一；归属教师取自登录态，录分口径使用全局默认值。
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
        String termCode = form.getTermCode() == null ? "" : checkTermCode(form.getTermCode());

        try (Connection conn = connections.open()) {
            long id = dao.insertCourse(conn, code, name, termCode, teacherId);
            return dao.findById(conn, id);
        } catch (IllegalStateException e) {
            throw courseWriteError(e);
        } catch (SQLException e) {
            throw new IllegalStateException("新建课程失败：" + code, e);
        }
    }

    /**
     * 修正课程代码、名称或学期（S14）。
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
        String termCode = form.getTermCode() == null ? null : checkTermCode(form.getTermCode());

        try (Connection conn = connections.open()) {
            Course existing = dao.findById(conn, courseId);
            if (existing == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (existing.getTeacherId() != teacherId) {
                throw ApiException.forbidden("无权修改该课程");
            }
            requireCourseOpen(existing);

            dao.updateCourse(conn, courseId, teacherId, code, name, termCode);
            return dao.findById(conn, courseId);
        } catch (IllegalStateException e) {
            throw courseWriteError(e);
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
        try (Connection conn = connections.open()) {
            Course existing = dao.findById(conn, courseId);
            if (existing == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (existing.getTeacherId() != teacherId) {
                throw ApiException.forbidden("无权删除该课程");
            }
            requireCourseOpen(existing);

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

    /**
     * 按班批量加入课程成员（S15）。
     *
     * <p>口径按验收原文：{@code skipped} 是"这个班当前学生中本次没有新增的人数"，
     * 含本已在课程中的。于是 3 人班里有 1 人已在课中 → 新增 2、跳过 1；
     * 全班都在 → 新增 0、跳过 3；已确认的班 → 新增 0、跳过全班。
     *
     * <p>已确认的分组不报错、只跳过并说明原因：验收要求"该班跳过、其他班照常加入，
     * 最后分别给出各班计数"。若整笔请求返回 409，教师就得先取消勾选再提交一次，
     * 其余能加的班也跟着白跑一趟。
     *
     * <p>快照记的是 {@code student.class_id} 此刻的值（BR05）。名单在事务内现取，
     * 不用前端传上来的学生 id——前端那份名单可能是几分钟前的，中途转班的人会被记错组。
     */
    /**
     * 往课程里加入成员：按班批量（S15）与单独加入（S16）共用一个入口。
     *
     * <p>两者提交的其实是同一件事——"往这门课的名单里添人"，差别只在名单从哪来：
     * 批量的名单由服务端按班现取，单加的名单就是请求里那一个学生 id。
     * 分成两个路径写，归属校验、重复判定、锁定判定这三段就要各写一遍，
     * 而它们恰恰是最容易改了一处忘了另一处的地方。
     *
     * <p>两种请求体互斥，同时带上直接拒绝：否则"加了 3 个人还是 4 个人"
     * 取决于实现里先读哪个字段，这种不确定没人能解释清楚。
     */
    public Map<String, Object> joinMembers(long teacherId, long courseId, CourseMembersForm form) {
        if (form == null) {
            throw ApiException.badRequest("请选择要加入的班级或学生");
        }

        boolean joinOne = form.getStudentId() != null;
        boolean joinBatch = form.getClassIds() != null && !form.getClassIds().isEmpty();

        if (joinOne && joinBatch) {
            throw ApiException.badRequest("一次只能按班加入，或加入一名学生");
        }
        if (joinOne) {
            return joinOneMember(teacherId, courseId, form.getStudentId());
        }
        if (!joinBatch) {
            throw ApiException.badRequest("请选择要加入的班级");
        }

        // 去重但保序：同一个班勾两次不该加两遍，也不该让结果里出现两行一样的班
        LinkedHashSet<Long> classIds = new LinkedHashSet<>();
        for (Long id : form.getClassIds()) {
            if (id == null || id <= 0) {
                throw ApiException.badRequest("班级 id 不合法：" + id);
            }
            classIds.add(id);
        }

        return inTransaction(conn -> {
            Course course = dao.findById(conn, courseId);
            if (course == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (course.getTeacherId() != teacherId) {
                throw ApiException.forbidden("无权修改该课程");
            }
            requireCourseOpen(course);

            Set<Long> existing = dao.memberStudentIds(conn, courseId);
            List<MemberJoinResult> results = new ArrayList<>();
            int totalAdded = 0;
            int totalSkipped = 0;

            for (Long classId : classIds) {
                Clazz clazz = classDao.findById(conn, classId);
                if (clazz == null) {
                    throw ApiException.notFound("班级不存在：" + classId);
                }

                MemberJoinResult result = new MemberJoinResult();
                result.setClassId(classId);
                result.setClassName(clazz.getName());
                result.setReason("");

                List<StudentBrief> students = studentDao.listByClass(conn, classId);
                String status = dao.groupSheetStatus(conn, courseId, classId);

                if ("confirmed".equals(status)) {
                    result.setLocked(true);
                    result.setReason("该班成绩单已最终确认，成员不能再变动");
                } else if (students.isEmpty()) {
                    result.setReason("该班还没有学生");
                } else {
                    int added = 0;
                    for (StudentBrief student : students) {
                        long studentId = student.getAccountId();
                        if (existing.contains(studentId)) {
                            continue;
                        }
                        try {
                            dao.insertMember(conn, courseId, studentId, classId);
                            existing.add(studentId);
                            added++;
                        } catch (IllegalStateException e) {
                            // 上面的名单与这里的写入之间有人抢先加过：唯一键拦下来，
                            // 按"跳过"处理即可，不该让整批回滚
                            if (!(e.getCause() instanceof SQLIntegrityConstraintViolationException)) {
                                throw e;
                            }
                            existing.add(studentId);
                        }
                    }
                    if (added > 0) dao.syncDraftGradeRows(conn, courseId, classId);
                    result.setAdded(added);
                }

                // 跳过数 = 该班当前学生数 − 本次新增数：本已在课中的人与已确认班的学生
                // 都落在这一项里，三种验收情形用的是同一句算式
                result.setSkipped(Math.max(0, students.size() - result.getAdded()));

                totalAdded += result.getAdded();
                totalSkipped += result.getSkipped();
                results.add(result);
            }

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("courseId", courseId);
            out.put("added", totalAdded);
            out.put("skipped", totalSkipped);
            out.put("memberCount", dao.countMembers(conn, courseId));
            out.put("results", results);
            return out;
        });
    }

    /**
     * 单独加入一名学生（S16）。
     *
     * <p>三条验收的判定顺序是有讲究的，不能随意调换：
     * <ol>
     *   <li>学生不存在 → 404。先查这一条，是因为后面的"是否已在本课"要拿学生档案做前提，
     *       人都不在了，谈不上重复；</li>
     *   <li>已在本课程 → 409 重复。放在锁定之前判：一个已确认的班里，
     *       本就在名单上的人被报"该班已确认"是错的——他并没有被拦住，
     *       他早就在里面了，教师需要知道的是"不用再加"；</li>
     *   <li>该班成绩已确认 → 409 拒绝并说明，这才是"加不进去"。</li>
     * </ol>
     *
     * <p>快照取学生此刻的 class_id：S16 的原型文案是"加入后按加入时的班级进入对应分组"，
     * 与 S15 一致，都不随学生日后转班而移动。
     */
    private Map<String, Object> joinOneMember(long teacherId, long courseId, long studentId) {
        if (studentId <= 0) {
            throw ApiException.badRequest("学生 id 不合法：" + studentId);
        }

        return inTransaction(conn -> {
            Course course = dao.findById(conn, courseId);
            if (course == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (course.getTeacherId() != teacherId) {
                throw ApiException.forbidden("无权修改该课程");
            }
            requireCourseOpen(course);

            StudentBrief student = studentDao.findBriefById(conn, studentId);
            if (student == null) {
                throw ApiException.notFound("该学生不存在");
            }

            if (dao.memberStudentIds(conn, courseId).contains(studentId)) {
                throw ApiException.conflict("DUPLICATE_MEMBER", "该学生已在本课程中，不重复加入");
            }

            String status = dao.groupSheetStatus(conn, courseId, student.getClassId());
            if ("confirmed".equals(status)) {
                throw ApiException.conflict("GROUP_CONFIRMED",
                        student.getClassName() + "的成绩单已最终确认，不能再加入成员");
            }

            try {
                dao.insertMember(conn, courseId, studentId, student.getClassId());
            } catch (IllegalStateException e) {
                // 预检与写入之间被人抢先加过：uk_member 拦下来，对教师而言仍是"重复"
                if (e.getCause() instanceof SQLIntegrityConstraintViolationException) {
                    throw ApiException.conflict("DUPLICATE_MEMBER", "该学生已在本课程中，不重复加入");
                }
                throw e;
            }

            dao.syncDraftGradeRows(conn, courseId, student.getClassId());
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("courseId", courseId);
            out.put("added", 1);
            out.put("skipped", 0);
            out.put("memberCount", dao.countMembers(conn, courseId));
            out.put("studentId", studentId);
            out.put("studentNo", student.getStudentNo());
            out.put("displayName", student.getDisplayName());
            out.put("classId", student.getClassId());
            out.put("className", student.getClassName());
            return out;
        });
    }

    /**
     * 把误加入的学生移出课程（S17）。
     *
     * <p>四条验收的判定顺序：
     * <ol>
     *   <li>学生不在本课程 → 404。移除一个本来就不在名单上的人，"成功"是假象；</li>
     *   <li>该班成绩单已最终确认 → 409 拒绝。放在"已有成绩"之前：确认后分数是冻结的，
     *       若先报"请先清空并暂存"，等于让教师去清一个清不动的分数，
     *       照着提示做也解不开，提示本身就是错的；</li>
     *   <li>该生已有成绩 → 409，提示先清空并暂存（原文的异常验收）；</li>
     *   <li>删除后该分组没人了 → 连同那张空成绩单一起清掉，不留下没有成员的空分组。</li>
     * </ol>
     *
     * <p>只删 course_member：学生账号与当前班级保留（原文正常验收），
     * 他不在这一门课里，与他是不是这个班的学生无关。
     */
    public Map<String, Object> leaveMember(long teacherId, long courseId, long studentId) {
        if (studentId <= 0) {
            throw ApiException.badRequest("学生 id 不合法：" + studentId);
        }

        return inTransaction(conn -> {
            Course course = dao.findById(conn, courseId);
            if (course == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (course.getTeacherId() != teacherId) {
                throw ApiException.forbidden("无权修改该课程");
            }
            requireCourseOpen(course);

            Long snapshot = dao.memberSnapshot(conn, courseId, studentId);
            if (snapshot == null) {
                throw ApiException.notFound("该学生不在本课程中");
            }

            StudentBrief student = studentDao.findBriefById(conn, studentId);
            String who = student == null ? "该学生" : student.getDisplayName();

            Clazz group = classDao.findById(conn, snapshot);
            String groupName = group == null ? "该班" : group.getName();

            if ("confirmed".equals(dao.groupSheetStatus(conn, courseId, snapshot))) {
                throw ApiException.conflict("GROUP_CONFIRMED",
                        groupName + "的成绩单已最终确认，不能移出成员");
            }

            if (dao.memberScoreCount(conn, courseId, snapshot, studentId) > 0) {
                throw ApiException.conflict("HAS_SCORE",
                        who + "已有成绩，请先在成绩单中清空并暂存，再移出课程");
            }

            if (dao.deleteMember(conn, courseId, studentId) == 0) {
                // 预检之后被人同时移出：对教师而言结果一样，不必报错
                throw ApiException.notFound("该学生不在本课程中");
            }

            int groupLeft = dao.countGroupMembers(conn, courseId, snapshot);
            boolean sheetGone = false;
            if (groupLeft == 0) {
                sheetGone = dao.deleteEmptySheet(conn, courseId, snapshot) > 0;
            } else {
                dao.syncDraftGradeRows(conn, courseId, snapshot);
            }

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("courseId", courseId);
            out.put("studentId", studentId);
            out.put("displayName", student == null ? null : student.getDisplayName());
            out.put("classId", snapshot);
            out.put("className", groupName);
            out.put("memberCount", dao.countMembers(conn, courseId));
            out.put("groupMemberCount", groupLeft);
            out.put("sheetRemoved", sheetGone);
            return out;
        });
    }

    /**
     * 单独加入弹窗的搜索（S16）。
     *
     * <p>先校验课程归属再搜：这个接口会返回学生的学号、姓名与所在班级，
     * 若只凭 courseId 就查，任何一个教师编个课程 id 就能把别门课的学生名单翻出来。
     *
     * <p>关键词为空时直接返回空列表，不发 SQL：刚打开弹窗还没输入时，
     * 把全校学生一次列出来既不是原型的样子，也不是教师此时想要的东西。
     */
    public List<StudentSearchHit> searchStudents(long teacherId, long courseId, String keyword) {
        String word = keyword == null ? "" : keyword.trim();
        if (word.isEmpty()) {
            return new ArrayList<>();
        }

        Course course = dao.findById(courseId);
        if (course == null) {
            throw ApiException.notFound("课程不存在：" + courseId);
        }
        if (course.getTeacherId() != teacherId) {
            throw ApiException.forbidden("无权查看该课程");
        }

        try (Connection conn = connections.open()) {
            return studentDao.search(conn, courseId, word, SEARCH_LIMIT);
        } catch (SQLException e) {
            throw new IllegalStateException("搜索学生失败：" + word, e);
        }
    }

    /**
     * 教师看板：本人课程的三类人数、按班完成情况与待录入清单（S25、S30）。
     *
     * <p>课程级数字一律由班级行相加得出，不另写一条课程级 SQL：同源同口径是 BR13 的硬要求，
     * 两条 SQL 各算一遍，日后有人只改一边，看板与工作台就会对不上，而且很难发现。
     *
     * @param courseId 只统计这一门；传 null 表示本人全部。指定时仍要过归属判定，
     *                 否则"看别人的统计"只要在查询串里换个 id 就能做到
     */
    public Map<String, Object> dashboard(long teacherId, Long courseId) {
        if (courseId != null) {
            Course course = dao.findById(courseId);
            if (course == null) {
                throw ApiException.notFound("课程不存在：" + courseId);
            }
            if (course.getTeacherId() != teacherId) {
                throw ApiException.forbidden("只能查看本人课程的统计");
            }
        }

        List<DashboardRow> rows = dao.listDashboardRows(teacherId, courseId);

        Map<Long, Map<String, Object>> byCourse = new LinkedHashMap<>();
        Map<Long, List<Map<String, Object>>> groupsByCourse = new LinkedHashMap<>();
        // 课程级"还有几个组没确认"，只用于判断是否进待录入，不对外返回
        Map<Long, Integer> unconfirmedByCourse = new LinkedHashMap<>();
        int confirmedSheets = 0;
        int draftSheets = 0;

        for (DashboardRow row : rows) {
            Map<String, Object> item = byCourse.get(row.getCourseId());
            if (item == null) {
                item = new LinkedHashMap<>();
                item.put("id", row.getCourseId());
                item.put("code", row.getCode());
                item.put("name", row.getName());
                item.put("termCode", row.getTermCode());
                item.put("memberCount", 0);
                item.put("enteredCount", 0);
                item.put("failedCount", 0);
                byCourse.put(row.getCourseId(), item);
                groupsByCourse.put(row.getCourseId(), new ArrayList<Map<String, Object>>());
                unconfirmedByCourse.put(row.getCourseId(), 0);
            }

            // 没有成员的课程只有 LEFT JOIN 的一行占位，classId 为 0，不给它挂分组
            if (row.getClassId() <= 0) {
                continue;
            }

            Map<String, Object> group = new LinkedHashMap<>();
            group.put("classId", row.getClassId());
            group.put("className", row.getClassName());
            group.put("sheetId", row.getSheetId());
            group.put("status", row.getStatus());
            group.put("confirmedAt", row.getConfirmedAt());
            group.put("memberCount", row.getMemberCount());
            group.put("enteredCount", row.getEnteredCount());
            group.put("failedCount", row.getFailedCount());
            groupsByCourse.get(row.getCourseId()).add(group);

            item.put("memberCount", (Integer) item.get("memberCount") + row.getMemberCount());
            item.put("enteredCount", (Integer) item.get("enteredCount") + row.getEnteredCount());
            item.put("failedCount", (Integer) item.get("failedCount") + row.getFailedCount());

            if ("confirmed".equals(row.getStatus())) {
                confirmedSheets++;
            } else {
                // 没建单的组不算"草稿成绩单"：单还不存在，说成草稿会让人以为里面有数据
                if (row.getSheetId() > 0) {
                    draftSheets++;
                }
                unconfirmedByCourse.put(row.getCourseId(),
                        unconfirmedByCourse.get(row.getCourseId()) + 1);
            }
        }

        List<Map<String, Object>> courses = new ArrayList<>();
        List<Map<String, Object>> pending = new ArrayList<>();

        for (Map.Entry<Long, Map<String, Object>> entry : byCourse.entrySet()) {
            Map<String, Object> item = entry.getValue();
            int member = (Integer) item.get("memberCount");
            int entered = (Integer) item.get("enteredCount");
            int missing = member - entered;

            item.put("missingCount", missing);
            // 0 人课程算 0%，不出现 NaN，也不显示 100%（S30：0/0 不显示百分比或错误）
            item.put("progress", member == 0 ? 0 : Math.round(entered * 100f / member));
            item.put("sheets", groupsByCourse.get(entry.getKey()));
            courses.add(item);

            int unconfirmed = unconfirmedByCourse.get(entry.getKey());
            if (unconfirmed > 0) {
                Map<String, Object> p = new LinkedHashMap<>();
                p.put("courseId", item.get("id"));
                p.put("code", item.get("code"));
                p.put("name", item.get("name"));
                p.put("missingCount", missing);
                p.put("unconfirmedCount", unconfirmed);
                // 人都录完但没确认，说"还差 0 人未录入"就是句废话，得说清还差什么
                p.put("hint", missing > 0
                        ? "还差 " + missing + " 人未录入"
                        : "成绩已录完，待确认");
                pending.add(p);
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("courseCount", courses.size());
        summary.put("pendingCount", pending.size());
        summary.put("confirmedSheetCount", confirmedSheets);
        summary.put("draftSheetCount", draftSheets);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("summary", summary);
        out.put("courses", courses);
        out.put("pending", pending);
        return out;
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

    private static RuntimeException courseWriteError(IllegalStateException error) {
        if (error.getCause() instanceof SQLIntegrityConstraintViolationException sql && sql.getErrorCode() == 1062) {
            return ApiException.conflict("COURSE_CODE_TAKEN", "该学期已有相同课程代码，请核对课程代码或学期");
        }
        return error;
    }

    private static String checkTermCode(String raw) {
        String code = raw.trim();
        if (code.isEmpty()) {
            return "";
        }
        var match = TERM_PATTERN.matcher(code);
        if (!match.matches() || Integer.parseInt(match.group(2)) != Integer.parseInt(match.group(1)) + 1) {
            throw ApiException.badRequest("请填写有效学期，例如 2026-2027-1");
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
        return setSettings(teacherId, null, form);
    }

    /** 指定 courseId 时仅更新本人该课程，空值用于显式批量操作。 */
    public Map<String, Object> setSettings(long teacherId, Long courseId, CourseSettings form) {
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
            List<Course> mine = dao.settingsOfTeacher(conn, teacherId, courseId);
            if (mine.isEmpty()) {
                if (courseId != null) {
                    throw ApiException.notFound("课程不存在或不属于当前教师");
                }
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
                List<Long> groups = dao.classIdsOf(conn, c.getId());
                for (Long classId : groups.isEmpty() ? List.of(0L) : groups) {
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

    public List<GradeComponents.Weight> setComponentScheme(long teacherId, long courseId, GradeComponents.SchemeChange change) {
        if (change == null || change.parts() == null) throw ApiException.badRequest("请选择分项方案");
        var scheme = normalizeScheme(change.parts());
        return inTransaction(conn -> {
            Course course = dao.findById(conn, courseId);
            if (course == null) throw ApiException.notFound("课程不存在");
            if (course.getTeacherId() != teacherId) throw ApiException.forbidden("无权修改该课程的分项方案");
            requireCourseOpen(course);
            if (!Objects.equals(course.getComponentScheme(), change.before())) {
                throw ApiException.conflict("SCHEME_CONFLICT", "课程分项方案已更新，请刷新后再编辑。");
            }
            if (!Objects.equals(course.getComponentScheme(), scheme)
                    && dao.updateComponentScheme(conn, courseId, teacherId, change.before(), scheme) == 0) {
                throw ApiException.conflict("SCHEME_CONFLICT", "课程分项方案已更新，请刷新后再编辑。");
            }
            return scheme;
        });
    }

    private void requireCourseOpen(Course course) {
        if (course.getArchivedAt() != null) throw ApiException.conflict("COURSE_ARCHIVED", "课程已归档，请联系教务");
    }

    private static List<GradeComponents.Weight> normalizeScheme(List<GradeComponents.Weight> parts) {
        if (parts.isEmpty()) return null;
        if (parts.size() < 2 || parts.size() > 8) throw ApiException.badRequest("请设置 2 到 8 个分项");
        List<GradeComponents.Weight> result = new ArrayList<>();
        Set<String> names = new LinkedHashSet<>();
        int total = 0;
        for (GradeComponents.Weight part : parts) {
            String name = part == null || part.name() == null ? "" : part.name().strip();
            if (name.isEmpty() || name.length() > 20 || name.chars().anyMatch(Character::isISOControl)
                    || !names.add(name)) {
                throw ApiException.badRequest("分项名称须为 1 到 20 个字符，同一方案不可重名");
            }
            Integer weight = part.weight();
            if (weight == null || weight < 0 || weight > 100) throw ApiException.badRequest("权重须为 0 到 100 的整数");
            total += weight;
            result.add(new GradeComponents.Weight(name, weight));
        }
        if (total != 100) throw ApiException.badRequest("各分项权重之和须为 100%");
        return List.copyOf(result);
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
