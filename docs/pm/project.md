# 绩枢（GradeKeeper）成绩管理系统

ID: GK-CJ-2026
Revision: 2
Updated: 2026-11-06T21:20+08:00
Owner: 唐俊（成都东软学院 软件工程 24068240234，软工2501班）
Timezone: Asia/Shanghai (UTC+08:00)
Baseline: 2026-10-14（用户故事清单填写日）／2026-10-18（原型定稿）
Target: 未知（课程作业交付日期未记录，待唐先生补充）
Next review: S15／S16 完成后，或每次会话收工

## Objective and success criteria

做一个教师端 + 学生端双角色的成绩管理系统，作为 JavaWeb 应用开发课程作业，
同时作为需求、设计、编码、测试全过程的实操载体。

成功标准（可验证）：
1. 用户故事清单 33 条（S01—S33）全部有服务端实现，且每条至少通过一次正常路径与一次异常路径实测。
2. 8 个页面（index / dashboard / classes / courses / workspace / my-grades / profile / account）均接真实接口，无残留假数据。
3. 业务主链路可完整走通：建班级 → 加学生 → 建课程 → 加入成员 → 建成绩单 → 录分暂存 → 最终确认 → 学生查分 → 解锁更正 → 重新确认。
4. 权限由服务端强制：教师不能碰他人课程，学生不能读写他人成绩，未登录一律 401。
5. 界面尺寸与配色以 32 张原型图（画布 1440×900，与视口 1:1）为唯一基准。

## Scope

Included:
- 登录与身份（S01、S02）、班级与学生目录（S03—S10）
- 课程与课程成员（S11—S17）
- 成绩录入、最终确认、并发保护、解锁更正与变更历史（S18—S22、S31、S32）
- 学生端查分与档案（S23、S24、S28、S29）
- 教师看板与录分设置（S25、S30、S33）
- 课程工作台分组与空态（S26、S27）

Excluded（《轻量需求说明》排除清单原文）:
- 撤销上次确认（解锁后需重新确认，不做撤回）
- 审计报表与历史导出
- 多教师协作、学生自助注册、跨校数据

## Constraints and assumptions

1. 单人开发，无并行协作者；提交直接进 main。
2. 技术栈锁定：前端原生 HTML + CSS + JS 无框架；后端 Servlet + HikariCP + MySQL 8.4；JDK 17 + Tomcat 9 + Maven。
3. 数据模型锁定 9 张表：account、student、clazz、course、course_member、grade_sheet、grade、change_log、grade_summary。
4. Tomcat 必须由唐先生在 agent 之外双击 tools\open-app.cmd 启动；agent 内拉起的进程在回合结束会被回收。这条决定了验证节奏：不能随时自测。
5. 含明文口令的命令会被审批拦截，测试须用临时文件传参（登录体 -d @file，MySQL --defaults-extra-file）。
6. 假设：课程作业评分以功能完整性与文档一致性为主，不要求并发压测与自动化测试覆盖率。
7. 未知：交付截止日期、是否需要答辩演示、三份 docx 是否还需要随代码更新。

## Authoritative records and sources

| 记录 | 位置 | 权威范围 |
| --- | --- | --- |
| 需求（BR01—BR20） | 唐俊+轻量需求说明（学生练习）.docx | 业务规则与验收示例 |
| 用户故事（S01—S33） | 唐俊+用户故事清单（学生练习）.docx | 故事与验收标准 |
| 待办与迭代 | 唐俊+产品待办列表（学生练习）.docx | 轮次与优先级 |
| 视觉基准 | 原型图片/（32 张，2026-10-18 定稿） | 布局、尺寸、文案 |
| 库表与种子 | db/schema.sql、db/seed.sql | 数据结构与基线数据 |
| 代码 | src/main/java、src/main/webapp | 实现事实 |
| 任务状态 | docs/pm/tasks.md | 各故事状态与证据（本文件为准） |
| 交接摘要 | docs/pm/handoff.md、.workbuddy/memory/PROGRESS.md | 续接开发 |
| 决策与风险 | docs/pm/risks-decisions.md | 已定方案与遗留风险 |
| 提交规范 | CONTRIBUTING.md | 提交信息格式与粒度 |

说明：以上 docx 为课程交付物，改动前须征得唐先生同意；本文件与 tasks.md 属项目管理记录，不含交付承诺。
