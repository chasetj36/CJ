# B7 · 教师评审反馈专项验收

2026-12-30 · [批准案例](B7-preview/approved.png) · [驳回案例](B7-preview/rejected.png) · [处理进度](B7-preview/timeline.png) · [并发复验脚本](../../tools/b7-opposite-approvals.cjs)

**两个相反决定同时到达时，学生只看到成功提交的决定。** 同一课程只有指定教务能审批。事务取得成绩单锁后，以申请仍为 pending 为条件更新。只有完整提交的事务能留下结果、版本和通知。另一请求返回 HTTP 409。没有“批准优先”或“驳回优先”的规则。若有考试核定，当前有效分仍按 grade_effective 计算。

## 教师意见与交付

|评审问题|改动与实测证据|
|---|---|
|学生能否说明为什么改分|教务单独填写学生说明，详情显示处理时间、分数变化及下一步。[批准填写](B7-preview/approval.png) · [结果](B7-preview/approved.png)|
|旧分不变会不会被误解成还没处理|橙色[更正审批中](B7-preview/pending.png)与明确的[更正已驳回](B7-preview/rejected.png)区分。后者有处理时间和“原正式成绩保持不变”|
|只开学生端能否分辨两次结果|从[同一学生的课程列表](B7-preview/courses.png)分别进入两门同学期课程。仅依据详情作下表自审|
|教师反馈与公开说明如何区分|[驳回填写](B7-preview/rejection.png)保留教师可见意见，另设学生说明。[空白拦截](B7-preview/required.png)在客户端和服务端均生效|
|相反审批能否同时生效|两次浏览器竞争、两次独立 HTTP 脚本竞争均只有一次成功。另有[过期审批页面冲突提示](B7-preview/conflict.png)，该图是顺序补测|
|处理后去哪里|[批准通知](B7-preview/approve-notice.png)定位正式版本，[驳回通知](B7-preview/reject-notice.png)定位本课程详情。待处理复核引导查看进度，无待处理复核可进入申请框|

## 只从学生页面解释

关闭其他角色页面，登录学生端，选择 2026–2027 第一学期，按课程名打开单科详情，展开“成绩处理进度”。此次为浏览器功能验证和可理解性自审，未招募真实学生。

|问题|[数据库原理](B7-preview/approved.png)|[计算机网络](B7-preview/rejected.png)|
|---|---|---|
|当前有效成绩|88.5 分，正式公布|68.0 分，正式公布|
|是否改变|72.5 → 88.5，增加 16.0|仍为 68.0，未显示申请分|
|是否还在等|已处理|已处理|
|决定|批准，更正已生效|驳回，原正式成绩不变|
|原因|平时成绩统计遗漏，经核查重新核算|更正依据不足，原成绩继续有效|
|处理时间（北京时间）|2026-12-30 17:15:29|2026-12-30 17:15:38|
|下一步|核对最新成绩，无需确认|无需重复操作，可咨询教师|
|有疑问找谁|联系任课教师或申请成绩复核|联系任课教师或申请成绩复核|

正式公布轨迹分别有 2、1 个版本。驳回是一次处理事件，没有产生新公布版本。复核和更正按实际时间展示，各自保留状态，没有推断因果关系。事件时间精度为秒，同秒的不同业务不能据排列推断精确先后。

## 数据、字段与权限

- 申请保留 request_body 和 changes 差异数组，按本人 studentId 筛选，处理进度与有效成绩在同一读取事务中获取。新增 [011 迁移](../../db/migrations/011_correction_student_note.sql)，grade_correction.student_note 为 VARCHAR(500) NULL，支持重复执行。旧记录不回填。新安装已同步 schema。
- POST /api/registrar/corrections/{id} 接受 approve、note、studentNote。note 仍保存至 review_note，仅按既有归属向教师和教务提供。驳回两项去空白后均必填，批准可选，最多 500 字。教师的申请原因供教务审批。新更正的整班正式版本使用通用说明，个人说明仅对实际变更者展示。历史正式公布内容未改写。
- GET /api/my/progress?courseId=… 按登录身份、课程成员及正式可见性校验，返回 course、corrections、publications、reviews、exams。仅已批准才投影个人变更前后总评与分项。无请求正文、整批 ID 列表、内部意见或驳回申请值。缺少说明的[旧驳回记录](B7-preview/legacy.png)仅显示真实状态与通用结论。
- 审批先核对教师及指定教务，再在同一事务完成条件更新、版本校验、重新核算差异、公布及通知。失败回滚。批准沿用 publication 目标，驳回目标为 grades 加课程 ID，未改旧通知解析逻辑。实测标读 5→4→3，页面计数与接口一致，定位到课程 6 和课程 5 的正式版本 95。
- 学生页面分开显示正式成绩、审批结果、复核进度和核定信息。曾驳回后[重新提交](B7-preview/resubmit.png)优先显示待审并保留旧事件。考试案例原公布 52，补考核定 76，常规更正为 58 后[当前仍为 76](B7-preview/exam.png)。[缓考无分](B7-preview/deferred.png)显示缓考，独立零分案例显示 0.0。

## 相反决定并发

两套独立登录会话使用同一合法教务账号。第三个测试连接持有目标成绩单行锁，先后启动两个相反的 HTTP 请求，直到 performance_schema.data_lock_waits 显示两个不同请求线程同时阻塞才释放锁。交换进入等待队列的顺序，两次均真实重叠。未改写业务结果，未以顺序提交代替并发。

|申请|入队顺序与 HTTP 返回|最终状态|学生当前分|正式版本数|新增通知|
|---|---|---|---:|---:|---:|
|[8](B7-preview/race-approved.json)|批准 200，驳回 409|[批准](B7-preview/race-approved.png)|88.5|2|1|
|[9](B7-preview/race-rejected.json)|驳回 200，批准 409|[驳回](B7-preview/race-rejected.png)|72.5|1|1|
|13，脚本复跑|批准 200，驳回 409|批准|88.5|2|1|
|14，脚本复跑|驳回 200，批准 409|驳回|72.5|1|1|

四次均由 72.5 申请至 88.5。核对教师更正记录、学生进度、教务历史，只有一个终态，胜方两类意见未被失败请求覆盖。另一教务账号预检均 403。以上先后顺序用于控制竞争条件，不承诺数据库总是按请求抵达时间裁决。

## 测试及复现

- 隔离 Tomcat 18498、关闭端口 18499、MySQL 33498，仅本机。JVM user.home 与 catalina.base 指向项目 target/b7qa，JDBC 指向 127.0.0.1:33498/grade_keeper，实测数据目录为 target/b7qa/data。结束后已关闭 B7 两个服务，保留数据目录。旧结构带历史记录连续运行 011 两次，原意见保留，新字段为空。另以新版 schema 和 seed 全新初始化后测试。
- Java 17，4 个 JS 文件通过 node --check。最终独立副本 target/b7qa/final 执行离线 Maven package，开启 gk.integration=true 并显式设置隔离 user.home。**88 项通过，失败、错误、跳过均 0**，新增 3 项覆盖双说明校验与旧空值、未变更学生隔离、公布失败回滚。最终日志位于 target/b7qa/final.log。
- Chromium 检查 1366×768、1920×1080、390×844、320×568 的学生详情与教务审批，共 8 组合，页面和面板横向溢出均为 0。查看[手机批准](B7-preview/phone390.png)、[手机驳回](B7-preview/phone320.png)、[长说明输入](B7-preview/mobile-office.png)及[时间线末尾](B7-preview/long.png)。500 字说明可保存，窄屏确认框可滚动，取消和模拟断网后两栏输入保留。复核按钮聚焦输入框，多次复核中存在待处理项时引导查看进度。
- 三人班两人变更，学生一的接口不包含学生二的新分，学生三无更正事件或专属说明。未选课学生附带他人 studentId 仍为 403，教师与教务请求学生进度均 403。教师意见及未批准分值未进入本人进度。后台统一提示公共说明不得包含他人隐私，不能自动判断自由文本是否合规。
- 复现案例可在独立库配置同一教师、指定教务与同一学生的两门空白课程，用教师成员、建单、确认接口分别公布 72.5 和 68，再解锁提交更正，由教务分别批准与驳回。验收库使用课程 5、6，学生 2026010101。隔离数据快照 target/b7qa/cases.sql 只用于该测试副本，未入库，clean 会清除。
- 并发脚本使用 Node 18+ 和 MySQL 8.4 客户端。只在确认 B7 隔离端口、JDBC 和数据目录后运行。使用基础种子的 zhangwei 与 2026010101，另配 b7office、b7other 两名教务，前者管理两门空白课程。以环境变量 B7_PASSWORD 提供隔离账号共用口令，B7_MYSQL 指向客户端。运行 `node tools/b7-opposite-approvals.cjs 15 16`。每次选择新的两门空课，脚本会写入测试数据。

## 发布与回退

正式 Tomcat 9 的 conf/Catalina/localhost/grade-keeper.xml 指向 D:/XueXi/javaweb/CJ/target/grade-keeper。已核实 3306 的 grade_keeper 与测试库分离。备份位于本机用户目录 .gradekeeper/backups/B7-20261230-203515，包含原展开目录、WAR、整库 SQL 及 SHA-256。核对 16 张基础表、有效成绩视图、汇总过程和导出完成标记。未对运行目录执行 clean。

正式库仅执行 011。校验原审批记录摘要及成绩、正式版本数量未变，未写入演练数据。最终 WAR 的 SHA-256 为 `406043F88F6235A1E76897EF974D77A5C82C457C92960E7C9C5B52DBDF5741EF`。核对 29 个 WAR 条目及展开文件，6 个前端 HTTP 响应与源码相同。8080 登录页 200，三端只读冒烟，学生已公布课程的新接口和进度面板实际加载。正式教务账号历史为空，非空历史由隔离库验证。

回退时停止正式 Tomcat，另存当前版本，将备份的展开目录与 WAR 成对恢复，保留兼容的可空列，启动后复核三端。正常代码回退不需删除列或恢复整库。若需数据灾备，先校验摘要并在新隔离实例试恢复，核对期间产生的新业务记录后另行决定切换。

## 文件与边界

- 数据库涉及 db/schema.sql、db/migrations/011_correction_student_note.sql。
- Java 涉及 GradeCorrectionDao、MyDao、SheetService、StudentExtensionService、CommunicationService、StudentExtensionServlet。
- 前端涉及 app.js、my-grades.js、registrar.js、registrar-approval.js、my-grades.css、registrar-approval.css。
- 测试涉及 CourseMembershipIntegrationTest 和 tools/b7-opposite-approvals.cjs。
- 未做真实学生访谈、真机键盘、其他浏览器专项回归、正式备份整库恢复演练或大规模压测。未将 B7 注入既有 D1 副本，未修改其账号、数据库及还原基准。可进入后续演示环境同步评审，现场直接使用既有 D1 不会显示 B7。
