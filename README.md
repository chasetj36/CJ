# 绩枢（GradeKeeper）

面向课程场景的成绩管理系统，包含教师端、学生端和教务工作台。

JavaWeb 应用开发课程作业。成都东软学院 软件工程专业 软工 2501 班 唐俊（24068240234）。

## 它解决什么问题

课程成绩最容易出错的地方不是算分，而是"什么时候算数"。

教师按班级维护学生目录，把学生加入课程，按班分组建成绩单，逐条录分后先暂存；
复核无误才最终确认，确认的那一刻分数冻结、对学生公布；
学生登录后只看得到已确认的分数；
需要更正时教师先解锁退回草稿。教务管理的课程需提交更正审批，批准后重新公布。
每一次确认、解锁、改分都写进变更历史，学生可以查到自己分数变化的原因。

## 当前版本（2026-11-30）

当前本地演示配置为5位教师、15位学生、8门课程；每位教师负责1—2科。学生默认进入“我的课程与成绩”，可查看各科成绩总览；师生通过“通知与申请”集中处理通知、成绩复核和资料纠错。学生可维护本人的电话和邮箱，实际变更后按教师去重发送站内提醒。

教师可在「我的课程」按学期筛选、新建开课和补填历史课程学期。同一课程代码可以跨学期使用，每次开课分别维护成员和成绩。点课程旁的「续开」可沿用代码和课程名称，确认学期后直接进入新工作台。升级后原有课程显示「未归学期」，教师可在「编辑」中补填。

学生可按学期查看并导出本人已公布的成绩 PDF，也可导出全部学期。 单科详情可查看本次公布的平时分、期末分及各自权重，更正期间显示上一次公布结果。教师可全选或自选本课程已确认班级，合并导出标有学期的 PDF，也可以通过班级 CSV 模板预览并批量暂存成绩。 在「课程工作台 → 批量导入」可下载总评或分项 CSV 模板，分项导入自动按每行权重计算总评，权重留空时使用课程默认比例。预览确认后同时暂存分项、总评和使用的权重。

教师可在「课程工作台 → 成绩分析」查看单班或汇总已确认班级的平均分、及格率、最高分、最低分及分数分布。及格率使用课程当前及格线，分布按满分的比例分段。有两个及以上可统计班级时，「班级对比」并排显示各班人数、平均分、及格人数和及格率，并按实际学生汇总。点击「导出分析 PDF」可预览单班或全部可统计班级的报告，打印前会重新核对成绩确认状态。

教师可在「课程工作台 → 分项设置」设置 2 到 8 个分项，例如平时、实验和期末，权重合计 100%。试算与分项 CSV 模板使用课程当前方案，公布时留存各分项名称、分数和权重。

教师可在可编辑的班级成绩单点「分项试算」。平时和期末默认按 40% 与 60% 计算，比例可调整。试算结果可带入录分框，默认填补空白总评，勾选后可替换已有总评。点「带入录分框」后，暂存或最终确认会同时保存分项、总评和本次使用的权重。调整的权重随分项提交保存为本课程默认值。已确认成绩单可从「分项明细」查看。手工改动总评时，变更历史保留原有分项的计算依据。教师可从「公布记录」按版本查看当时公布的总评、分项、权重和说明。学号与姓名来自现有学生档案。点「选作对比版本」后切换另一版本，可查看成绩、权重和名单的差异。 有差异时可点「导出差异 CSV」，下载两个公布版本的总评、分项、权重和名单变化。

成绩变更历史支持完整分页。新课程使用 100 分、1 位小数、及格线 60 的默认录分口径。课程调低精度后，未改动的旧分保留原值。

本轮完整构建 82 项 Java 测试通过，覆盖成绩公布快照、分项成绩持久化、跨学期开课及现有功能。详见 [任务登记册](docs/pm/tasks.md)。

教务人员可在教务工作台按授权课程查看录分进度、设置首次录分截止时间，审核教师提交的成绩更正，并对已全部确认的课程归档。教师可登记缺考、缓考、补考和重修，教务选择来源并核定最终结果，各次原始记录继续保留。学生成绩和师生 PDF 显示教务确认的结果及来源。

## 功能一览

| 页面 | 角色 | 内容 |
|---|---|---|
| `index.html` | 公共 | 用登录名与口令登录，按角色分流；按账号标记决定是否须改密 |
| `registrar.html` | 教务 | 查看授权课程进度、设置录分时间、处理更正审批和考试结果、归档课程 |
| `dashboard.html` | 教师 | 按学期查看课程与班级进度和录分待办，跨学期查看复核待办与近期操作 |
| `courses.html` | 教师 | 按学期筛选，以及新建、续开、编辑和删除本人开课 |
| `workspace.html` | 教师 | 课程成员、分组、录分、分项成绩、确认、解锁、历史、成绩分析及 PDF 导出 |
| `classes.html` | 教师 | 班级与学生目录，班级增删改、学生增删改 |
| `profile.html` | 学生 | 基本档案、性别、本人电话和邮箱维护 |
| `affairs.html` | 教师 / 学生 | 站内通知、成绩复核、资料纠错；学生申请使用对话框 |
| `account.html` | 公共 | 账号设置与改密 |
| `my-grades.html` | 学生 | 按学期查看本人课程与已公布成绩 |

权限边界有三条：教师的课程只归本人，访问他人课程一律 403；学生默认查看自己的已公布分数和班内名次；教师按班开放实名成绩榜后，同课程同班分组且已有公布成绩的学生可查看该榜；
未确认的分数在学生侧不可见。账号存在强制改密标记时仍会拦截；当前演示学生及未来新增学生可直接进入成绩首页。

`communication.html`、`profile-requests.html`保留为兼容旧地址，统一跳转到“通知与申请”的对应分类。

## 技术栈

- 前端：原生 HTML + CSS + JavaScript，无框架。
  `assets/js/api.js` 封装请求与统一错误，`assets/js/app.js` 承载各页交互
- 后端：Servlet 4.0（注解式 `@WebServlet`，无 web.xml）+ HikariCP + Gson
- 数据库：MySQL 8.4，字符集 utf8mb4
- 构建与运行：Maven 打 war，JDK 17，Tomcat 9
- 口令存储：PBKDF2-HMAC-SHA256，31 万轮迭代。正式账号一人一盐；
  种子数据为了便于本地初始化共用同一盐，仅限演示

## 目录结构

```
CJ/
├─ pom.xml                      Maven 配置，finalName 为 grade-keeper
├─ README.md                    本文件
├─ CONTRIBUTING.md              提交信息格式与提交粒度
├─ db/
│  ├─ schema.sql                建库建表（先删后建，仅供开发）
│  └─ seed.sql                  演示种子数据，含三处与原型的有意差异说明
├─ src/main/
│  ├─ java/com/chasetj36/gradekeeper/
│  │  ├─ common/                统一响应、异常、JSON、口令与 Web 工具
│  │  ├─ dao/                   JDBC 访问，SQL 集中在此
│  │  ├─ db/                    连接池与驱动加载
│  │  ├─ filter/                字符集与登录拦截
│  │  ├─ model/                 请求体与行数据
│  │  ├─ service/               业务规则与事务边界
│  │  └─ servlet/               接口入口，BaseServlet 收公共解析
│  ├─ resources/db.properties   数据库连接与连接池参数
│  └─ webapp/                   13个HTML文件 + assets（css / js）
├─ tools/                       开发期脚本，见下文
├─ docs/pm/                     项目管理记录：章程、任务、风险决策、交接
└─ 原型图片/                     32 张界面原型，1440×900 画布
```

## 本地运行

### 1. 准备环境

| 组件 | 版本 | 说明 |
|---|---|---|
| JDK | 17 | `JAVA_HOME` 指向它 |
| Maven | 3.8+ | 用 `mvn -o` 可离线构建 |
| MySQL | 8.4 | 驱动 8.1.0 起支持 `caching_sha2_password` |
| Tomcat | 9.x | 需要 `javax.servlet`，不要用 Tomcat 10 |

### 2. 建库与种子数据

```
mysql -u root -p < db/schema.sql
mysql -u root -p < db/seed.sql
```

建出来的库名是 `grade_keeper`。种子态为 4 个班、15 名学生、17 个账号、4 门课、
11 条成员记录、3 张成绩单、11 条分数、9 条变更记录。
演示账号的初始口令写在 `db/seed.sql` 顶部注释里；学生可直接进入成绩首页。种子数据与当前本地演示配置不同，完整授课分配见 [授课说明](docs/teaching-allocation.md)。

已有数据库只执行所需增量升级，**不要运行上述初始化命令**。升级脚本位于`db/migrations/`；本次个人资料扩展可使用`tools/UpgradeProfileContacts.java --apply`对应的幂等升级流程，详见 [个人资料说明](docs/profile-contacts.md)。

部署班内名次与成绩榜版本前，已有库运行一次 `db/migrations/005_grade_leaderboard.sql`。该迁移只新增一个默认关闭的班级榜单开关。

部署学年学期版本前，已有库运行一次 `db/migrations/006_academic_terms.sql`。该迁移增加课程学期，将课程代码的唯一范围调整为同一学期，原课程 ID 和关联记录保留。已有库升级后可在教师端编辑课程并补填学期。

部署分项成绩版本前，已有库运行一次 `db/migrations/007_grade_components.sql`，添加课程默认权重和可空的分项快照。旧成绩沿用原总评。

已有库升级到自定义分项版本时运行 `db/migrations/008_component_schemes.sql`。分项方案和自定义分项快照使用新增的可空字段，已有两项方案和成绩继续可用。

已有库部署教务与考试记录时，依次应用 `db/migrations/009_registrar_workflow.sql` 与 `db/migrations/010_exam_assessments.sql`。本地教务演示账号资料保存于 `登录资料/教务登录账号.md`。

### 3. 配置数据库连接

在运行 Java 的用户目录下创建 `.gradekeeper/db.properties`（Windows 为 `%USERPROFILE%\.gradekeeper\db.properties`）。按需填写 `db.url`、`db.username` 和 `db.password`，文件里的同名配置会覆盖项目默认值。Maven 集成测试与 Tomcat 都读取各自运行用户的这份配置。修改后重新加载应用以重建连接池。
该文件当前保存明文口令，仅适用于本地开发；若要长期使用，应改为读环境变量。

### 4. 构建与部署

```
mvn package -DskipTests
```

依赖已在本地仓库时加 `-o` 走离线构建，更快也不会因为连不上镜像而失败。

打包产物是 `target/grade-keeper/`（展开的应用目录）与 `target/grade-keeper.war`。

推荐用上下文描述符把站点直接挂到构建产物上，改 Java 后重载即可、不必重新部署。
新建 Tomcat 的 `conf/Catalina/localhost/grade-keeper.xml`：

```xml
<Context docBase="D:/XueXi/javaweb/CJ/target/grade-keeper" reloadable="true" />
```

也可以把 war 丢进 `webapps/`，代价是每次改动都要重新部署并可能丢会话。

中文乱码的坑：Tomcat 9 + JDK 17 在中文 Windows 下，`DefaultServlet` 会用系统默认编码
（GBK）读取 UTF-8 的静态文件，出现整页乱码。把 `tools/tomcat-setenv.bat` 复制到
Tomcat 的 `bin/` 下、改名为 `setenv.bat` 即可，它只加了两条 `-Dfile.encoding` 参数。

### 5. 打开

```
http://127.0.0.1:8080/grade-keeper/
```

不要双击 `index.html` 用 `file://` 打开：浏览器的同源策略会拦掉所有 `fetch`，
表现和"服务没起"一模一样。

## 开发期的几个脚本

`tools/`包含Windows运行脚本和Java维护工具。路径按本机工作区配置，换机器需调整；维护工具按各文件说明编译运行，带`--apply`的工具才执行数据修改。`reset-db.cmd`会重置数据，日常构建和升级不运行。

| 脚本 | 用途 |
|---|---|
| `open-app.cmd` | 探测 8080，没起就拉起 Tomcat 并等就绪，然后用浏览器打开 |
| `sync-web.cmd` | 只把 html / css / js 同步到 `target/grade-keeper`，不用重新打包、不丢会话 |
| `reset-db.cmd` | 重跑 schema 与 seed，把库恢复到与原型截图一致的状态 |
| `dev-watch.ps1` | 常驻监听页面文件，保存即同步，等价于自动版的 sync-web |
| `tomcat-setenv.bat` | 修中文乱码，复制到 Tomcat 的 `bin/` 下改名为 `setenv.bat` |

改前端的节奏：编辑源码 → `sync-web.cmd` → 刷新浏览器。
改后端的节奏：`mvn -o package -DskipTests` → 等 Tomcat 重载（15—20 秒）。

## 接口一览

统一挂在 `/grade-keeper/api/` 下，返回 `{success, data, code, message}` 结构，
未登录 401，越权 403，业务冲突用 409 并带错误码。

| 路径 | 方法 | 说明 |
|---|---|---|
| `/api/ping` | GET | 连通性探测 |
| `/api/session` | POST / DELETE | 登录、退出 |
| `/api/me` | GET | 当前用户与强制改密标记 |
| `/api/password` | PUT | 修改口令 |
| `/api/profile` | GET | 本人基本档案及联系方式 |
| `/api/profile/contacts` | PUT | 修改本人联系方式，按当前任课教师去重通知 |
| `/api/classes` | GET / POST | 班级列表（含每班人数）、新建班级 |
| `/api/classes/{id}` | PUT / DELETE | 改名、删除，删除带三重引用门槛 |
| `/api/classes/{id}/students` | GET / POST | 班内学生、在该班添加学生并同事务建账号 |
| `/api/students` | GET | 在共享学生目录里按学号或姓名搜人 |
| `/api/students/{id}` | GET / PUT / DELETE | 教师读取最新资料、修改档案（含性别）、删除学生 |
| `/api/courses` | GET / POST | 我的课程、新建课程 |
| `/api/courses/settings` | PUT | 批量设置录分口径：上限、小数位、及格线 |
| `/api/courses/{id}` | GET / PUT / DELETE | 工作台数据（成员与各组分数）、改名、删除 |
| `/api/courses/{id}/members` | POST | 加入成员，批量 `classIds` 与单个 `studentId` 二选一 |
| `/api/courses/{id}/members/{studentId}` | DELETE | 移出成员 |
| `/api/courses/{id}/sheets` | POST | 为某个分组建立成绩单 |
| `/api/sheets/{id}` | PUT | 暂存，带版本号 |
| `/api/sheets/{id}/confirm` | POST | 最终确认，之后整张单只读 |
| `/api/sheets/{id}/unlock` | POST | 解锁退回草稿 |
| `/api/sheets/{id}/history` | GET | 变更历史，最新在前。分页传 `limit`，后续页带上返回的 `nextBefore` 作为 `before` |
| `/api/my/grades` | GET | 学生查看自己的已公布分数和班内名次 |
| `/api/dashboard` | GET | 教师看板，可带 `courseId` 只统计一门 |

成绩单本身没有独立的读接口：工作台的数据由 `GET /api/courses/{id}` 一次返回，
包含课程信息、按加入时班级分组的成员与分数。读写分开是为了让写接口的权限、
事务与错误码集中在一处。

`/api/courses/settings` 是固定段，路由时优先于 `/api/courses/{id}`，不会被当成 id 解析。

## 数据模型的几条硬约束

这些是需求里定死、代码里逐条守住的规则，改表或改接口时容易被忽略：

- 课程级统计与班级级统计同源同口径，课程的数字由各班级行相加得出，不另算一遍
- 加入成员时把学生当时所在班级写入 `course_member.class_snapshot_id`，
  学生日后转班仍留在原分组，历史成绩单的分组不会跟着变
- 同一课程同一学生唯一（`uk_member`），重复加入按班计数记为"跳过"，不整笔拒绝
- `grade.score` 允许 NULL，NULL 表示未录入，与 0 分是两件事；
  判断"有没有成绩"要看 `score` 或 `published_score` 是否非空
- 成绩单带版本号，暂存时版本不符返回 409，防两人同时录分互相覆盖
- 确认后写 `published_score` 冻结公布分；解锁退回草稿但保留确认人与确认时间
- `change_log` 只增不改不删，确认与解锁这类整单级记录的 `target_student_id` 为空
- 不及格按课程自己的 `pass_score` 判定，不写死 60
- 删除班级或课程前用 `NOT EXISTS` 逐项检查引用，被引用时返回 409 并说明引用类型与条数

## 已知取舍

`db/seed.sql` 顶部列了三条与原型图的有意差异（某门课缺一张单、某张单的班号、
一位教师的任课归属），都是为了少造无关数据而保留的，改种子前先看那一段。

界面上另有两处按数据模型退让：原型里学生姓名后标注转入前的原班级，但 `student` 表
只存当前班级、不留转班历史，故只显示当前班级；看板的课程图标在原型里按课程类型给图形，
`course` 表没有类型字段，改用课程代码前两位。

## 文档

| 位置 | 内容 |
|---|---|
| `唐俊+轻量需求说明（学生练习）.docx` | 业务规则 BR01—BR20、角色与权限 |
| `唐俊+用户故事清单（学生练习）.docx` | 33 条用户故事与验收标准 |
| `唐俊+产品待办列表（学生练习）.docx` | 优先级与迭代安排 |
| `原型图片/` | 32 张界面原型，1440×900 画布，与视口 1:1 |
| `docs/pm/` | 项目章程、任务状态、风险与决策、交接记录 |
| `CONTRIBUTING.md` | 提交信息格式与提交粒度 |
| `db/schema.sql` | 表结构与需求条目的对应关系写在文件头 |

## 说明

本项目为课程作业，数据为演示用途，不含真实学生信息。
软工 2501 的名单取自原型图，其余班级按同一命名规则补全，均为虚构数据，可随时替换。


## 最近新增接口与说明

- 通知与复核：`/api/notifications`、`/api/notifications/{id}/read`、`/api/notifications/read-all`、`/api/reviews`、`/api/reviews/{id}/reply`，见 [通知与申请](docs/affairs-rollout.md)。
- 资料纠错：`/api/profile-requests`、`/api/profile-requests/options`、`/api/profile-requests/{id}/process`；学生正式公布轨迹：`/api/my/publications`，见 [个人资料与联系方式](docs/profile-contacts.md)。
- 本地账号口令文件位于Git忽略的`登录资料/`，构建产物、凭据导出及测试截图位于忽略的`target/`，均不随代码推送。
- 完整校验：`mvn -o package -Dgk.integration=true`。数据库集成测试使用事务回滚。
