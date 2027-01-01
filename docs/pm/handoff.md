# 交接记录 — GK-CJ-2026

## 2027-01-01 · 第三组课程交付（F1）

当前使用绩枢目录和 8080 / 3306 单环境，B7 与 D1-03 已完成。见 [F1 验收](../visual-upgrade/F1-final-release.md)。下文按原日期保留，单人开发描述仅反映当时记录，不代表当前组员分工。

## 2026-12-29 答辩冲刺交接（新会话先读本节即可）

**进度**　B1 公共组件已冻结，B2 登录页已验收，B3 学生端已开发并部署，等待教师端提示词。用户称下周三答辩，具体日期待确认。优先保证现场演示稳定。新会话先看最新用户要求，按需查文件，简体中文简报，未经明确要求不用子 Agent。

### 版本与运行

- 工作区 `D:/XueXi/javaweb/CJ`，分支 `main`，HEAD `40bbbba`。写本节前 Git 显示 35 项修改、39 项未跟踪记录（含目录）。**HEAD 不能还原全部 B1–B3 成果**，例如 student.css 和 B3-student.md 尚未跟踪。先查 git status，不覆盖、清理或回退现有工作区，未经授权不提交、不推送。
- Java 17、Maven WAR、Tomcat 9、MySQL 8.4、HikariCP。后端 Servlet → Service → DAO，原生 HTML/CSS/JS 在 src/main/webapp。[运行与测试说明](../../README.md)。配置在 Java 用户目录下的 .gradekeeper/db.properties，不输出或提交凭据。
- [本机入口](http://127.0.0.1:8080/grade-keeper/index.html)。B3 部署使用 D:/APP/tomcat9 的 conf/Catalina/localhost/grade-keeper.xml，外部目录 target/grade-keeper。不要直接 mvn clean 清掉运行目录。部署前核实 docBase 并备份，B3 部署前备份在 C:/Users/21839/.gradekeeper/backups/B3-20261229-095558。
- 本次复核 target/grade-keeper.war 的 SHA-256 与 [B3 验收](../visual-upgrade/B3-student.md) 一致，见 [资源清单](../visual-upgrade/B3-preview/baseline.json)。B3 当时 85 项测试通过、35 组视口无整页横向溢出，8080 学生登录及退出通过。本次交接未重跑服务和测试。B3 临时库已清理，后续写入测试须重新准备隔离库、独立 Tomcat 和测试账号，确认连接后再启用 gk.integration。

### 已完成与风险

- [B1 组件规范](../visual-upgrade/B1-component-guide.md) · [冻结记录](../visual-upgrade/B1-06-acceptance.md)。保留导航、反馈、控件及录分框桌面 37px、窄屏 32px。[B2 云端学府](../visual-upgrade/B2-login.md) 使用 A2-02，保护登录分流与首次改密。
- B3 覆盖成绩、历史、复核、通知、档案纠错、账号设置和个人报告。真实业务已跑通 72.5 → 待审仍为 72.5 → 批准后 88.5。跨学期与长报告为模拟读取。复核连击、离开保护、真机键盘及实体打印仍待专项验证。
- 静态审查发现 assets/js/app.js 同时处理导航、班级、课程和录分，renderWorkspace 约从第 2006 行开始。assets/css/app.css 跨端共享。优先局部修改 workspace.css 和现有模块，避免一次拆分。保护未保存输入、跨页键盘录分、冲突恢复、正式成绩隔离及 SheetService 审批事务。

### 下一步（建议，尚未执行）

1. B3.5 先核对未跟踪资源和备份，取得明确授权后再做版本提交。
2. B4 教师端按 [画板映射](../visual-upgrade/B1-01-baseline.md)、[A3 原型](../prototypes/A3-courses.pen) 和 [预览目录](../prototypes/A3-A5-preview/) 推进。按改动范围回归教师工作台和共用页面。
3. B5 教务端，B6 三端回归与答辩部署。C 动效视时间安排，深度重构建议答辩后再评估。

## 2026-12-16 交接摘要

当前为三端交付版本。交付-02 已完成，入口见[文档导航](../README.md)。[独立构建](../acceptance/delivery-round4.md)记录 84 项测试通过、三端流程及重启验证。目标环境、升级后全流程、备份恢复及跨浏览器仍待复验。Git 基线 0da0d94 后的工作区材料尚未提交。恢复前重新核对实际状态。

## 历史记录（以下结论仅适用于对应时间）

As of: 2026-11-15T21:36:00+08:00
Revision: 12
Checkpoint: GK-CJ-2026-R12-20261115
Root: D:/XueXi/javaweb/CJ
Mode: prepared，尚未在新聊天核验恢复
Owner: 唐俊；Timezone: Asia/Shanghai

## 当前中断边界

用户要求保存并核对交接，准备换聊天。本轮仅维护项目管理记录，不再修改功能。
最后完成的代码工作是：学生侧栏调整顺序、撤回登录页的铺满样式、重新打包。
没有待提交的后台写入，没有待回答的问题，没有已批准但未完成的部署或推送。
下一步由用户在同一项目打开新聊天，粘贴 resume-prompt.md；接手助手先核验记录并等待用户的新需求。
当前宿主未暴露 create_thread/list_projects/list_threads 工具，未创建聊天，也未归档本聊天。
项目仍在维护中，不代表已完成所有原始验收细节。

## 权威来源与协作边界

- 故事状态唯一登记册：docs/pm/tasks.md，先看 2026-11-15 当前状态小节，旧日期小节仅作历史。
- 风险与决策：docs/pm/risks-decisions.md；范围：docs/pm/project.md。
- 增量说明：docs/features/communication.md、docs/features/dashboard-evolution.md、docs/features/student-extensions.md。
- 三份 DOCX 现放在 docs/requirements/，历史文件名带有“唐俊+”前缀。
- docs/prototypes/ 是早期视觉依据；用户在本会话明确授权了看板、学生端及全站布局增量，后续明确要求优先。
- 不修改三份 DOCX、不重置数据库、不推送 Git、不修改工作区外文件，除非获得对应授权。
- 本轮保存交接和管理记录已由用户直接授权；不等于授权提交、推送、发布或继续新增功能。
- 项目管理技能通过读取文本应用：C:/Users/21839/.workbuddy/skills/universal-ai-project-manager/SKILL.md。
- 不假设旧聊天、浏览器会话、服务进程、工具审批在新聊天中仍然有效；不得覆盖现有工作来对齐旧记录。

## 最新用户界面要求（必须保留）

1. 登录界面不用改。曾添加的登录页铺满样式已经撤回，保持本轮全站布局调整前的居中卡片；不要再次把登录页拉满。
2. 其余业务页面的主要白色卡片填充可用内容区，同一排底边对齐，空态放在卡片内居中，分页/操作靠下；字段、按钮、文本域保持正常尺寸。
   桌面从 1001px 起使用填充布局，较窄屏自然排列；资料纠错文本域桌面固定 120px。
3. 学生侧栏顺序：我的课程与成绩 → 通知与成绩复核 → 资料纠错 → 个人信息 → 账号设置。
4. 教师看板顶部搜索、筛选、身份区提高对比度，维持现有蓝白配色。
5. 各班状态按课程内的班级逐行显示，班级可点击进入对应工作台。
   下方已由重复的“班级进度地图”改为“班级任务总览”：同一班的跨课程待办归在一起，已确认课程可展开。
   上方按课程查看，下方按班级处理，避免再重复展示同一套进度。
6. 增量强调可解释、可操作、可追溯的师生协作，不宣称使用 AI 预测；排名、学期、导入导出等原文排除项未擅自加入。

## 已落地的功能

- 修复最终确认忽略当前输入的问题：校验、保存、正式公布在同一事务中完成；有未保存编辑时切换/离开可保存、放弃或取消。
- 课程单独录分设置接口；批量修改有明确范围及确认。课程/学生/录分列表分页、搜索筛选，录分跨页输入参与完整保存。
- 真实身份侧栏、移动端导航与表格滚动、账户表单反馈。
- 通知与成绩复核：师生角色页 communication.html；学生本人已公布成绩发起申请，任课教师答复；同一学生课程仅一条待处理申请，通知与业务同事务。
- 教师行动看板：真实登记统计、班级任务聚合、可解释关注建议、最近五组操作摘要、真实复核待办。看板接口不返回具体分数。
- 学生资料纠错：姓名/学号/当前班级，选择受理教师，学生查看自己的申请；指定教师批准或说明原因驳回。
  同字段仅一条待处理；审批校验当前资料是否已变更。只更新目标字段，不改变登录名、密码、历史课程分组或成绩。
- 正式公布轨迹：本人加入课程的正式快照，冻结分数与显示精度；保存草稿及解锁不泄露草稿、不新增正式记录。
  升级前只有当前已公布结果作为“启用时留存”基线，不推测更早版本。
- 教师改分后重新公布，公开说明必填；首次确认说明可选。学生成绩卡显示最新复核状态。
- 全站业务卡片填充、空态/底部分页、移动端边界调整；登录页已恢复原样。

## 文件和接口索引

前端：src/main/webapp/ 下共 10 页：
index、dashboard、classes、courses、workspace、my-grades、profile、account、communication、profile-requests。
公共导航/工作台在 assets/js/app.js；布局在 assets/css/app.css。
增量脚本：assets/js/communication.js、dashboard-insights.js、profile-requests.js、student-progress.js。
后端包：src/main/java/com/chasetj36/gradekeeper/。
关键类：SheetService、CourseService、CommunicationService、StudentExtensionService；
DashboardInsightsDao、GradeSheetDao、MyDao；CommunicationServlet、StudentExtensionServlet、DashboardServlet、MeServlet。
主要接口：
- GET /api/dashboard 与 /api/dashboard/insights（仅教师）
- PUT /api/courses/{id}/settings
- /api/reviews/*、/api/notifications/*
- GET /api/profile-requests/options；GET/POST /api/profile-requests
- POST /api/profile-requests/{id}/process
- GET /api/my/publications?courseId=...
- POST /api/sheets/{id}/confirm 增加 publicationNote
详细语义见三个增量说明，不要只凭界面隐藏按钮判断权限。

## 数据库与运行

Java 17、Tomcat 9（javax Servlet）、Maven WAR、MySQL 8.4，原生 HTML/CSS/JS。
地址：http://127.0.0.1:8080/grade-keeper/
Tomcat context 只读核对为 target/grade-keeper，配置在 D:/APP/tomcat9/conf/Catalina/localhost/grade-keeper.xml。
本次交接探测 8080 无监听；需要浏览器复验时先检查，请用户运行 tools/open-app.cmd，不假设跨聊天服务存活。
Maven：D:/apache-maven/apache-maven-3.9.9/bin/mvn.cmd；JDK：D:/JDK17；
Node：D:/AIgongc/node-v24.15.0-win-x64/node.exe。
数据库连接从 src/main/resources/db.properties 本地读取；记录中不复制口令。
本会话已执行 002_reviews_notifications.sql 和 003_student_extensions.sql（过程记录），本轮交接未重新连接数据库核对版本。
新增表：grade_review、notification、profile_request、grade_publication；原有九表不再是完整结构。
新库用 db/schema.sql、db/seed.sql，再跑 003 补公布基线；旧库按 002→003 升级。
tools/reset-db.cmd 已改成三步，但会清空数据，不能把它当升级操作，也不能为验证随意运行。
演示库包含用户实际操作，不假设还是 seed 原样。

## 验证结果与本次核对

- 2026-11-15 20:52 全量集成构建：mvn -o package "-Dgk.integration=true" 通过。
  本轮直接重读 target/surefire-reports/TEST-*.xml：6 个测试类，共 39 测试，失败 0、错误 0、跳过 0。
  分布：看板 3、复核集成 5、复核服务 2、课程设置 4、成绩单 12、学生增量集成 13。
  集成测试使用事务回滚；浏览器提交/审批场景使用拦截响应，不应改真实学生资料和成绩。
- 最终 CSS/导航/登录回退后执行 mvn -o package -DskipTests 成功。
  本轮核对 target/grade-keeper.war 最后修改时间为 2026-11-15 21:21:01；Java 测试报告仍为 20:52，未声称 CSS 之后又跑过 Java 测试。
- 本轮逐个 SHA256 比较 src/main/webapp 与 target/grade-keeper：18 文件一致，无缺失或差异。
- target/browser-review/full-panels/results.json 与 edge-results.json 的 errors 均为空。
  全站检查覆盖 13 个角色页面组合、320/390/768/1440/1920 宽度；额外检查空态、失败态、1000/1001 等断点。
  这两份结果早于登录回退；登录回退另做四种宽度的几何对比，见当时过程记录及 login-restored.png，不将旧截图误当最新登录外观。
- 学生功能证据：target/browser-review/student-extension-results.json。
  班级聚合证据：target/browser-review/class-overview-results.json。
- Git 当前可读：分支 main，HEAD f1fb1cf（docs(pm): 补测 9 项全部通过，三条待补测清零）。
  git status --short 报 fatal: this operation must be run in a work tree；无法可靠列出修改/未跟踪文件。
  未修复 Git 元数据，未做提交或推送；旧记录“已推送/工作区无残留”不能套用于当前全部增量。
- 此次交接只是读取已有测试证据和文件核对，没有重新运行应用写入或重置数据库。

## 遗留问题与非承诺事项

1. S31：成绩单完整历史仍是单次最多 200 条，缺少真正的服务端分页。看板五组摘要不能替代完整历史。
2. S33：降低小数位数后，已有未修改小数仍可能被前后端当前精度校验拦住。
   代码证据：SheetService.validateRows/checkScore 与 app.js 的 localErrors，校验发生在同值比较之前。
   另 CourseDao.latestSettingsOf 仍取教师最近课程口径，新课程继承与独立全局默认模型需统一。
   已公布历史的“显示精度冻结”已修，但不能据此宣称上述录入/默认设置边界已修。
3. 通知当前只取最近 200 条；复核是申请/单次答复，不是多轮会话、撤回或解决状态。
4. 公布历史只有升级时基线及后续正式记录；不具备旧版本恢复或完整过去记录。
5. README、原始 DOCX 和旧记忆中的八页/九表描述尚未整体改版。不要未经授权更新交付原稿。
6. app.js / app.css 有历史叠加样式；后续局部定位并验证，避免大范围覆盖。
7. target 下证据是本地构建产物，clean 后会丢失；当前不要清理。
   备份包括 target/*-backup，以及 target/full-panel-layout-before.css，最后一项是登录恢复比较基准。

## 新聊天的恢复步骤

1. 读取本文件与 tasks.md 顶部当前状态，确认 checkpoint GK-CJ-2026-R12-20261115。
2. 只读核对源码、target 资源、Git 及服务状态；发现新改动保留并报告，不复位。
3. 简要说明已恢复的项目目标、最新界面要求、遗留边界与不确定状态。
4. 本次 requested mode 是“只恢复并核对”。完成核对后等待用户的新任务，不自动修复 S31/S33、不改登录页、不运行 reset、不提交推送。
5. 接收方核验后再记录 recovered；当前仅 prepared，未声称新聊天已接收。
