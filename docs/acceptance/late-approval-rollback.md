# 难度第 2 轮验收｜审批结果保存失败后的事务回滚

**2026-12-16 验收通过。** 成绩、公布快照、通知和确认日志已经写入事务时，最后的审批状态更新失败。事务回滚后，申请仍待审，学生仍可查到 72.0。撤除故障后，从同一教务弹窗重试成功，最新正式成绩为 88.5，原来的 72.0 仍可查。

## 测试方式与故障位置

使用当前 WAR、独立 Tomcat、隔离 MySQL 和 Chromium 131.0.6778.33。WAR SHA-256 为 `92d700af0bbe36bf2a0b8bba37ec99e1abbb39d69fe45d25322e57a125fd1f27`。教师从正常页面首次公布 72.0，再提交 88.5 的更正。指定教务从「待审批更正」打开申请 1，成绩单编号为 21。

测试触发器只作用于隔离库中申请 1 从 `pending` 更新为 `approved` 的语句。触发器在同一个事务内核对成绩单已变为版本 3、88.50 已写入正式分数、本次公布记录与更正通知已绑定，且确认日志已写入。在这些条件全部成立时，触发器才抛出标记为 `QA_FINAL_APPROVAL_UPDATE_BLOCKED_AFTER_PUBLICATION` 的 SQLSTATE `45000`。服务端日志记录 `GradeCorrectionDao.resolve` 保存审批结果失败。 [触发器原文](late-approval-rollback-evidence/fault-trigger.sql) · [服务端日志摘录](late-approval-rollback-evidence/failure-log.txt)

## 三阶段核对

| 核对项 | 故障前 | 审批失败后 | 撤除故障并重试后 |
| --- | --- | --- | --- |
| 申请与成绩单 | 待审，成绩单为更正中、版本 2 | 仍待审，状态和版本不变 | 已批准，成绩单已确认、版本 3 |
| 学生正式成绩 | 72.0 | 刷新仍为 72.0 | 88.5，历史可查 72.0 |
| 本人公布记录 | 1 条 | 仍为 1 条 | 2 条，仅新增本次 88.5 |
| 本人站内通知 | 1 条首次公布通知 | 仍为 1 条 | 2 条，仅新增 1 条更正通知，指向本次公布记录 |
| 变更日志 | 2 条，首次确认及随后解锁 | 仍为 2 条 | 4 条，本次新增一次分数更新和一次确认 |
| 批准接口 | 申请待审 | HTTP 500，`success=false`，提示「服务异常，请稍后重试」 | HTTP 200，`success=true`，同一请求体 |

故障前和审批失败后的快照逐字节一致。重试后的新公布记录和通知均为编号 3，验收计数以实际保存的记录为准。 [故障前快照](late-approval-rollback-evidence/01-before.tsv) · [失败后快照](late-approval-rollback-evidence/02-after-failure.tsv) · [重试成功后快照](late-approval-rollback-evidence/03-after-retry.tsv) · [两次接口响应](late-approval-rollback-evidence/results.json)

[教务端失败提示](late-approval-rollback-evidence/01-approval-failed.png) · [失败后学生仍见 72.0](late-approval-rollback-evidence/02-student-after-failure.png) · [重试后学生查看新旧版本](late-approval-rollback-evidence/03-student-after-retry.png)

## 行锁与事务回滚各自验证了什么

- **行锁串行化同一张成绩单的审批。** 第 1 轮两个请求发出后，MySQL 观测到两个事务同时等待行锁。先完成的会话提交后，另一个会话取得锁，读到成绩单已确认，返回 HTTP 409 `SHEET_LOCKED`。本次更正只公布一次。 [第 1 轮并发证据](concurrent-approval.md) · [成绩单行锁](../../src/main/java/com/chasetj36/gradekeeper/dao/GradeSheetDao.java#L47)
- **事务回滚保证审批状态和所有副作用一起提交或撤销。** 第 2 轮的单次批准已经执行成绩冻结、公布记录、通知和审计写入，最后更新审批状态时抛异常后，`inTransaction` 回滚这些写入，申请保留在可重试的待审状态。 [审批事务与回滚](../../src/main/java/com/chasetj36/gradekeeper/service/SheetService.java#L717) · [审批状态更新](../../src/main/java/com/chasetj36/gradekeeper/dao/GradeCorrectionDao.java#L110)

故障触发器已撤除，隔离 MySQL 和临时 Tomcat 已清理。
