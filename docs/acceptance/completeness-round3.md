# 完整度第 3 轮验收｜课程归档、查阅与解除归档

**结论。** 同一课程的两个教学班均确认后，指定教务可以归档。归档期间教师可以查阅各班成绩和名单，学生可以查询归档前的正式成绩与历史。教务填写恢复说明后可以解除归档，教师仍须按既有规则解锁并提交更正审批。

## 验收环境

2026-12-15 使用当前源码重新构建的绩枢 1.0.0 WAR。环境为 Chromium 131.0.6778.33、独立 Tomcat 9.0.123、JDK 17.0.20.1 和隔离 MySQL 8.4.9。WAR 的 SHA-256 为 `86d854311cce23116271e96ccfe36cfbe188591e0e12da74637f41689365c749`。

隔离课程 `COMP-QA-ARCHIVE` 由指定教务负责，含两个各 2 人的教学班，初始均待确认。教师、教务和学生均从登录页进入各自页面；一班、二班的首次确认、归档、解除归档和恢复后的更正提交均通过页面完成。

## 操作与实测

| 场景 | 浏览器结果 | 接口、数据库与截图 |
| --- | --- | --- |
| 只确认一班 | 教务工作台显示一班已确认、二班待确认。「归档课程」禁用。 | 归档接口返回 HTTP 409 `ARCHIVE_NOT_READY`，课程未归档。 [前置条件截图](completeness-round3-evidence/01-only-one-confirmed.png) |
| 两班全确认后归档 | 指定教务从工作台确认归档，刷新仍显示「已归档」，同时出现「解除归档」。 | `course.archived_at` 已保存。范围外教务的归档请求返回 HTTP 403。班级成绩、成绩单版本和公布记录与归档前一致。 [两班确认](completeness-round3-evidence/02-both-confirmed.png) · [归档后刷新](completeness-round3-evidence/03-archive-persisted.png) |
| 归档后教师查阅 | 两班均可逐班查看分数和名单，成绩框只读，暂存和最终确认禁用，移除入口不可用。 | 暂存、解锁、加入和移出都返回 HTTP 409 `COURSE_ARCHIVED`，数据库快照未变。 [一班成绩单](completeness-round3-evidence/04-archived-grades.png) · [二班成绩单](completeness-round3-evidence/05-archived-grades.png) · [归档后成员](completeness-round3-evidence/06-archived-members.png) |
| 归档后学生重登查分 | 两班各一名测试学生退出重登，分别看到归档前的 86.5、91.5 和本人正式公布轨迹。 | 归档前后的当前成绩、公布时间和履历记录逐项一致。 [一班学生](completeness-round3-evidence/08-student-first-class.png) · [二班学生](completeness-round3-evidence/09-student-second-class.png) |
| 按规则解除归档 | 留空说明时教务端提示填写恢复说明。指定教务填写「归档验收结束，恢复后复核原始评分」后解除归档，刷新后可再次归档。 | 空说明返回 HTTP 400。成功后 `archived_at` 清空，同一原因写入两个教学班的变更日志，已确认成绩单保持原版本。 [恢复说明](completeness-round3-evidence/10-unarchive-reason.png) · [解除后刷新](completeness-round3-evidence/11-unarchived-after-reload.png) |
| 教师恢复更正流程 | 教师从「我的课程」重新进入时，两班成绩仍按已确认状态锁定。解锁一班后，教师预览 86.5 → 88.0 并提交，显示「更正审批中」。 | 一班更正申请为 `pending`。二班成绩单仍锁定，学生端仍显示此前正式公布的 86.5，无新增公布记录。 [恢复后的更正预览](completeness-round3-evidence/12-restored-correction-preview.png) |

## 影响分级

归档后的「按班批量加入」仍可打开选班弹窗，提交后提示课程已归档。这是**界面提示方面的局部问题**。实测成员未增加，师生查阅和解除归档流程均可完成。本轮没有关键步骤受限或核心流程中断，业务代码未修改。 [归档后的加人提示](completeness-round3-evidence/07-archived-add-rejected.png)

6 组浏览器检查、84 项 Maven 测试和 WAR 构建通过。隔离库与临时 Tomcat 已清理。 [接口和数据库原始记录](completeness-round3-evidence/checks.json)
