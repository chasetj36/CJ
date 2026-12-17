# 团队合作与项目管理第 1 轮｜发布前测试验收

**候选版本通过本轮发布前测试。** 2026-12-16 在独立 Tomcat、隔离 MySQL 和 Chromium 131.0.6778.33 中，按正常页面入口完成主线及暂存版本冲突恢复，7 项实测均通过。**发布前测试对应项目总评 8 个百分点，实际得分由老师评定。**

## 候选版本和工作区

| 核对项 | 记录 |
| --- | --- |
| Git 提交 | `0da0d9420adaeb467762a5a57add128c71605042`，分支 `main`。 |
| 实际部署 WAR | `target/grade-keeper.war`，SHA-256 为 `92d700af0bbe36bf2a0b8bba37ec99e1abbb39d69fe45d25322e57a125fd1f27`。本轮使用这份已构建的 WAR，部署后核对了工作台、教务、通知、学生历史脚本及样式与当前源码内容一致。 |
| 开始验收时的工作区 | `src/`、`db/` 和 `pom.xml` 与候选提交一致，这些路径没有未跟踪文件。工作区另外存在三份 Word 文档的删除与新增记录，以及未跟踪的难度验收材料。原始 Git 状态随结果保存。 [候选版本、Git 状态与接口记录](release-pretest-evidence/results.json) |

隔离库预置测试账号、班级、两门课程和成绩单。主线课程 `QA-RELEASE-MAIN` 的成绩从空白录入，异常课程 `QA-RELEASE-CONFLICT` 有用于制造版本冲突的起始成绩。均通过正常页面完成本轮操作。 [测试起始快照](release-pretest-evidence/00-initial.tsv)

## 本候选版本本次实测

| 编号 | 场景 | 预期 | 实际结果 | 状态 | 证据 |
| --- | --- | --- | --- | --- | --- |
| R01 | 教师录分和暂存 | 刷新后成绩仍在，学生尚不可查分。 | 教师录入 72.0 和 83.5，暂存 HTTP 200。刷新保留两条成绩，学生接口显示未公布，正式记录为空。 | 通过 | [教师暂存后截图](release-pretest-evidence/01-teacher-saved.png) |
| R02 | 首次公布及学生查分 | 成绩单锁定，学生查到本人 72.0 和一次正式公布。 | 最终确认 HTTP 200，成绩单只读。学生正常进入成绩页看到 72.0 和一条正式记录。 | 通过 | [首次查分](release-pretest-evidence/02-initial-published.png) |
| R03 | 教师发起更正 | 教师看到 72.0 → 88.5 的差异；待审期间学生仍看到原成绩。 | 提交更正 HTTP 200，显示「更正审批中」。学生刷新后仍为 72.0，仅有首次公布记录和原通知。 | 通过 | [教师更正预览](release-pretest-evidence/03-teacher-correction.png) · [待审快照](release-pretest-evidence/01-correction-pending.tsv) |
| R04 | 指定教务批准 | 保存审批结果，只新增一次更正公布与对应通知。 | 「批准并公布」返回 HTTP 200，审批历史可查。目标学生新增一条 88.5 的公布记录和一条绑定该版本的通知。 | 通过 | [教务审批](release-pretest-evidence/04-registrar-approval.png) · [公布后快照](release-pretest-evidence/02-main-published.tsv) |
| R05 | 学生从通知查更正 | 点「查看相关事项」后直接看到本次版本、前后分数和公布说明。 | 自动打开正确学期，定位并高亮 72.0 → 88.5。页顶显示 88.5，原 72.0 仍可查。 | 通过 | [通知打开对应正式版本](release-pretest-evidence/05-student-notice-target.png) |
| R06 | 教师两个会话暂存冲突 | 拒绝旧版本，保留 A 的写入和 B 的未保存输入。 | A 暂存 86.5 成功。B 输入 91.5 后暂存返回 HTTP 409 `VERSION_CONFLICT`，弹窗列出未保存分数，数据库快照和日志与 A 保存后相同。 | 通过 | [冲突提示](release-pretest-evidence/06-stale-save-rejected.png) · [A 保存后](release-pretest-evidence/03-conflict-after-a.tsv) · [B 被拒后](release-pretest-evidence/04-conflict-rejected.tsv) |
| R07 | 读取最新版并恢复录入 | 读新成绩后可核对草稿，自行补录并暂存。 | 最新成绩单保留 86.5，清单对照乙的 91.5 和库中 65.0。手动补录 91.5 后暂存 HTTP 200，刷新仍有 86.5、91.5。异常课程没有公布记录。 | 通过 | [最新版对照清单](release-pretest-evidence/07-latest-comparison.png) · [恢复后刷新](release-pretest-evidence/08-recovered-after-reload.png) · [最终快照](release-pretest-evidence/05-conflict-recovered.tsv) |

本轮未发现阻塞或需要修复的缺陷。R06 的 HTTP 409 是预期保护，R07 已验证可按页面流程恢复。 [接口响应与自动化断言](release-pretest-evidence/results.json)

## 历史验收证据的适用范围

| 评分维度 | 已有证据及版本 | 本次如何采用 |
| --- | --- | --- |
| 实用性 | 漏录按班定位、补齐提示、跨页录分来自此前工作区版本。首轮旧版对照使用提交 `d26aceb`，新版没有记录可与本候选 WAR 对照的 SHA-256。 [漏录对照](practicality-round1.md) · [补齐反馈](practicality-fill-completion.md) · [跨页验收](workspace-keyboard-pagination.md) | 历史参考。本次实际重跑的实用路径是 R01 和 R06–R07，旧版点击或耗时数据不计入本轮通过项。 |
| 创新性 | Moodle 具名对照可作为设计资料。此前三角色整体验收的 WAR SHA-256 以 `c9000517` 开头，与本候选 WAR 不同。 [创新性汇总](innovation-overall-acceptance.md) · [通知步数记录](correction-notification.md) | 历史参考。本次通过的是 R03–R05 的更正审批及通知定位，未重测改版前用时或多通知对照。 |
| 完整度 | 首次公布、暂存冲突和归档三轮 WAR SHA-256 分别以 `ed974210`、`586beb39`、`86d85431` 开头。 [首次公布](completeness-round1.md) · [暂存冲突](completeness-round2.md) · [归档](completeness-round3.md) | 来自历史 WAR。本次以 R01–R07 的实测为准，重新覆盖首次公布和暂存冲突；归档路径本次未重跑。 |
| 难度 | 并发审批、审批末尾回滚和两者串联的 WAR SHA-256 都与候选 WAR 完全相同。 [并发审批](concurrent-approval.md) · [审批末尾回滚](late-approval-rollback.md) · [难度整体验收](difficulty-overall-acceptance.md) | 作为同一构建产物的已有证据，支持并发审批和事务回滚。本轮新增实测是暂存冲突恢复，审批故障注入和并发批准未重复计入。 |

## 待复验事项

- 目标部署环境、现有数据库的迁移路径及其他浏览器。本次使用的是按当前结构初始化的隔离库和桌面 Chromium。
- 如答辩或交付要求当前场次覆盖归档、跨页录分或审批并发和故障注入，需按各专项记录补跑。难度专项已有同一 WAR 的结果，其余专项的版本边界见上表。

临时 Tomcat 和隔离数据库已清理。
