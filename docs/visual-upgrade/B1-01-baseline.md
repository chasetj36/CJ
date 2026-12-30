# B1-01｜云端学府开发基线（只读盘点）

基准为 main 的 40bbbba5d419bdaf7c64c75b2c8e5fd8373b4339 加附录所列工作区。单独检出 HEAD 无法还原现状。未核对远端或 8080 部署，不将工作区与运行版本等同。本文只记录现状与建议，未开始 B1-02。

## 1. 设计资产与核对口径

- [A1 学生端](../acceptance/a1-student/README.md) 为真实验收截图，首页、详情、个人信息、申请、首次与日常改密共 6 对 1440/390 PNG。以这些截图和 [A1 三端终验](../acceptance/a1-roles-final/README.md) 为兼容参照。[首页](../acceptance/a1-student/home-real-1440.png) · [手机](../acceptance/a1-student/home-real-390.png)。
- [A2-login.pen](../prototypes/A2-login.pen) 保留三方案，只采用 [ElaNV 云端学府](../prototypes/A2-preview/ElaNV.png)，原画 [2.png](../prototypes/A2-art/2.png)。直接读取 .pen 节点，1920×1080，Logo 52×52 位于 (94,58)，标题与副标题 54/25，右卡 (1264,248) 464×584，内边距 44，圆角 28，白色半透明，背景模糊 24，阴影 y18/blur56/#15366930；输入 376×54。整幅背景，未拆云层。其余 A2 方案与对比图只供参考。
- [A3-courses.pen](../prototypes/A3-courses.pen) 通过 pen.dev Get 只读核对画板与 A5 样式节点。9 教师 + 7 教务 + 6 组件共 22 张 1440×920 原生画板，另有 3 张总览，不重复计页。[教师](../prototypes/A3-A5-preview/LNhIh.png) · [教务](../prototypes/A3-A5-preview/w5jsmj.png) · [组件](../prototypes/A3-A5-preview/qL9G6.png)。以 A3-A5-preview 为准，保留旧 A3-preview。移动端无对应新稿，不能从桌面稿推定手机验收通过。
- 本轮 Node 静态检查通过：15 个 HTML 中 102 处 assets 引用可解析，29 个外部 JS 与 1 个内联块通过 vm.Script 语法解析；选定 A2 与 A3–A5 含总览共 26 个 PNG 头尺寸与画板一致，27 处画板图片引用存在。仅检查链接、尺寸与语法，不代表浏览器视觉或业务测试。当前 src/test 有 7 个 Java 测试文件，文本检出 85 个 @Test。未启动服务、未连接数据库、未跑 Maven 或浏览器，所有运行态结论待复验。

## 2. 原型与实现映射

路径相对 [webapp](../../src/main/webapp/)，表内 HTML、CSS、JS 写文件主名，分别补 .html、assets/css/*.css、assets/js/*.js。除登录页外每行默认叠加 app.css 和 app.js；“公共”指这两个文件，无须重复引入。多页按顺序对应，专用依赖见下一节。画板 ID 可在 [预览目录](../prototypes/A3-A5-preview/) 按 ID.png 定位。验收列是未来检查条件。

端|原型名称 / ID|HTML|CSS|JS|现有业务功能|当前视觉差异|可复用组件|需要修改的部分|修改风险|验收方式
---|---|---|---|---|---|---|---|---|---|---
公共|A2-02 ElaNV|index|app|内联|账号分流、口令显示、演示折叠|校园 SVG、帮助常显|loginForm、eye、err、details|整幅背景、浮卡、帮助入口|高，首次改密|三角色、错密、首次、窄屏
学生|A1 首页 home-real|my-grades|my-grades|my-grades、student-progress|学期、查分、排名|保留 A1 书本横幅|学期筛选、表格|校准色阶|高，错学期|同码两学期、0 分
学生|A1 详情 detail-real|my-grades|my-grades|my-grades|分项、轨迹、复核|A5 只示摘要|详情、版本定位|条目高亮、状态|高，泄漏草稿|待审原分、按通知开旧版本
学生|A1 个人 profile-real|profile|profile|profile|联系方式、字段纠错|专用档案卡|字段入口|间距、反馈|中，重复申请|修改后重载、已有申请直达
学生|A1 事项 affairs-real|affairs|affairs|affairs|通知、复核、纠错|列表详情另有窄屏态|分类、表单|统一状态、空态|高，分页定位|后页申请、失败保留
学生|A1 首次 first-real|account|account|account|强制改密|独立成功态|口令校验|对齐按钮|高，绕过限制|失败重试、成功沿用会话
学生|A1 日常 account-real|account|account|account|改密、离开提示|A5 未画完整校验|表单|错误排布|高，丢输入|断网重试和新口令登录
教师|A3 卡片 DlCSX|courses|courses|公共|学期、搜索、卡片|新增云景横幅|catalog、进度|摘要、图标、班级行|中，长名|三列到单列、切班正确
教师|A3 列表 X7L23|courses|courses|公共|同表切换|稿含多行班级|catalog-switch|列宽和操作区|中，遮挡|切换不丢筛选
教师|A3 看板 z1Kre|dashboard|dashboard|dashboard、dashboard-insights|统计、进度、待办|稿聚焦四指标|指标与任务|横幅及排序|高，统计口径|学期切换，跨期复核仍可见
教师|A3 班级目录 Rr2Ly|classes|classes|公共|班级学生维护|稿只示查看|班级选择、资料窗|双栏、操作层次|高，丢编辑入口|增改、删除受限、转班
教师|A3 成绩录入 oLSGl|workspace|workspace|公共、grade-calculation|录分、暂存、确认|稿五行示例|grade-table、分页|密度及底栏|高，焦点错行|20↔21、0、漏录、409
教师|A3 成员 C93zdj|workspace|workspace|公共|增删、批量加入|稿仅正常班|成员页签|移除按钮、禁用说明|高，归档误改|归档双入口禁用、恢复
教师|A3 事项 mVpvY|affairs|affairs、teacher-affairs|affairs|答复、批准、驳回|稿只示复核|事项分栏|状态及详情|高，误处理|纠错与复核分别提交
教师|A3 账号 WTzhV|account|account|account|改密、账号信息|顶栏头像与铃铛不同|账号卡|顶部入口|中，角色提示|账号页和退出均可达
教师|A3 更正 f8gpWx|workspace|workspace|公共、sheet-publications|更正预览、提交|稿单人，实际整班|差异、说明|滚动、前后值|高，误批|多人、仅分项变化、待审只读
教务|A4 工作台 F4A2z|registrar|registrar|registrar-home、registrar|所管课程汇总|云景及四指标|汇总卡|重新排布|高，权限|只计授权开课
教务|A4 课程进度 FXo0U|registrar|registrar|registrar|班级确认、截止|稿浓缩班级明细|课程行、截止窗|展开与次操作|高，漏考试入口|设置截止、进入考试
教务|A4 归档 yuCK7|registrar|registrar|registrar-archive、registrar|归档、解除、日志|稿仅未归档|未确认班提示|锁定与恢复态|高，误归档|半确认禁用、解除需原因
教务|A4 更正审批 FyMx1|registrar|registrar、registrar-approval|registrar-approval、registrar|审差异、批准、驳回|稿单行|审批详情|对照表、意见|高，重复写|双会话、驳回必填
教务|A4 历史 d15Ul|registrar|registrar、registrar-approval|registrar-approval、registrar|审批记录|稿示已批准|历史列表|只读态|高，重提|批准及驳回意见均可查
教务|A4 账号 L1rie|account|account|account|教务改密|与教师共结构|身份提示|复用双栏|中，身份混淆|首次回教务页
教务|A4 考试 bm084|registrar|registrar、registrar-exams|registrar-exams、registrar|核定成绩来源|稿只示补考|核定窗|来源和确认层|高，错误结果|缺缓补重、查原记录
共享|A5 视觉规范 heGhd|三端公共壳|app|公共|控件、状态|尺寸色差见下|变量、按钮|分层令牌|高，全局影响|三端八宽比对
教师|A5 课程管理 iNxXx|courses|courses|公共|新建、续开、编辑|三窗并排为展示|showModal|单窗布局|中，学期冲突|同码跨期、冲突保留
教师/教务|A5 录分设置 cTwYU|courses、registrar|courses、registrar|公共、registrar|单门/全部、截止|批量警告简化|规则及二次确认|风险提示|高，误选全部|降精度、批量范围、截止
教师|A5 确认反馈 u8nBbW|courses、workspace|courses、workspace|公共|删除限制、冲突恢复|稿仅单条冲突|弹窗、清单|危险色与列表|高，误删或丢分|受限删除、0 与清空
三端|A5 一致性 q5xeK|my-grades、workspace、registrar|my-grades、workspace、registrar-approval|my-grades、公共、registrar-approval|同一更正三方展示|并排仅作比较|状态标签|统一术语|高，越权|待审学生仅原成绩
公共/学生|A5 通用反馈 PvUmm|index、affairs、profile|app、affairs、profile|内联、affairs、profile|帮助、复核、纠错|常显帮助与弹窗不同|现有说明、申请表|帮助层、字段区|高，校验遗漏|关闭回焦、重复申请、失败重试

## 3. 公共样式与结构决策（建议值，未落地）

以 [app.css](../../src/main/webapp/assets/css/app.css) :root、.btn、.input、.modal、.grade-table .input 及 A5 实际节点为据。A5 未规定的部分保留 A1 或实测画板值，不设伪统一规格。

项目|现有 → 参考稿（px）|处理建议
---|---|---
主色|--brand #104FE8、--brand-soft #EAF1FF|复用，--brand-600 #0A41C9 继续作悬停
侧栏 / 标题 / 正文|--navy #14265C、--text #172749 → #152858|合并色值，语义别名仍分开；新增 --heading
辅助|--text-2 #536580、--muted #61728D → #586F8F|同语义归并，留弱化和禁用层级
页面 / 白卡 / 线|--bg #F2F6FC → #F1F5FC，--card #FFFFFF，--line #E4EAF4 → #E5ECF6|白卡复用，分隔线与 --line-2 分开
状态|--green-fg #1B7A3D → #007C66，--amber-fg #8A5C0B → #A56300，--red #D93A3A → #C63543|拟加 --success、--warning、--danger 映射旧名；保留浅底，实测对比度，配文字
字体|--font 微软雅黑/苹方等；稿 Noto Sans SC；A5 标题 30/20、正文 16、提示 14，实例多用 15|保留系统回退，不依赖在线字体；新增 --type-page/section/body/hint。A1 页标题 28/≤720 为 22，未确认替换前沿用
卡片|--radius 16 → 14；--shadow 0 1px 2px rgba(20,39,80,.05)|稿普通白卡无明显投影，沿用极弱阴影；新增 --radius-card，登录浮卡另设
布局|--sidebar-w 232，稿顶栏 66，内容起点 x264/y94，即左右 32、顶栏下 28；三列卡宽 372、间距 14，其他双栏 20–22|复用侧栏，新增 --page-gutter、--gap-grid、--gap-panel，窄屏单列
按钮和表单|公共 36 高、圆角 --radius-sm 10；A5 按钮 42/9、输入 48/9；A3 工具栏 44，A2 54|新增 --control-action/field/compact，按上下文使用；不替换全局高度
表格|录分框现 30、稿 39；稿录分行距 61，审批行距 65，多班课程列表行距 162|按内容最小高度 --row-min，禁止所有表格写死行高；保留表头排序、长名换行、局部滚动
标签|稿 28 高、圆角 7、14 字、横向 12，课程卡紧凑版 25 高 13 字|新增 --badge-height，语义色区分待确认、审批中和更正中
弹窗|现 400 宽/14 圆角/90vh；A5 标准 438 宽/22 圆角/28 内距，A3/A4 对照宽 690|新增 --dialog-width/wide/radius，保留内容滚动、Esc、回焦、防重复提交，三窗横排仅用于规范展示

## 4. 绑定、差异及保护范围

- [index](../../src/main/webapp/index.html) 的 auth-panel、campus-scene、暂停动效、品牌 logo.svg、口令可见切换、#err 与提交防重均需保留原行为。POST api/session 由服务端决定角色及强制改密，account.js 对接 api/password。帮助弹窗为新呈现，沿用原文。无注册和角色选择。登录背景资源只在 docs，尚未纳入 WAR。
- [app.js](../../src/main/webapp/assets/js/app.js) mountShell、data-role/data-nav、api/me、侧栏角色菜单及账号快捷入口可复用。当前顶栏账号头像链接 account.html；教师稿改铃铛属于新增快捷入口，可接 updateUnread 和 affairs.html，保留侧栏角标、底部账号、手机菜单提示。A4 没有该铃铛，教务审批计数单独处理。稿示删除受限时“前往课程工作台”的按钮，未找到对应同名入口，后续确认跳转条件。原型的示例人数、条数和百分比不作为业务数据，需从实际课程范围计算。静态稿未定义整行点击行为，不默认新增接口。
- 项目 [api.js](../../src/main/webapp/assets/js/api.js) 统一 api/ 前缀及 GET/POST/PUT/DELETE。以 src/main/java/com/chasetj36/gradekeeper/servlet 的 @WebServlet 路由为准。dashboard[/insights] 统计，classes、students 管档案，courses 管开课与成员，sheets 管版本、暂存与公布，registrar 管审批、截止、归档及考试。保留 courseId、班级、sheetId、版本与学期关联，避免用课程代码代替开课 ID。
- my/grades、my/leaderboard、my/publications 由学生本人权限限制；reviews、notifications、profile-requests、profile[/contacts] 对应申请、通知和档案。沿用 publication 目标、申请分页及旧通知回退。保留 communication.html / communication.js、profile-requests.html / profile-requests.js 历史路径。profile.html 引入 mock.js 和 api.js，联调需确认走真实接口。
- 复用 academic-term.js、grade-exams.js。工作台保留 grade-calculation、grade-scheme、grade-trial、grade-import、csv-download、sheet-publications、grade-analysis 的 JS，含分项方案、导入预览、差异导出、录分精度、班内排名开关、考试、公布轨迹、跨页键盘、冲突清单及草稿保护。原型五行示例不调整业务分页。看板保留教学关注、近期操作和复核，归档后不得恢复写操作。
- 独立报告 grade-report、class-grade-report、grade-analysis-report 使用各自同名 HTML/JS 和 grade-report.css，分析再加 grade-analysis-report.css。保留总评/明细、各学期、跨班、分析、打印前状态核对与 A4 打印分页，公共导航样式不得侵入打印。
- 公共 showModal/closeModal、toast 与 workspace 原生 dialog 并存，避免覆盖原生隐藏及焦点行为。保留角色壳初始化、加载状态、catalogMessage、空班、空搜索、待暂存、网络错误、401/403/409、重试、申请草稿、归档原因。页面专用 CSS 叠加公共规则，优先按容器限定。app.css 已有 1349/1210/1100/1050/1000/960/820/800/760/720/620/600/560 等断点、740 高度与 reduced-motion 分支；不得只改桌面。

## 5. 验收证据与运行方式

历史证据索引（全部为本轮之前）。[S 学生](../acceptance/a1-student/README.md) 和 [R 教务](../acceptance/a1-registrar/README.md) 报告均记 85 项通过。[V 三端终验](../acceptance/a1-roles-final/README.md) 记 17 入口 × 8 宽度共 136 组，早期 [视觉抽查](../acceptance/a1-roles/README.md) 的字号例外以终验为后续依据。[D 交付](../acceptance/delivery-round4.md)、[B 业务回归](../acceptance/business-20261216/README.md) 的 84 项属于早期构建，不能与 85 相加或替代当前工作区测试。

流程|此前证据与局限|本轮运行态
---|---|---
三端登录与分流|D、V，含三种导航|待验证
首次修改口令|S、R 含失败重试；教师首次单独复核|待验证
课程管理|[完整度一](../acceptance/completeness-round1.md) 建课；续开、删除另验|待验证
班级管理|完整度一加入测试班，CourseMembershipIntegrationTest；班级增删改页面另验|待验证
录分|[键盘分页](../acceptance/workspace-keyboard-pagination.md)、[补录](../acceptance/practicality-fill-completion.md)、[冲突恢复](../acceptance/completeness-round2.md)|待验证
成绩计算|SheetServiceTest、CourseSettingsTest 为测试入口；[任务表](../pm/tasks.md) 分项试算与精度，旧快照另验|待验证
确认与公布|B、完整度一，0 分与草稿隔离|待验证
更正与审批|R、[并发及回滚](../acceptance/difficulty-overall-acceptance.md)|待验证
学生查分|S、B 首次与更正结果|待验证
成绩复核|S 申请待处理、CommunicationIntegrationTest；教师答复另验|待验证
考试核定|R 补考来源；其余状态另验|待验证
归档与恢复|R、[完整度三](../acceptance/completeness-round3.md)|待验证
通知与申请|S、[通知直达](../acceptance/correction-notification.md)|待验证
个人信息和账号|S、R 联系方式、纠错、口令|待验证
报告与导出|任务表 E-35、教师 PDF 与 CSV 记录；样本和打印需复验|待验证

[运行说明](../../README.md)：JDK 17、Maven 3.8+、MySQL 8.4 utf8mb4、独立 Tomcat 9。后续在包含未跟踪源码的副本、独立 user.home、专用凭据和空测试库下按 db/schema.sql → db/seed.sql 初始化；存量升级另用副本逐版本处理。常规 mvn test，全量按 README 启用 -Dgk.integration=true 并通过 argLine 指定隔离 user.home，package 后部署 grade-keeper.war 到独立 CATALINA_BASE，空闲端口 /grade-keeper/ 登录。核对 Surefire 的跳过数与连接目标。未确认当前独立库和配置隔离，故本轮只做静态核对，不接触本机默认库。

## 6. 后续顺序与准入

1. B1 公共基础。先保留 A1 对照截图、字体和密度基准，按色值别名、文字、间距、按钮、控件、反馈、弹窗、导航分批验证；每次对照 1440/1280/1080/900/768/480/390/320，键盘焦点、遮挡、整页溢出和长文案。优先解决 28/22 与 30 的适用范围、密集控件例外。
2. B2 登录。背景、帮助入口与自适应卡片分离验证，保留角色分流、错误反馈和已有动效控制。
3. B3 学生。先 A1 首页与详情，再申请、资料、改密、报告。重点核对未公布隔离和旧通知。
4. B4 教师。先看板和目录，再课程双视图、成员、工作台、申请；最后回归分项、冲突、审批、导出。
5. B5 教务。进度、截止、归档、考试、更正审批与历史，检查权限、并发和重复提交。
6. B6 全系统。三端主线、异常恢复、隔离库全量测试、移动端、打印、重启及视觉截图对照，按候选提交和 WAR 哈希归档。

结论：具备进入 B1-02 的设计和代码定位条件。未建立可复现的干净提交或新 WAR，通过静态核对不构成发布批准。高风险为未跟踪资产遗漏、共享选择器污染、导航权限和表单焦点丢失。本轮无正式改动。

## 附录：开始前工作区差异

git status --porcelain -uall，29 条工作树修改、119 个未跟踪文件，无暂存项。行末为磁盘内容 SHA-256，不是 Git 对象 ID。排除本次新建的本文。不得仅根据 HEAD 覆盖下列文件。

~~~text
 M src/main/java/com/chasetj36/gradekeeper/dao/DashboardInsightsDao.java C1280B48F53D1A369FEAA311094A19BD77DF7FFDFBA079AA4EF80907E2A85EE6
 M src/main/java/com/chasetj36/gradekeeper/dao/MyDao.java 2E283A177AF573F968F386F17D2AD3C4643C60CB1CC161C431592165AC10860C
 M src/main/java/com/chasetj36/gradekeeper/model/MyCourse.java 54EE6CE4C580AE0DA60AA20531F8D8D8D88798E50F504CAD065D3155C11E15A6
 M src/main/java/com/chasetj36/gradekeeper/service/CommunicationService.java 0EF478AE0703FAE47EDF414489F099419CB84F71E1D0F95CCEC2BCC8BB5797DD
 M src/main/java/com/chasetj36/gradekeeper/service/RegistrarService.java 305082569F28B6C53F64756277AD896225B24E6A7472C260C82F973C7099ECCA
 M src/main/java/com/chasetj36/gradekeeper/service/StudentExtensionService.java B499F969958F1A86E6DDDBD886315EEC65BF4C8F7511B115912FC2030BD18D8E
 M src/main/java/com/chasetj36/gradekeeper/servlet/RegistrarServlet.java 82263B050B9585C1EBEBF54F6F24488C111949472AE4986BB8445391E2CC2E0C
 M src/main/webapp/account.html 1CB3AF07C486D45DC29530EC597C5192F0B94F0CA05EFCE5A773D84F010430B7
 M src/main/webapp/affairs.html 89C12ED79AE8AD09FD4E81FDE1C1F379586CD7B6BD7DCC981E6D98C6D0391D26
 M src/main/webapp/assets/css/app.css 446E0CBB6948674313C3FFB8ABA4543D68040345C5414C9E0FC2900E5669F123
 M src/main/webapp/assets/css/profile.css 25877C2298B40B3B78F03C62D60493B9271D28FC5D3B5F7862ED9267B7962D98
 M src/main/webapp/assets/js/affairs.js F0CE138FBAB8B283DEF79154B47CAF0F27522F7081ABA7742F9DF9194531F9DF
 M src/main/webapp/assets/js/app.js 214C349A159A3290C34E1A5FFDD55D8F561A723A72D27C7D869A2BCE857E35E4
 M src/main/webapp/assets/js/communication.js 157AD27E45E5F0408CE1C7495D5281C13E0201D75CFD3BE79F6A51E8B168AAAE
 M src/main/webapp/assets/js/dashboard-insights.js 52AE87812B21A3AFF74E63712CA7B094AEA7C2F611BA31389E3A67F6191F8026
 M src/main/webapp/assets/js/profile.js 602596A02127DA3FAD03A0E8556805C86C47900C7D1FB4C0EE4096C99B19ADF1
 M src/main/webapp/assets/js/registrar.js F8859362CBD8821D44FC06062BFE910990971657282644EE37B4A6321D17A0C5
 M src/main/webapp/classes.html 12B71411515063E2BB6A982E4925AA0977AAE5C4A0647AAB0C68015129A37E57
 M src/main/webapp/courses.html 65628C0D0492EA0D0F52917F2136F858BA3BCC0598ECA253FF468652DAF06CB9
 M src/main/webapp/dashboard.html 2D387B58FD3474332DB69312311A2FD7597580200DC567BF95E0A1AF5CCCDF04
 M src/main/webapp/index.html A0954E0C91D55DEBB7ABCD1E83D3D462867ED24FE49AF983E92C015A57B68166
 M src/main/webapp/my-grades.html D19451C16027B2BD97AA2643E171B65B3CAB2EA570300F99484AA7E6251E225B
 M src/main/webapp/profile.html DF0B084FA12A490C3D80DD16E514D4398D44460C72F33CE268E2DC1D2EC03594
 M src/main/webapp/registrar.html FC8193CA333AADACFE97C51D2D9E23F31468535364CA46E9F45F003ECA330E07
 M src/main/webapp/workspace.html 126E277329CDDDA413DD73C9BF0ADD52E81E0453D8FBCEA2CA0D8F2574357C16
 M src/test/java/com/chasetj36/gradekeeper/dao/DashboardInsightsIntegrationTest.java AEBBA5916312C7AD9A9D4916CAD84E762BE1ADD1621DCAB8E432ECCF061F8070
 M src/test/java/com/chasetj36/gradekeeper/service/CommunicationIntegrationTest.java 27771FFD35483F00D6D88C1D80F3FBA0479CE2E90CA4CEDD35155596D9B4132F
 M src/test/java/com/chasetj36/gradekeeper/service/CourseMembershipIntegrationTest.java 03E06E18D5DC4647D12B52B60F6530AFC4295184563373A78EBFCE77D547E5F4
 M src/test/java/com/chasetj36/gradekeeper/service/StudentExtensionIntegrationTest.java 3A03FADBCB0B9803A0413BD3BDC82BD9B59A6A2C9D9DF0A051193E9038EC27F0
?? docs/acceptance/a1-registrar/README.md 12410F50CEFB954BEBD9A0DE5F99F8388F8E1D0279D286F5F1644EF463D5DF9E
?? docs/acceptance/a1-registrar/SHA256SUMS 55F6CD8DB52482910D61C5D7940E7AD5C0D234908D85D9D13D1742A4EBC2B52B
?? docs/acceptance/a1-registrar/account-1440.png 4C65D0A84844A94ABA656A44A9AE4E7A26681FFE9C5657C4039F718E2AE8DBDF
?? docs/acceptance/a1-registrar/account-390.png 0FD8C39CBECB5B15FE4AA54225A988163EE4070A8CDF0F4A6EAA1DC6D9396A3D
?? docs/acceptance/a1-registrar/archive-1440.png E21426977F5A22E0C8EB94D07F8A609554F152AAE3EB00797FD3321953825863
?? docs/acceptance/a1-registrar/archive-390.png B16A7EA4B4BB6CE6D2B2044FC2CDB69316FCE42290DB4C076DC9CF5DD452473D
?? docs/acceptance/a1-registrar/corrections-1440.png 558CA322215B8A0CCB6DC1478967B3B33AD9F2F2C5E2DA58C214735A85E58E14
?? docs/acceptance/a1-registrar/corrections-390.png 7446E752E37E50EB8AE524DFFEC5BF350DCBE77A1E46A959E93941023A51B3BC
?? docs/acceptance/a1-registrar/courses-1440.png BAF34123E42DA81E632B32F54F4C2AD59E5981F63BFF7B7AC7D6411B190DA9DB
?? docs/acceptance/a1-registrar/courses-390.png 35244D9C09AAAD85B7A92262DD30A0112B3006EE386DD3399912AA556341D2BF
?? docs/acceptance/a1-registrar/exams-1440.png 58ADDE274A2076DF2B1F59BF77A039637D054F31012E5C45B6543CECBC22DD7C
?? docs/acceptance/a1-registrar/exams-390.png 80A2C97F4F4CCCD8F4E0A17243613B7A4ECCE56AB47CB953F1FF24BA0385F544
?? docs/acceptance/a1-registrar/overview-1440.png 4FA214E80EB95AACEDDDA583A86C6169EC7A59789147A217883C1A68B341A09E
?? docs/acceptance/a1-registrar/overview-390.png 8D491FE723CEFEC0AA923635C6659405AF790CDB4A28096FA5C4B33F87568821
?? docs/acceptance/a1-roles-final/README.md 6183E1C3C53F9C4B07D00C38A219C06110EEC0F320A490492C4BC959189A7BF2
?? docs/acceptance/a1-roles-final/SHA256SUMS D88C55C3C82AC98728AACE345AB518E1058C7A34B928D7E35F8BCAB8ABF45E8F
?? docs/acceptance/a1-roles-final/metrics.json EB4F2A6D884B328DDB70D8669A858C0E6612FF1380E55AE50C9247B313E35A87
?? docs/acceptance/a1-roles-final/registrar-account-1440.png 8F0155047CF7CE85133BC2F77F04634DBCFAEF2078C027B4FDA7AED6D00D4272
?? docs/acceptance/a1-roles-final/registrar-account-390.png 0FD8C39CBECB5B15FE4AA54225A988163EE4070A8CDF0F4A6EAA1DC6D9396A3D
?? docs/acceptance/a1-roles-final/registrar-registrar-1440.png 3744FD3FC889708520C079DB99065FCB3CD4D3E25E36D14D031FEC5C6CB1EBD0
?? docs/acceptance/a1-roles-final/registrar-registrar-390.png 8D491FE723CEFEC0AA923635C6659405AF790CDB4A28096FA5C4B33F87568821
?? docs/acceptance/a1-roles-final/student-account-1440.png AC986FC95E7F17C3EED6F3E65DBE529B6763C0548B938D09BC09883C3A887663
?? docs/acceptance/a1-roles-final/student-account-390.png 1DE2756E813F959BA8142F3E391124C8729442110CBC0E9757096116B6944C9C
?? docs/acceptance/a1-roles-final/student-my-grades-1440.png A87CDAB39902D2B4AF309A4E84C468D2EAB475B33AF8751A1720B4F43491E1BE
?? docs/acceptance/a1-roles-final/student-my-grades-390.png E21962EB19FF187A8CE4027C9BB50AA0429394A5F1A02E7FB067E478A23A3D39
?? docs/acceptance/a1-roles-final/teacher-account-1440.png 7B0AA36B91D461FAD3BA51A91F5163E194AEDB975FDB79C67A8AB18B2D56ED2B
?? docs/acceptance/a1-roles-final/teacher-account-390.png 9075822910DDC26A93DD5C791860EC7A60CF9120356538AB6F684AC42B292201
?? docs/acceptance/a1-roles-final/teacher-dashboard-1440.png A07B5337C774506D58F785D846CDB9615BEC2C7577D7F9ACB8681F7425AB2548
?? docs/acceptance/a1-roles-final/teacher-dashboard-390.png AF0E60A2A9FF7DA2558BCEFFDED95489D7C0227400B25DDE3CA21CE0556318A4
?? docs/acceptance/a1-roles/README.md CB3E4F80F53CFF4A9C305A3D93F3770EA2A45ECB97A47ED73210B02C92420D20
?? docs/acceptance/a1-roles/metrics.json 72787A8308869F5BB938B179BC288FC136E20C75AD049AA725897AB5CCB875EC
?? docs/acceptance/a1-roles/navigation.json 6C09B3F072C87FC08DF753893A5708741D38C685F5124C6D5CA8E5C6B10EB83B
?? docs/acceptance/a1-roles/registrar-account-1440.png 4C65D0A84844A94ABA656A44A9AE4E7A26681FFE9C5657C4039F718E2AE8DBDF
?? docs/acceptance/a1-roles/registrar-account-390.png 0FD8C39CBECB5B15FE4AA54225A988163EE4070A8CDF0F4A6EAA1DC6D9396A3D
?? docs/acceptance/a1-roles/registrar-registrar-1440.png 3744FD3FC889708520C079DB99065FCB3CD4D3E25E36D14D031FEC5C6CB1EBD0
?? docs/acceptance/a1-roles/registrar-registrar-390.png 8D491FE723CEFEC0AA923635C6659405AF790CDB4A28096FA5C4B33F87568821
?? docs/acceptance/a1-roles/student-account-1440.png AC986FC95E7F17C3EED6F3E65DBE529B6763C0548B938D09BC09883C3A887663
?? docs/acceptance/a1-roles/student-account-390.png 1DE2756E813F959BA8142F3E391124C8729442110CBC0E9757096116B6944C9C
?? docs/acceptance/a1-roles/student-my-grades-1440.png A87CDAB39902D2B4AF309A4E84C468D2EAB475B33AF8751A1720B4F43491E1BE
?? docs/acceptance/a1-roles/student-my-grades-390.png E21962EB19FF187A8CE4027C9BB50AA0429394A5F1A02E7FB067E478A23A3D39
?? docs/acceptance/a1-roles/teacher-account-1440.png DA522032DE9360F586A3D144FD5F4C9BC6EBF6EE2E61E693AE88F78EA8FC88FD
?? docs/acceptance/a1-roles/teacher-account-390.png 69D679B13B4F20101A2B5759B48E20FE47BF412FDB956E2C803F6A7C85DCFDA5
?? docs/acceptance/a1-roles/teacher-dashboard-1440.png D7640CA0BFDE8E02EC9F81111F7CCCDBEBB57F6C99B86377ACAEDCEBFEC09135
?? docs/acceptance/a1-roles/teacher-dashboard-390.png 4785D9A4957B10B1C38F8C457F741AD6C476BFE6B40EF8C39DAD6DC9CD886AF0
?? docs/acceptance/a1-student/README.md D4DCC34A59BD19223003243539D048466B99EA17958EB70A95FDC36DA8F0E86A
?? docs/acceptance/a1-student/account-real-1440.png F60BCF1741BA5EADCD5F9EB2D1372A6FB388107060D0EC0DB8618908E2FF36D2
?? docs/acceptance/a1-student/account-real-390.png E7A0D02875C931244E96868CF7430EFC7A89A7199398851BAF819139D4B721E7
?? docs/acceptance/a1-student/affairs-real-1440.png 6A49E668891E70EBF6902ABECB48B9ED850C57E44E7A2CE9DB24C714A9D23E46
?? docs/acceptance/a1-student/affairs-real-390.png 4AA21635E54C9198111556B65B868E21FE52669F0A916446A2D0B79E85C960CF
?? docs/acceptance/a1-student/detail-real-1440.png CD6CC3FB1B80ACB6E5419E0A89D1E2E667DA32FE72B2AE2ABE6649A2B757AB86
?? docs/acceptance/a1-student/detail-real-390.png 2017CC4D5DDAE00FAFF448720F571FD666525F31ED54D7795607F72EB6EEC1D8
?? docs/acceptance/a1-student/first-real-1440.png 7E01650AD56EABF9F14D3C99AFF545A302F96153A143BF04E573AD59BF5C856B
?? docs/acceptance/a1-student/first-real-390.png F2EB3F6760CBE7DD774DF6A09E346E62190CF414430BA6CA0128C242D68E6361
?? docs/acceptance/a1-student/home-real-1440.png EE473AB0D7D0C0DFF63B1912FAE690DDC91697D7859135CBB70D45908A6327D2
?? docs/acceptance/a1-student/home-real-390.png 380E0CC38DD9A035A53C77FE82ED5F7FE0208A4C5E484072D7102CAE7B134D8B
?? docs/acceptance/a1-student/profile-real-1440.png 859029B0E2664E3EEEB3F3B0B0B0AB5BA2E408F07C6B153F12AC2A1A01539622
?? docs/acceptance/a1-student/profile-real-390.png 65DC89AC7CE54F58266BACFD4FD6CBF203B4E91B9DBC03DE29216D976B98A9B6
?? docs/prototypes/A2-art/1.png 296C34FBBA3DA35C0DB405496C47ED948DAD8CC087EE753EAD427EDA060F53B8
?? docs/prototypes/A2-art/2.png 604849B7435161059CD96FFA9A3DC692083ACCD634B0B5335A8F305641D6CA07
?? docs/prototypes/A2-art/3.png 8C7C5A20447BF28FA13B6766E72963E272DF01A90740503C95D84F8D7FDBE06A
?? docs/prototypes/A2-login.pen 08088C7F984AEA4B891A0BFEC518AAF3FED5023B91810EF7C5E17F7C1467EF99
?? docs/prototypes/A2-preview/A1-home-reference.png EE473AB0D7D0C0DFF63B1912FAE690DDC91697D7859135CBB70D45908A6327D2
?? docs/prototypes/A2-preview/ElaNV.png 8BFB0D02A118551D738CA78382FCF6095F9983835BD9746A9C1F350718091E91
?? docs/prototypes/A2-preview/XLh2v.png 7FEEE7C485963EB9C9024F568AC8EB5AD4D0DE3A853B67BEF104BE5AC4C48C54
?? docs/prototypes/A2-preview/m0gkvp.png F9702CDFF3B3768F267C96BAFD7533B1095418FCA16BD24E0D9D9769B9F1CCC7
?? docs/prototypes/A2-preview/skCpn.png E43EC63C91DC3926A92D0B97ECDA97FADA775174669EC39D46C3FDF7F801CF1D
?? docs/prototypes/A2-preview/xPtPa.png 8FCC186ACC3B09DBD23AE9868F15AFDD4FB7994DD15DCB3A1EDD76B1F17A18B2
?? docs/prototypes/A2-student-comparison.pen 209B7EA8FCE1803083EFEB0F164F7673C588E656D4C7004BDD4EE6BDF0C15EEF
?? docs/prototypes/A3-A5-preview/C93zdj.png 2AC8DC9DD4AC99055789E0BD5D81C89C5EE608327751FD7F0099B1CA19B87E43
?? docs/prototypes/A3-A5-preview/DlCSX.png 73CDBAA7A5C0BB43C32E0BA38B74F0ADDDF03A4168900D09504A31B61FB6F5E9
?? docs/prototypes/A3-A5-preview/F4A2z.png 1A4A6B348A8A28A20F10688616FAF4996F2506C273CCB3C2E1EB3F85258397B3
?? docs/prototypes/A3-A5-preview/FXo0U.png 3A92F2804E459D98BE5F5E8C17B7A5C769B027CB5A895B894E2949DBFE46A876
?? docs/prototypes/A3-A5-preview/FyMx1.png 8C1B3AB6B2F75AE5EEBBA932D2F1341061A057C36A36DD27E49A45D4E9242FD5
?? docs/prototypes/A3-A5-preview/L1rie.png D515B52A9295A883889A8F26D956F12DAC19C30179CD1CB8CC891B20F2843426
?? docs/prototypes/A3-A5-preview/LNhIh.png FB75A07DD29A965BAEA03E50C85F709102D1AE367C4C3040A8FBC100C1E38D49
?? docs/prototypes/A3-A5-preview/PvUmm.png E17516F79FCEC09D1FDCD27EB32E1E888B557E00571B4E0A3CA959EE6D32ED46
?? docs/prototypes/A3-A5-preview/Rr2Ly.png EF23A0CF91680A771D5E64012724F84121F580617C346674D241C99604742E59
?? docs/prototypes/A3-A5-preview/WTzhV.png 71A9DD69021522E15E8893C139285CC227B63502EE70B5C3EE98B1CF3768EC34
?? docs/prototypes/A3-A5-preview/X7L23.png 4DD225382F0386CF2D40514741E537EDC570C001583F5723C1D3D8980B050D82
?? docs/prototypes/A3-A5-preview/bm084.png A2A38D9A6D5F1F2F729E824A63222A776B18050182ADA9D57EA8C921E79C46A1
?? docs/prototypes/A3-A5-preview/cTwYU.png 52C2329D0E41357C936C545E1A9BA917274B30F54A8B3B58CA6B770003052C3D
?? docs/prototypes/A3-A5-preview/d15Ul.png 26F8CACD8B1691ED62E56B559E5076B837068D3B1A41BB953417AB176B9682F2
?? docs/prototypes/A3-A5-preview/f8gpWx.png EABF927C2CA91098BC1311DA76704F01664A6BE6E08B6422F86885AA3360A6B8
?? docs/prototypes/A3-A5-preview/heGhd.png F80176079DC178A424E8B68DACE04A1F4FEAFC9F907D184B48DBCE032A9C529A
?? docs/prototypes/A3-A5-preview/iNxXx.png 7AB26AF18CCD23F6AAA66A9A25E620CA23300CA611A0BE0DDAAA833F18491457
?? docs/prototypes/A3-A5-preview/mVpvY.png 00A1845769532992A99A9958E370B81D39840412247375981FDFB86A21908C41
?? docs/prototypes/A3-A5-preview/oLSGl.png 6977970DE4F53A1D03582ADFD03BCBB929BE6878295201ECD2E741B39C85F87A
?? docs/prototypes/A3-A5-preview/q5xeK.png B1849954EFB7B9F30D8B5D267892F9CB2DFB20F77876D899D99463E57EE2CAD4
?? docs/prototypes/A3-A5-preview/qL9G6.png F38B20BE59F60DAAE28ED441898BEE3FE179DA0FF70769408676035722EE930A
?? docs/prototypes/A3-A5-preview/u8nBbW.png 55D711E8D279DA483800C7AAB157464018E1C5D393E592D5BB12771ACFDF48BC
?? docs/prototypes/A3-A5-preview/w5jsmj.png 2E2C234C24CA9D67C9EB3CA84915C44FFC7EDE383B7D4DF7E1E12383ECDC9DFF
?? docs/prototypes/A3-A5-preview/yuCK7.png 732D92C1660C5F43F33798EBE4AFC03E68DFD96FB9D0DB29D4FC1BB258C4BAA3
?? docs/prototypes/A3-A5-preview/z1Kre.png 9F6EDA06C64C5D96D3BF3ED25B62F3F5B2CC6EE1729BB8DA5C7CDFACC0970904
?? docs/prototypes/A3-courses.pen AFB45B065EA4F12692801C8761EA45C70E3A91A918DE61E754CE3C37794FE0F8
?? docs/prototypes/A3-preview/DlCSX.png 73CDBAA7A5C0BB43C32E0BA38B74F0ADDDF03A4168900D09504A31B61FB6F5E9
?? docs/prototypes/A3-preview/X7L23.png 4DD225382F0386CF2D40514741E537EDC570C001583F5723C1D3D8980B050D82
?? src/main/webapp/assets/campus-small.svg DCBAD96E77192F799453E856DC71E60F8025E9BF3B16DEFD1B91D28428EB3BF1
?? src/main/webapp/assets/campus.svg 298C19980D8FF1BE09DAAE28C77BC64E360BED77F2700BA65E2F333C063A7BA4
?? src/main/webapp/assets/css/account.css D855E390FF212B5C0275A2F615CDED904CEA819B62F4AEC1EF986AC408A389B4
?? src/main/webapp/assets/css/classes.css 7A769A194DDADAD22E118B47C435670793D973DBFBC0DF895D1568FA4DD9B50D
?? src/main/webapp/assets/css/courses.css 4FDC92323F3151A527765E5FEA70A3CD7802BECD2E9F3CE1BCC57CD51F32A73B
?? src/main/webapp/assets/css/dashboard.css 6169AEFFE9B3463EBB50DFE9F86FBF46E897F301988F9C453198C59E43C3A25A
?? src/main/webapp/assets/css/my-grades.css DD24B7AF03B530B8370EC8B2EF3F7BAD38DCCAA10C20D8A9A9FF0C6F4B103C7F
?? src/main/webapp/assets/css/registrar-approval.css 1B0445E6828BF81C1F920D81B5164D1C2840C1D8800B722B0F47D45427FDA4C8
?? src/main/webapp/assets/css/registrar-exams.css 16A60C86B81F8D8458770498C235C38496317AEB14BE8EE8E0AA805DAAD87C82
?? src/main/webapp/assets/css/registrar.css F40FDA812D39D61969052F18DE22ED0334D387C12B015F6CFCE98D570F707633
?? src/main/webapp/assets/css/teacher-affairs.css 8C06F26EF0A4B45FB1E7416C3468BB0E712B3D71CFC48BA399B1DAF8AB9635C5
?? src/main/webapp/assets/css/workspace.css 86319C6BA4C00E62E6ADEDA94C304186FD9B46FB44415B5727F32B772D00FC44
?? src/main/webapp/assets/eye.svg C6A947DD5FEC1F3CDF0E729957552706FAD6EF0F4573532641C6C818004CAD7C
?? src/main/webapp/assets/grade-books.svg 0A8661934E3BD4B502DAAF555C0B5FAA549DA8707FA5A1A2A6CC58426429A12D
?? src/main/webapp/assets/js/account.js 2D1D668CC83528F1CC3A15EF3BAF3DEC87A5060BA79C3290EE953E0726F0BEF9
?? src/main/webapp/assets/js/dashboard.js 41021AF21B2808F35792E2F4535A04129853A02626369B6E62E999B592013A4C
?? src/main/webapp/assets/js/my-grades.js 737FE5B6C12C14FF42751EBB74DF2C182037FAE594A4DCE43979A9D91A502065
?? src/main/webapp/assets/js/registrar-approval.js 42D5FD14C47EA4C921599DABCD206C07DB006E4F8FBAA7DFDD5A13F028DF914F
?? src/main/webapp/assets/js/registrar-archive.js 517DD6A9112204A5C9A38F900BFF7514A1B05B6FFFB806D3BF378C0694B0AF99
?? src/main/webapp/assets/js/registrar-exams.js 51F35B4E9D9CDA41EDA2B434BD99615808DE78559AFC7A93FDBB11D84B1425C9
?? src/main/webapp/assets/js/registrar-home.js BEB664F1B4F219E2AA4473585988EE5AC8623B810713238E0E8E72142E5E9A9C
?? src/main/webapp/assets/logo.svg 585291A11DA100F2D3539BAC86184CF19D2504E1F39CAF1ED1162DD344BF2D6D
?? src/main/webapp/assets/profile-campus.svg D8EC29F8642E5578DA3B223970420CC14CD8CCFEB664AD3825172B03ECC0365B
~~~
