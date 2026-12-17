# 成绩更正并发审批验收

**2026-12-16 验收通过。** 两个独立教务会话同时批准同一条待审申请。学生成绩从 72.0 变为 88.5，数据库只新增一条本人公布记录、一条更正通知和一次正式确认。会话 B 获批，会话 A 收到 HTTP 409 `SHEET_LOCKED`。

## 并发请求结果

在独立 Tomcat、隔离 MySQL 和 Chromium 131.0.6778.33 中使用当前 WAR。WAR SHA-256 为 `92d700af0bbe36bf2a0b8bba37ec99e1abbb39d69fe45d25322e57a125fd1f27`，对应当前工作区提交 `0da0d94`。教师通过正式页面首次公布 72.0，解锁后提交 88.5 的更正。随后使用同一指定教务账号登录两个独立会话。两边都通过「待审批更正 → 查看并审批」打开申请 1，核对均为待审且拟更正分数一致。 [审批前页面](concurrent-approval-evidence/01-both-pending.png)

两个浏览器会话同步点击「批准并公布」，均向 `POST /api/registrar/corrections/1` 发出真实请求。测试连接临时锁住隔离库中的成绩单 21，通过 MySQL `performance_schema.data_lock_waits` 确认两个审批事务都在等待 `grade_sheet` 行锁，再释放测试锁。表中发出时间取 Chromium 网络发送时间，返回时间取响应头收到时间，均为北京时间。

| 会话 | 请求发出 | 响应返回 | HTTP | 响应内容 |
| --- | --- | --- | --- | --- |
| A | 11:13:27.841 | 11:13:27.956 | 409 | `{"success":false,"code":"SHEET_LOCKED","message":"该成绩单已最终确认，需先解锁才能修改","data":null}` |
| B | 11:13:27.853 | 11:13:27.955 | 200 | `{"success":true,"code":null,"message":"ok","data":null}` |

较晚发出的请求比首个响应早约 **101.9 毫秒**。最终审批意见为「会话 B 核对原始分数」。请求顺序、响应正文和数据库锁等待观测均有原始记录。 [请求和时序记录](concurrent-approval-evidence/results.json)

## 数据库与学生端核对

| 项目 | 审批前 | 两次响应返回后 |
| --- | --- | --- |
| 更正申请 1 | 待审，审批人和意见为空 | 已批准，审批人为指定教务，意见为会话 B 提交的内容 |
| 成绩单 21 | 更正中，版本 2 | 已确认，版本 3 |
| 学生正式成绩 | 72.00 | 88.50 |
| 学生本人正式公布记录 | 记录 1，72.00 | 保留记录 1，仅新增记录 2，88.50 |
| 站内通知 | 一条首次公布通知 | 仅新增一条更正公布通知，目标为 `publication:2` |
| 变更日志 | 首次确认、解锁 | 新增一次分数更新和一次确认 |

学生从正常入口登录并点击更正通知，页面显示最新成绩 88.5，轨迹中仅有 88.5 和原来的 72.0。 [审批前数据库快照](concurrent-approval-evidence/before.tsv) · [审批后数据库快照](concurrent-approval-evidence/after.tsv) · [学生查分截图](concurrent-approval-evidence/02-student-publications.png)

## 代码中的防重复措施

- `SheetService.resolveCorrection` 在事务内审批。读取待审申请后，`requireOwned` 通过 `GradeSheetDao.lockHeader` 对成绩单执行 `SELECT … FOR UPDATE`。本轮会话 B 先完成并提交。会话 A 拿到锁时成绩单已经确认，`requireEditable` 返回 `SHEET_LOCKED`，它未走到公布和通知写入。 [审批事务和锁定检查](../../src/main/java/com/chasetj36/gradekeeper/service/SheetService.java) · [成绩单行锁](../../src/main/java/com/chasetj36/gradekeeper/dao/GradeSheetDao.java)
- 确认成绩单的更新带版本校验，审批状态更新带 `status='pending'` 条件。分数冻结、公布记录、更正通知和审批状态在同一事务中保存，运行时异常会触发回滚。公布记录另有 `sheet_id + student_id + sheet_version` 的唯一约束。 [审批状态更新](../../src/main/java/com/chasetj36/gradekeeper/dao/GradeCorrectionDao.java) · [公布版本唯一约束](../../db/schema.sql)

本轮使用测试账号、测试成绩和独立库，测试锁、数据库和临时 Tomcat 均已清理。
