# B1-04 三端公共控件验收

依据 [基线](B1-01-baseline.md)、[视觉变量](B1-02-design-tokens.md)、[导航](B1-03-navigation.md) 和 A3–A5 设计。以下为本轮工作区实际结果。

## 修改范围

相对本轮开始时的 src/main/webapp，调整 11 个文件。

| 文件 | 改动 |
|---|---|
| assets/css/app.css | 复用视觉变量。普通按钮 42px，新增 --control-toolbar 38px，--control-filter 从 44 调至 42px，行内 32px，普通表单 48px。统一焦点、错误、禁用、只读和忙碌反馈 |
| assets/css/classes.css、courses.css、teacher-affairs.css | 班级搜索、课程选择、通知筛选、删除入口和课程状态 |
| assets/css/my-grades.css、registrar-approval.css、workspace.css | 成绩和审批标签、录分行状态、长名单滚动和固定表头 |
| workspace.html | 切换课程使用 btn-text |
| assets/js/app.js、affairs.js、registrar-approval.js | 动态按钮和状态样式类，保留事件、校验及权限逻辑 |

btn-primary 用于主操作，btn-ghost 用于辅助操作，btn-soft 用于进入工作台，btn-danger 用于删除确认。图标沿用带名称的 SVG 按钮。chip-done、chip-blue、chip-draft、chip-danger、chip-plain 分别表达完成、进行、待处理、异常、中性。录分行保留紧凑文字。未调整成绩计算、接口、数据库结构或导航。

## 最终构建与部署

独立目录 target/b104，Maven 离线 package，gk.integration=true，user.home 指向临时配置。85 项通过，失败、错误、跳过各 0。构建日志在 target/b104/build.log。最终包 target/b104/target/grade-keeper.war 的 SHA-256 为 `3667D135A9BEDD2814481C4F73A2C5D9E99753E3C34F58EB668F36B6C27F09BA`。

独立 Tomcat 9 测试地址为 http://127.0.0.1:19764/grade-keeper/ ，未部署 8080。验收后已停服并清理隔离 MySQL 库、临时用户及专用配置。受保护页面未登录会重定向，改用包内比对。WAR 中 59 个 HTML、CSS、JS 与源码逐文件一致，含 B1-03 补丁。另对 44 个 CSS、JS 进行 [HTTP 哈希核对](B1-04-preview/assets.json)。仅 [改前截图](B1-04-preview/before.png) 加载旧资源，供与同尺寸 [改后卡片](B1-04-preview/cards.png) 对照。

## Chrome 实测

[逐页记录](B1-04-preview/checks.json) 覆盖学生首页、通知、档案、账号，教师看板、班级、课程、默认工作台、指定课程、通知、账号，教务首页、进度、归档、更正、历史、账号、考试核定。每页测试 1920×1080、1366×768 及高度 940 下的 1440、1280、1080、900、768、480、390、320。

| 检查 | 最终实测 |
|---|---|
| 180 组布局 | 整页横向溢出、顶部栏压住 main、可见 .btn 内容横向超宽、可见按钮无文字且无名称属性、控制台错误均为 0 |
| 尺寸 | 新建课程按钮 42，普通输入 48，课程搜索及选择均 42，工作台工具栏 38，行操作 32。保留看板学期框 40、账号提交 46、审批视图切换 58 等专用尺寸，单位 px |
| 修正复测 | 首轮发现新建课程仍用旧焦点色和通知筛选 44px。重新构建后实测 [输入焦点](B1-04-preview/focus.png) 为 3px 品牌蓝光圈，师生通知筛选均为 42px |
| 导航 | 三端登录、折叠刷新、390px 抽屉、退出后 me 返回 401。师生铃铛键盘开启、已读同步及教务审批跳转通过。矩阵提醒与待审样例为测试库预置 |
| 录分 | 768 及以上所测宽度 37px，480、390、320 为 32px。1366×768 下 29 人名单 [滚动](B1-04-preview/scroll.png) 300px，表头顶部保持 381.8px，暂存按钮底部 763px，余量仅 5px |

## 真实业务回归

[流程数据](B1-04-preview/flow.json) 中的更正申请由教师页面新建。事件依次记录控件高度、焦点、人数、试算、滚动、刷新读值、POST 返回和学生查分，末尾两列为数据库当前分和公布分。

1. [成员](B1-04-preview/members.png) → [试算](B1-04-preview/trial.png) → [带入](B1-04-preview/applied.png)。平时 0、期末 90，权重 40% 和 60%，得到 54。随后手动覆盖总评。
2. 清空后确认禁用，101 出现 [格式错误](B1-04-preview/error.png) 且 aria-invalid 为 true。[录入](B1-04-preview/entry.png) 72.5 和 0，Enter 与 Shift+Enter 切换相邻学生通过。[暂存刷新](B1-04-preview/saved.png) 读回两项，未单列暂存 PUT 状态。
3. [确认锁定](B1-04-preview/locked.png) 后无可编辑录分框，[学生查到 72.5](B1-04-preview/result72.5.png)。教师解锁并提交 88.5，[教务批准](B1-04-preview/approve.png)，[学生查到 88.5](B1-04-preview/result88.5.png)。确认、解锁、预览、提交、批准均返回 200，数据库两列均为 88.50。

补充截图见 [列表](B1-04-preview/list.png)、[学生成绩](B1-04-preview/student.png)、[手机课程](B1-04-preview/courses-phone.png)、[手机工作台](B1-04-preview/workspace-phone.png)、[手机审批](B1-04-preview/approvals-phone.png)。

## 限制

冷启动首次登录超时，延长等待后重跑通过。仅 Chrome 桌面视口模拟，未专项复验真机、其他浏览器、字体放大、读屏器、强制首改、打印、全部加载及危险确认分支、自定义分项持久化和跨页键盘移动。仅课程卡片提供同尺寸改前对照。本轮无已知阻塞，可进入 B1-05，尚未开展。
