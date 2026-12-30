# B5 教务端验收

2026-12-29 · [本机入口](http://127.0.0.1:8080/grade-keeper/index.html) · B 阶段计划权重累计 90%。

## 开发范围

沿用 registrar.html 的视图路由和 B1 外壳。对照 A4 七张画板和 A5 视觉规范、确认反馈及三端一致性，保留现有学期选择、截止管理、变更记录和考试入口。9 个改动文件均在 src/main/webapp/assets 内。

| 画板 | 文件及取舍 |
|---|---|
| F4A2z 工作台 | js/registrar-home.js、css/registrar.css。校园图仅在首页出现。提醒直达申请，保留逾期跟进与教学班确认图。 |
| FXo0U 课程进度 | js/registrar.js。展开班级显示已录、应录、百分比和公布状态，搜索无结果可清空。默认展开有班课程。 |
| yuCK7 归档 | js/registrar-archive.js。保留不可归档原因、操作记录及恢复说明，确认窗明确影响范围。 |
| FyMx1 更正审批、d15Ul 历史 | js/registrar-approval.js、css/registrar-approval.css。双栏核对，手机列表与详情切换。总评差值带方向，分项不同保留原文，驳回注明申请值未生效。历史按日期、结果与关键词检索，每页 10 条。 |
| bm084 考试核定 | js/registrar-exams.js、css/registrar-exams.css。保留按学生选择考试记录的完整视图，二次确认并列展示当前值和拟公布结果。相同依据、成绩和说明不重复提交。 |
| L1rie 账号 | css/account.css 限定教务角色。沿用认证及密码规则，保留管理范围提示。 |

## 真实验收

独立 Tomcat 18491，JVM user.home 指向 target/b401qa。核实 JDBC、MySQL @@port 33491、@@datadir 指向该目录的 data。隔离种子补充教师授课范围、多个学期与班级。原成绩公布、申请、考试登记通过教师接口准备，教务审批、归档、恢复和考试核定使用 Chromium 操作真实页面。截图分批取自隔离环境。

- 工作台调用 registrar/courses 与 registrar/corrections，按授权开课 ID 和所选学期过滤。快照 6 门课、5 个教学班、4 个未确认班（含 1 个更正中）、待审 1 条。导航按全部学期计数。课程和教学班分别统计，录分按班内人次。首次逾期排除更正中班级。全录满仍待教师确认。跨期同码课程按教师、学期组合查得 1 门，清空筛选可恢复。
- 审批案例涉及 4 人，72.5 → 88.5、0 → 10、59.9 → 55、100 → 84（平时 90 占 40%，期末 80 占 60%）。首位学生原值 72.5。驳回缺意见被拦截，填写原因驳回后教师记录 rejected，学生仍为 72.5。另一教务会话使用旧页面批准被服务端拒绝，页面提示刷新。教师重提后双击确认仅 1 个写请求，学生更新为 88.5，收到更正通知，待审 1 → 0，历史保留批准、驳回两份。学生及教师审批均返回 403。
- 归档前取消无写入。待审且成绩单未确认时返回 409 ARCHIVE_NOT_READY。全部确认后归档，教师仍能查课，学生仍见 88.5。恢复须填写说明。归档前、归档中、恢复后对比 4 个成员 ID 与成绩、学生查询结果、历史申请 ID 一致。相同归档或恢复请求按服务端规则幂等，记录合计 2 条。学生及教师归档均为 403。
- 考试案例原成绩 85.5，教师登记补考 76 后学生仍见 85.5。空输入拦截，0 分可预览后取消。教务核定 76 后教师查到核定记录，学生有效成绩 76，原公布值仍为 85.5。旧依据版本重复请求返回 409 EXAM_RESULT_CHANGED。学生和教师核定请求均为 403。核定由教务选取考试记录并决定结果，页面未自行重算正式成绩。
- 历史日期、学号、审批结果、学期和刷新组合检查通过。另以连续申请及驳回生成 11 条历史，第二页 1 条，长理由可查看，学生正式值保持 88.5。教务账号空提交触发校验，无教师纠错入口。
- 含 0 分的教学班实测 2/2 人、100% 仍标为已录满待确认。其他两班保持未建单。首次录分截止经二次核对保存，回查北京时间 2030-06-01 15:00。仅在隔离教务账号执行改密并收到成功反馈。该库供测试使用，后续请重建测试种子。

## 响应式与异常

工作台实测 1920×1080、1440×900、1366×768、1280×720、768×1024、390×844、320×568。进度、归档、历史、考试另测 1366、768、390、320 宽。审批详情检查桌面、390 和 320 宽，未发现整页横向溢出。复查后消除窄屏确认状态重复文字，默认展开有教学班的课程，并给可滚动对比表增加焦点和提示。

模拟异常使用 Playwright 中断请求。进度读取失败后手动刷新恢复。审批提交中断提示结果未确认，返回后意见仍在，手动再次提交成功。未模拟服务端已提交但响应丢失的全部时序。

## 构建与部署

关联 8 个 JS 语法检查通过。独立副本 Maven 离线 package，Surefire 核实 gk.integration=true 和隔离 user.home，85 项通过，失败、错误、跳过均为 0。最终构建复跑审批、归档、考试及主要适配检查。

核对 Tomcat Context 的 docBase 为 D:/XueXi/javaweb/CJ/target/grade-keeper。原目录及 WAR 已备份至 C:/Users/21839/.gradekeeper/backups/B5-20261229-201425，回退可恢复备份中对应资源及 WAR。部署前后逐项比对源码、WAR 条目、展开文件及 8080 登录后的 HTTP 响应，9 项一致。WAR SHA-256 为 C3C2DFE8C3AE33A7B4103129E1F308E8D8C051BFC1A581F9886F9B408B2E692F。

8080 只读冒烟覆盖教务工作台、进度、审批、历史、账号、教师看板及学生成绩首页，三角色注销均返回 200。正式业务数据和配置未修改，隔离服务已关闭。未提交或推送 Git。

## 边界与风险

历史接口最多返回最近 100 条，筛选与分页仅覆盖该范围。接口无独立审批人姓名字段，未推断审批人。并发验证覆盖两个独立会话先驳回、旧页后批准，未压测同毫秒竞争。未穷举真机软键盘、跨学期多轮更正、缺考缓考重修等组合。可进入 B6，未提前执行全系统回归。

## 截图索引

[工作台1920](B5-preview/home1920.png) · [工作台1366](B5-preview/home1366.png) · [待审批](B5-preview/pending.png) · [处理完毕](B5-preview/cleared.png) · [手机工作台](B5-preview/home390.png) · [侧栏折叠](B5-preview/compact.png)

[课程进度](B5-preview/progress.png) · [教学班明细](B5-preview/groups.png) · [录满待确认](B5-preview/full.png) · [截止设置](B5-preview/deadline.png) · [手机进度](B5-preview/phonecourses.png)

[归档列表](B5-preview/archive.png) · [条件限制](B5-preview/block.png) · [确认归档](B5-preview/archiveConfirm.png) · [归档后](B5-preview/archived.png) · [解除归档](B5-preview/restore.png) · [操作记录](B5-preview/archiveLog.png)

[待审列表与详情](B5-preview/approval.png) · [手机审批](B5-preview/mobileApproval.png) · [驳回](B5-preview/reject.png) · [批准](B5-preview/approve.png) · [并发冲突](B5-preview/conflict.png) · [学生同步](B5-preview/student.png)

[审批历史](B5-preview/history.png) · [分项对比](B5-preview/historyParts.png) · [驳回详情](B5-preview/rejected.png) · [长原因与分页](B5-preview/long.png) · [手机历史](B5-preview/phonehistory.png)

[考试核定](B5-preview/exam.png) · [预览0分](B5-preview/examZero.png) · [核定确认](B5-preview/examConfirm.png) · [生效结果](B5-preview/examDone.png) · [学生回查](B5-preview/examStudent.png) · [手机核定](B5-preview/phonecoursessheet.png) · [教务账号](B5-preview/account.png)
