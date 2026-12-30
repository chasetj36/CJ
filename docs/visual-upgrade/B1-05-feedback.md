# B1-05 公共反馈与交互验收

参考 [基线](B1-01-baseline.md)、[视觉变量](B1-02-design-tokens.md)、[公共导航](B1-03-navigation.md)、[控件](B1-04-controls.md) 和 [A5](../prototypes/A3-courses.pen) 的视觉规范、课程管理、录分设置、确认与反馈、三端一致性、学生端与通用反馈。沿用现有工作区，未修改 Java、数据库结构、导航业务或成绩规则。

## 组件与代码

以下路径相对 src/main/webapp/assets。

| 修改文件 | 入口与约束 |
|---|---|
| css/app.css | 共用遮罩、22px 圆角、分级阴影、21px 标题、弹性按钮区、弹窗内部滚动和页面滚动保护。确认宽 446px，普通表单 520px，复杂表格可扩至 720px，试算等保留专用尺寸 |
| js/app.js | showModal 复用原按钮定义和回调，用原生 dialog 承载外壳。关闭和 Escape 复用安全的取消路径。删除、移出、最终确认、解锁、提交更正等危险操作加红色并优先聚焦取消。课程提交期间锁定表单。录分保留未保存保护和冲突恢复 |
| js/registrar.js、js/registrar-approval.js | 复用教务 start/write 和原审批回调，危险确认及处理中状态，区分待审、历史与无匹配结果 |
| js/affairs.js、js/grade-import.js | 通知、申请、筛选和读取失败反馈。文件读取沿用 readId，加忙碌标记 |
| js/api.js | 公共请求支持浏览器 AbortSignal.timeout 时设置 45 秒超时。网络及服务异常区分读写，写入结果不明时提示先核实，未自动重发。保留登录失效分流、业务错误码和冲突数据 |

公共消息 GKFeedback.toast 支持成功、信息、警告和错误。前三类分别 2.5、2.5、4 秒，错误 6 秒。最多 3 条，同文同级合并，悬停或聚焦暂停，支持手动关闭，按语义使用 status 或 alert。课程加载使用延迟骨架和请求序号，空态、筛选无结果及读取失败分别展示。重试按钮只重读课程。复杂表单仍以原内联反馈为主。

## 最终版本与验证口径

- 独立 target/b105，Maven 离线 package，gk.integration=true，专用 user.home 和 MySQL 临时库。29 个前端脚本语法通过，85 项自动化测试通过，失败、错误、跳过各 0。日志 target/b105/build.log。
- target/b105/target/grade-keeper.war 的 SHA-256 为 `911F3A1CD3761BFF5D7112719DBC9C826C4594BF6499680B8AB882E8C51ED677`。逐项核对包内 59 个 HTML、JS、CSS，另从 [HTTP 核对静态资源](B1-05-preview/assets.json)。测试使用独立 Tomcat 9 的 http://127.0.0.1:19765/grade-keeper/ ，未部署到 8080。
- [Chrome 矩阵](B1-05-preview/checks.json) 使用学生 4、教师 7、教务 7 个入口。1920×1080、1366×768 和高度 940 下的 1440、1280、1080、900、768、480、390、320。检查布局、按钮超宽、录分高度、控制台、三端登录退出、折叠刷新、手机抽屉、铃铛及审批入口。矩阵的通知与待审样例为临时预置。
- [弹窗数据](B1-05-preview/dialogs.json) 中 form/delete 后依次为视口宽、横向超宽、纵向可滚动量、操作区可达、焦点在内容区、关闭回焦。普通与危险弹窗在 1440、1366、390、320、1093、911 宽度复跑。导入、试算和分项设置在 1366×768、390×844、911×512 抽查。等效视口与浏览器真实缩放分开记录。

## 证据索引

| 场景 | 证据 |
|---|---|
| 课程 | [新建](B1-05-preview/new.png) · [手机](B1-05-preview/form390.png) · [编辑](B1-05-preview/edit.png) · [续开](B1-05-preview/renew.png) · [危险确认](B1-05-preview/danger.png) · [成员限制](B1-05-preview/blocked.png) |
| 教师 | [录分设置](B1-05-preview/settings.png) · [导入](B1-05-preview/btnGradeImport390.png) · [分项试算](B1-05-preview/trial.png) · [离开保护](B1-05-preview/leave.png) · [最终确认](B1-05-preview/confirm.png) · [解锁](B1-05-preview/unlock.png) · [更正预览](B1-05-preview/preview.png) |
| 学生和教务 | [申请复核](B1-05-preview/review.png) · [批准](B1-05-preview/approveDialog.png) · [驳回](B1-05-preview/reject.png) · [归档](B1-05-preview/archiveDialog.png) · [恢复](B1-05-preview/restore.png) |
| 模拟和反馈 | [消息](B1-05-preview/messages.png) · [加载](B1-05-preview/loading.png) · [无匹配课程](B1-05-preview/empty.png) · [503 与重试](B1-05-preview/retry.png) · [长错误](B1-05-preview/longError.png) · [暂存中](B1-05-preview/busy.png) · [版本冲突](B1-05-preview/VERSION_CONFLICT.png) |

## 实测结果与问题闭环

1. 布局 180 组，整页横向溢出、顶部与主区重叠、可见 .btn 横向超宽和控制台报错均为 0。指定成绩单 768 及更宽为 37px，480、390、320 为 32px。新建课程输入框 48px，搜索和学期选择均 42px。
2. 早期点击遮罩后部分焦点落在外壳，补充 Tab 边界控制后，表单与删除共 12 组均可在遮罩点击后保持打开，Tab 和 Shift+Tab 后焦点在内容区，Escape 回到触发控件。危险删除默认聚焦取消。320×568 及 911×512 下表单可内部滚动，底部按钮可达。导入、试算与分项设置 9 组外壳无横向溢出。
3. 模拟读取延迟、503、网络中断和重新加载，服务异常不显示模拟 SQL 异常。消息同时触发五次，合并及截断后留三条。对同一创建按钮连续触发两次，首次捕获 2 次请求，修复后仅 1 次，409 长文案后课程代码 ZZ105 保留。模拟暂存断网及版本冲突各仅发出 1 次，67.5 分未清空，暂存恢复可操作。
4. [真实流程记录](B1-05-preview/flow.json) 使用隔离库 29 人名单，教师分项试算带入 54，手动录入 72.5 和 0，Enter/Shift+Enter 正反切换、暂存刷新通过。1366×768 下滚动 300px，表头顶部保持 381.8px，暂存按钮底部 763px。确认后无可编辑分数框。学生查到 72.5，复核提交 200，库中 1 条。首次更正批准后学生查到 88.5，数据库当前及公布值均为 88.50。归档和恢复分别返回 200，库内归档标记从 1 变为 0。第二次申请改为 90 被驳回，库内批准、驳回各一条，学生仍查到 88.5。流程文件中 PASS 标记仅截至第一次批准，后续结果以其后事件为准。
5. [考试核定](B1-05-preview/examDialog.png) 使用预置补考记录，模拟写入 503。[处理中](B1-05-preview/decisionBusy.png) 双击并按 Escape，仅一次请求，[失败后](B1-05-preview/decisionFailed.png) 提示先核实结果，确认按钮恢复。未写入考试核定结果。[账号设置](B1-05-preview/accountLeave.png) 抽查离开确认及 Escape。
6. [Chrome 真实缩放记录](B1-05-preview/additional.json) 使用独立临时配置。[125%](B1-05-preview/zoom1.25.png) 视口 1093×614，按钮底边 558px。[150%](B1-05-preview/zoom1.5.png) 视口 911×512，初始底边 547px，需内部滚动，滚后 467px。均通过 Playwright 点击可达性检查，不实际创建课程。

[匿名数据库计数](B1-05-preview/counts.txt) 显示 1 号成绩单 29 名学生共 58 条正式公布记录，按学生和成绩单版本分组没有重复。以上检查不涉及正式业务库。

## 范围与风险

- 课程禁止删除验证成员非空的前置限制。危险删除、移出成员、文件覆盖没有执行破坏性写入。文件导入只查对话框，未实际覆盖已有成绩。考试写入失败及成绩冲突为浏览器拦截模拟，未将其计为真实后端故障复现。
- 读取加载骨架重点覆盖课程列表，其他页面保留各自的加载文字和内联反馈。教师资料纠错审批原生 confirm 仍保留。登录失效、403、真实 45 秒超时、深层弹窗组合、读屏器及真机未专项覆盖。复杂弹窗未逐个穷举全部键盘和失败组合。
- 独立服务验收结束后停止。未更新 8080、提交或推送。现有工作区仍含前轮修改。建议进入 B1-06 前保留上述复验清单。

