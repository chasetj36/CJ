# B4-02 教师录分工作台验收

2026-12-29 · 已部署至 [本机 8080](http://127.0.0.1:8080/grade-keeper/index.html)。可进入 B5，未开展教务端改版。

## 实现与设计取舍

本轮只改 src/main/webapp 下 8 个文件，保留未提交工作区、B1 导航与弹窗、B3 学生页面及 B4-01 入口。未改 Java、认证、数据库结构、权限或计分规则。

| A3 画板 | 文件与取舍 |
|---|---|
| oLSGl 成绩录入、C93zdj 成员管理 | workspace.html、assets/css/workspace.css、assets/js/app.js。左栏教学班，右侧切换录分与名单。保留学期、历史和考试入口。表头固定，操作栏在桌面表格滚动区以外。成员支持班内搜索、清空和每页 20 人。行政班仍由班级目录维护。 |
| f8gpWx 更正 | 预览按学生显示学号、姓名、前后正式值、升降幅度与接口返回的分项说明，保留原因和审批进度入口。主表继续录总评，分项留在试算与预览中。 |
| mVpvY 通知与申请、WTzhV 账号 | assets/css/teacher-affairs.css、account.html、assets/css/account.css。教师独立选择器，保留共享列表、回复草稿及密码校验。教师账号页新增学生资料纠错处理入口，不开放教师身份字段。成绩更正历史仍从对应成绩单查看。 |
| 导入、分析和打印 | assets/js/grade-import.js、assets/css/grade-report.css。预览明确教学班及覆盖人数，有错误整批阻止。沿用 CSV 和浏览器 PDF，未增加 Excel 格式。考试和分析保留既有接口及弹窗。 |

## 真实浏览器及隔离接口验收

使用独立 Tomcat 18491、MySQL 33491，核对数据目录 target/b401qa/data、JVM user.home 和测试库 URL。使用两名教师、学生、教务测试身份，多学期和多班名册。截图取自不同验收步骤，非同一时刻快照。最终重建后复跑工作区尺寸、教学班直达和三角色审批。

| 项目 | 结果 |
|---|---|
| 工作空间 | Chromium 展开侧栏，54 人班，按行上下边界均位于表头下、表格可视区内且高于操作栏计数。1366×768 由 5 行提升至 7 行，1920×1080 为 14 行，桌面无需整页滚动。390×844 为 5 行。320×568 改用下拉切班与随内容滚动的操作栏，需向下滑动录分。四档均未发现整页水平溢出。长标题显示两行，可在切换课程时查看全名。 |
| 连续输入 | Enter、Shift+Enter、Tab、跨页前进与返回、焦点跟随滚动通过。切班、切课、返回目录均触发保护，浏览器刷新取消后输入仍在。指定 course=1、group=2 从课程页正确选中。 |
| 精度和试算 | 满分 100、1 位小数。空值显示未录入，0、80、59.9、60、100 合法，100.1、负数、字母和 1.22 标错。80×30% + 60×70% 得 66，带入、暂存和重载相符。90×40% + 80×60% 得 84，更正预览显示下降 4.5 及分项，取消重开说明保留，未提交该次预览。 |
| CSV | 下载模板成功。混合文件含重复学号、非本班学号和超限分数，3 错时禁用提交。取消覆盖后原 79 未变。正确文件变更 53 人，含覆盖 1 人，留空保留 66，最终 54 人齐全并公布。 |
| 名单及权限 | 搜索无匹配、清空、翻页、单人加入与移除、重复加入不增员、按行政班加入 7 人通过。0 分成员移除返回 409 HAS_SCORE，仍为 7 人。两班独立公布，未跨班覆盖。 |
| 并发 | 两个独立教师会话，另一会话保存 79，旧页提交 77 被拒，旧输入仍为 77。确认读取最新数据后保留冲突前输入清单，未自动覆盖。 |
| 正式成绩 | 暂存并确认 72.5、0、59.9、100。分析统计 4 人，最低 0、均分 58.1、及格率 50%。学生见 72.5 后提交复核，教师答复，独立发起 88.5 更正。待审、驳回、再次待审均查得 72.5，获批后为 88.5。审批历史含驳回与批准，教师越权审批和已处理申请重复审批被拒。学生收到复核回复和更正通知。 |
| 共享页面 | 通知标读后接口与页面未读数从 1 到 0，切换申请后回复草稿保留。学生提交姓名纠错，教师从账号入口进入并驳回，学生状态同步。测试教师空提交校验和修改口令成功。学生成绩、通知及账号页已回归，学生看不到教师处理入口。 |
| 打印 | 打开考试记录和成绩分析报告，选定教学班 54 人，生成 A4 PDF 共 3 页，逐页核对表头重复、末行与页尾。未做实体打印。 |

**模拟异常**　浏览器拦截暂存请求模拟断网，失败后仍保留 72.5，解除拦截后手动重试，刷新恢复。并发和权限用例使用真实接口。

## 构建与部署

- 8 个相关 JavaScript 文件通过 node --check。独立构建副本执行 Maven 离线 package，gk.integration=true，Surefire 确认 user.home 指向 target/b401qa。85 项通过，失败、错误、跳过均为 0。
- 核实 D:/APP/tomcat9/conf/Catalina/localhost/grade-keeper.xml 指向 D:/XueXi/javaweb/CJ/target/grade-keeper。原运行目录和 WAR 已备份到 C:/Users/21839/.gradekeeper/backups/B4-02-20261229-161022。回退可恢复备份内同名 8 项及 WAR，配置和数据库保持原状。
- 新 WAR SHA-256 为 1453FB153B968F06F2399FBE3FFAF750FC445D8145C8724A85181A1EA5C33010。8 项源码、WAR 条目、展开文件和登录后 HTTP 响应逐项一致。8080 仅做教师登录、看板、课程直达、工作台加载及退出，未进行业务写入。隔离实例已停止。
- 未验证真机软键盘、实体打印、所有考试记录写入组合、全部自定义分项方案及慢网并发矩阵。320 宽下表格允许局部横滚。全系统回归留至 B6。

## 截图与打印索引

[改版前](B4-02-preview/before.png) · [桌面1920](B4-02-preview/ws1920.png) · [答辩1366](B4-02-preview/ws1366.png) · [输入焦点](B4-02-preview/focus.png) · [跨页返回](B4-02-preview/scroll.png) · [成员](B4-02-preview/members.png)

[试算](B4-02-preview/trial.png) · [导入](B4-02-preview/import.png) · [混合错误](B4-02-preview/importError.png) · [模拟断网](B4-02-preview/offline.png) · [并发冲突](B4-02-preview/conflict.png) · [输入清单](B4-02-preview/retained.png)

[公布确认](B4-02-preview/confirm.png) · [已公布](B4-02-preview/published.png) · [成绩分析](B4-02-preview/analysis.png) · [考试记录](B4-02-preview/exams.png) · [班级报告](B4-02-preview/report.png) · [A4打印](B4-02-preview/class-report.pdf)

[复核答复](B4-02-preview/review.png) · [更正预览](B4-02-preview/correction.png) · [分项对比](B4-02-preview/parts.png) · [教务审批](B4-02-preview/approval.png) · [审批历史](B4-02-preview/history.png) · [学生结果](B4-02-preview/student.png) · [学生通知](B4-02-preview/studentNotices.png)

[教师通知](B4-02-preview/affairs.png) · [资料纠错](B4-02-preview/profile.png) · [教师账号](B4-02-preview/account.png) · [长标题](B4-02-preview/longDesktop.png) · [长标题手机](B4-02-preview/longName.png) · [窄屏长标题](B4-02-preview/narrow.png)

[手机390](B4-02-preview/ws390.png) · [窄屏320](B4-02-preview/ws320.png) · [手机已公布](B4-02-preview/mobileConfirmed.png) · [手机通知](B4-02-preview/phoneAffairs.png) · [手机账号](B4-02-preview/phoneAccount.png)
