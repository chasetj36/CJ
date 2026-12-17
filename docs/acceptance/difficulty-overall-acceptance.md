# 绩枢难度整体验收｜审批回滚后并发重试

**2026-12-16 整体验收通过。** 同一条成绩更正申请在最后写审批状态时失败，已执行的业务写入全部回滚。撤除故障后，两个教务会话并发重试，仅一方批准并公布成功。学生最终可查到 88.5 和原来的 72.0。**难度占项目总评 15%，实际得分由老师评定。**

本轮使用当前 WAR、独立 Tomcat、隔离 MySQL 和 Chromium 131.0.6778.33。WAR SHA-256 为 `92d700af0bbe36bf2a0b8bba37ec99e1abbb39d69fe45d25322e57a125fd1f27`。测试课程 `QA-DIFFICULTY`、成绩单 21、申请 1 贯穿全过程。教师、教务及学生均从正常登录页进入。未发现验收阻塞，业务代码未修改。

## 操作与数据库核对

| 阶段 | 接口和页面结果 | 数据库核对 |
| --- | --- | --- |
| 首次公布，再提交更正 | 教师通过工作台公布 72.0，解锁后提交更正为 88.5。 | 申请待审，成绩单为版本 2，学生正式成绩 72.00。本人公布记录、通知各 1 条，变更日志 2 条。 [故障前快照](difficulty-overall-evidence/01-before.tsv) |
| 审批末尾失败 | 教务点击「批准并公布」，返回 HTTP 500，页面提示「服务异常，请稍后重试」。学生刷新后仍可查到 72.0 和原公布记录。 | 故障前后业务快照逐字节一致，申请仍待审，成绩单版本、正式分数、公布记录、通知和变更日志全部保持原值。 [失败后快照](difficulty-overall-evidence/02-after-failure.tsv) · [失败提示](difficulty-overall-evidence/01-final-approval-failed.png) · [失败后学生查分](difficulty-overall-evidence/02-student-after-failure.png) |
| 撤除故障后并发重试 | 同一教务账号的两个独立会话均打开原待审申请，点击批准后 B 返回 HTTP 200，A 返回 HTTP 409 `SHEET_LOCKED`。学生通过新通知查到 88.5，仍可查看 72.0。 | 申请只批准一次，保存 B 的意见。成绩单版本从 2 到 3。公布记录和通知各只新增 1 条，变更日志新增一次改分和一次确认。 [待审重试页面](difficulty-overall-evidence/03-retry-pending.png) · [重试后快照](difficulty-overall-evidence/03-after-concurrent-retry.tsv) · [新旧成绩同屏](difficulty-overall-evidence/04-student-after-retry.png) |

故障通过隔离库中的测试触发器注入。它只拦截申请 1 从 `pending` 到 `approved` 的更新，并在抛错前检查本次成绩、正式公布记录、通知与确认日志是否已写入当前事务。服务端日志中的 `GradeCorrectionDao.resolve` 和触发器专用错误标记共同定位到最后一次审批状态写入。 [触发器原文](difficulty-overall-evidence/fault-trigger.sql) · [故障日志](difficulty-overall-evidence/failure-log.txt)

## 并发重试时序

两次请求均为 `POST /api/registrar/corrections/1`。下表时间为北京时间，发送时间取 Chromium 网络发送事件，响应时间取响应头收到事件。隔离库的测试连接短暂锁住成绩单，确认两个业务事务已同时等待同一张成绩单的行锁后释放。

| 会话 | 请求发出 | 响应返回 | HTTP | 响应 |
| --- | --- | --- | --- | --- |
| A | 11:41:57.690 | 11:41:57.743 | 409 | `SHEET_LOCKED`，该成绩单已最终确认 |
| B | 11:41:57.690 | 11:41:57.742 | 200 | `success=true`，批准成功 |

两次网络发送时间相差约 **0.27 毫秒**，较晚发出的请求比首个响应早约 **51.9 毫秒**。MySQL 同时观测到 **2 个等待成绩单行锁的事务**。原始记录包含更高精度的时间戳、两次重试的请求和响应正文，以及首次 HTTP 500 的响应。 [时序和接口原始记录](difficulty-overall-evidence/results.json)

## 源码与验收对应关系

- **行锁保证同一成绩单按顺序审批。** `SheetService.resolveCorrection` 读取待审申请后，通过 `requireOwned` 调用 `GradeSheetDao.lockHeader`，用 `SELECT … FOR UPDATE` 锁定成绩单。B 提交后，A 取得行锁并读取已确认状态，`requireEditable` 返回 `SHEET_LOCKED`。因此，A 没有进入写公布记录和通知的步骤。成绩单确认更新还校验 `version`，审批更新带 `status='pending'` 条件。 [审批入口](../../src/main/java/com/chasetj36/gradekeeper/service/SheetService.java#L267) · [成绩单锁](../../src/main/java/com/chasetj36/gradekeeper/dao/GradeSheetDao.java#L47) · [审批结果更新](../../src/main/java/com/chasetj36/gradekeeper/dao/GradeCorrectionDao.java#L110)
- **事务保证每次审批的写入一起提交或回滚。** `publish` 更新成绩单版本、冻结正式成绩并写入公布记录和审计日志。外层同一事务随后写入更正通知和审批结果。最后一步抛异常时，`inTransaction` 回滚已执行的写入。三份快照证明失败本身未留下新版本、通知或变更日志，也未使原申请失去可重试状态。 [正式公布写入](../../src/main/java/com/chasetj36/gradekeeper/service/SheetService.java#L210) · [提交与回滚](../../src/main/java/com/chasetj36/gradekeeper/service/SheetService.java#L717)

## 已通过与待复验

- 已通过同一申请的首次公布、提交更正、审批末尾故障回滚、学生刷新查原分、两个会话并发重试及最终公布查分。 [本轮浏览器断言](difficulty-overall-evidence/results.json)
- 待复验的是答辩部署环境中按同一流程运行的结果。本轮证据来自独立 Tomcat、隔离 MySQL、同一申请和两个教务会话。

隔离库的测试触发器、临时锁、数据库和 Tomcat 已清理。 [第 1 轮并发审批](concurrent-approval.md) · [第 2 轮审批回滚](late-approval-rollback.md)
