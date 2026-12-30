# B3 学生端验收

## 实现

相对 src/main/webapp，改动 my-grades.html、affairs.html、profile.html、account.html、grade-report.html，assets/css 下的 student.css（新增）、grade-report.css，assets/js 下的 my-grades.js、student-progress.js、affairs.js。沿用 B1 导航与弹窗、A1 教育插画和 B2 登录页。未改认证、计算、审批或数据库结构。

首页集中展示学期、进度、最近公布和课程状态。详情突出本人正式成绩，区分首次公布、更正与成绩不变的再次公布。两处复核入口补充当前成绩和课程上下文，按课程暂留文字并提示离开风险，刷新离开后不持久保存。通知强化选中和未读层次，档案与设置按信息分组。个人报告独立限定新增样式，修正小屏成绩表头断行。

## 本轮实测

|环境|核对结果|证据|
|---|---|---|
|独立 Tomcat 19773、隔离 MySQL、Chrome|暂存不可见，首次公布 72.5，提交复核并收到教师答复。更正待审时仍为 72.5，驳回再提交并批准后为 88.5，数据库一致。另一个学生显示 0.0。|[流程](B3-preview/flow.json) · [复核](B3-preview/review.png) · [待审](B3-preview/pending.png) · [零分](B3-preview/zero.png)|
|通知及档案|更正通知由未读变已读，未读数 6→5，定位开课 1 的版本 112。姓名纠错批准和驳回各一次，模拟处理接口 503 后手动重试成功。|[通知](B3-preview/notice.png) · [定位](B3-preview/target.png) · [纠错](B3-preview/special.json)|
|最终 WAR 浏览器检查|首页、通知、档案、设置、报告各测 1920×1080、1440×900、1366×768、1280×720、768×1024、390×844、320×568，35 组整页横向溢出均为 0，未捕获页面脚本异常。两条公布记录，打印时隐藏操作区。教师收件箱与师教务账号页抽查。|[数据](B3-preview/views.json) · [打印](B3-preview/print.pdf)|
|模拟读取|同码两学期筛选后仅一行，报告链接带学期。分项 0 分权重 20%，96 分权重 80%。40 门课程生成 6 页 A4。独立报告不含铃铛，修正测试等待条件后通过。|[数据](B3-preview/sim.json) · [分项](B3-preview/simParts.png) · [多页](B3-preview/simPrint.pdf) · [空状态](B3-preview/simEmpty.png)|

真实业务写入在最终标签、离开提醒及报告样式微调前执行，调整后复跑读取与展示检查。未专项重测复核连击、离开提示、真机软键盘及实体打印。手机报告可能换行显示日期和长名称。

## 交付

全部前端 JS 语法检查通过。隔离 Maven package 启用集成测试，85 通过，失败、错误、跳过均 0。最终 WAR SHA-256 为 `3726e259bafbc5145beb55660fec73e419f45f150b1e4f222b893300bb5809dc`。备份在 `C:/Users/21839/.gradekeeper/backups/B3-20261229-095558`。原 [8080 登录页](http://127.0.0.1:8080/grade-keeper/index.html) 保留，WAR 和部署目录对照源码，69 文件一致，55 个公开资源 HTTP 内容一致。演示学生登录、受保护首页及退出均 200，首页哈希一致。[部署清单](B3-preview/baseline.json)

[1920 首页](B3-preview/my-grades1920.png) · [1366 首页](B3-preview/my-grades1366.png) · [详情](B3-preview/detail1366.png) · [轨迹](B3-preview/history1366.png) · [通知与申请](B3-preview/affairs1366.png) · [档案](B3-preview/profile1366.png) · [设置](B3-preview/account1366.png) · [报告](B3-preview/grade-report1366.png) · [手机首页](B3-preview/my-grades390.png) · [手机详情](B3-preview/detail390.png)

## 主观自评（满分 10，非测试通过率）

视觉 9，进度和成绩层次清楚，小屏报告较密。易用性 8.5，复核上下文明晰，离开后草稿不能恢复。功能完整性 9，复核、更正及纠错闭环，跨学期仅模拟。稳定性 8.5，自动化和部署一致性通过，真机待验。答辩展示 9，建议从 1366 首页进入详情，再演示更正通知与历史对照，现场需使用已有可展示数据。
