# B1-06 公共组件验收与冻结

**结论：冻结 B1 公共组件，内部验收 91/100。** 版本锚点为工作区内容和 [SHA-256 清单](B1-06-preview/baseline.json)。HEAD 为 40bbbba5d419bdaf7c64c75b2c8e5fd8373b4339，存在未提交修改，单独检出该提交无法复现本版。未提交、打标签或推送。

## 范围与变更

历史依据依次为 [页面映射](B1-01-baseline.md)、[视觉变量](B1-02-design-tokens.md)、[导航](B1-03-navigation.md)、[控件](B1-04-controls.md)、[反馈](B1-05-feedback.md)。[A1 三端验收](../acceptance/a1-roles-final/README.md) 为历史参考。本轮对照 [A5 六张画板](../prototypes/A3-courses.pen) 和 [三端一致性预览](../prototypes/A3-A5-preview/q5xeK.png)，以下数据均来自本轮。

仅改 src/main/webapp/assets/js 下 app.js、affairs.js、profile-requests.js。共用 confirmCorrection 显示字段及新旧值，使用文本转义、取消优先、Escape 和回焦。批准回调沿用原请求，驳回仍须说明。旧入口的代码同步更新，独立旧页面没有作为第二套业务流程验收。未变更后端、数据结构和计算。

## 评分

采用项目内部权重自评。分母按各行明示的抽查单元计，不同项目不合并计数。通过率描述已执行样本，扣分反映覆盖缺口和视觉判断，未验证项不计通过。

| 项目 | 实测及证据 | 评价与扣分 | 得分 |
|---|---|---|---|
| A5 视觉 | [实测样本](B1-06-preview/supplement.json) 5/6 个选择器有值，侧栏、主区、主按钮、课程搜索、标签；课程页 .page-title 未命中 | 主观对照扣 3，标题未完整测量，业务表格分隔线、阴影未逐页比对 | 17/20 |
| 导航 | [Chrome](B1-06-preview/checks.json) 180/180 唯一高亮、无重复顶栏头像。师生通知、教务待办、历史面包屑、三端退出共 7/7 事件 | 扣 1，未穷举同角色不同账号的消息残留 | 14/15 |
| 控件 | [录分及表单](B1-06-preview/flow.json) 普通输入、主按钮、搜索、下拉、桌面与窄屏录分 6/6，分别 48、42、42、42、37、32px | 扣 2，六类控件未逐个测量悬停与按下颜色 | 13/15 |
| 弹窗反馈 | [键盘与异常](B1-06-preview/dialogs.json) 表单和危险确认 12/12 组、复杂弹窗 9/9 组外壳可用 | 扣 1，多层浮层组合及关闭后滚动位置未逐一断言 | 14/15 |
| 响应式 | Chrome 180/180，[Edge](B1-06-preview/edge.json) 72/72 无整页横溢、导航遮挡、可见 .btn 横向超宽或控制台错误 | 扣 1，真机及长文本纵向裁切未全面复核 | 9/10 |
| 业务 | 下述 6/6 组主线完成 | 扣 1，班级管理只覆盖选班入课，未完整覆盖班级增删、单人移除 | 14/15 |
| 构建部署 | 29/29 脚本、85/85 测试、59/59 WAR 前端项、65/65 部署文件、51/51 HTTP、2/2 会话请求 | 客观校验通过 | 10/10 |

主色 #104FE8、侧栏及主文字 #152858、背景 #F1F5FC、辅助 #586F8F。成功 #007C66、待处理 #A56300、危险 #C63543。源码标题 28/22px，普通卡片、弹窗、控件、标签圆角 14/22/9/7px，边框与分隔线 #D9E1EE、#E5ECF6。1366 宽课程页实测横向内距 36px。CSS 静态扫描的 --surface-subtle 有回退，--done、--first 由 registrar-home.js 动态赋值，未发现缺失导致失效。专用紧凑尺寸与局部颜色保留到各端升级。

矩阵包含 18 个入口。Chrome 使用 1920×1080、1366×768 和高度 940 下 1440、1280、1080、900、768、480、390、320，Edge 使用其中 1440、390、1366、1920。手机均为桌面浏览器视口。[真实 Chrome 缩放](B1-06-preview/additional.json) 125% 和 150% 均通过按钮可点击检查，150% 需内部滚动，底边从 547px 到 467px，视口高 512px。

## 隔离回归

独立 Tomcat 19766、专用 MySQL 测试库和临时账号。矩阵中的通知、待审样例为预置，业务写入另走实际页面。依据 [主线](B1-06-preview/flow.json)、[专项](B1-06-preview/special.json)、[补测](B1-06-preview/supplement.json)。

1. 三端登录退出、学生首次改密后进入首页、普通改密路径及账号设置。学生请求教务考试记录返回 403。普通改密检查成功页，未再用第二次新口令重新登录。
2. 新建、编辑、续开、按班加入 32 人，列表刷新保留选择。新开课先建立成绩单再导入。初次脚本漏建单，已补走正式入口。
3. CSV 108 分被拦截，取消覆盖后仍 80，确认后 69.50。已有覆盖提示采用预览中新旧列和确认暂存。续开课模拟 503 前后 32 行总和均 0，恢复后双击仅一次 PUT，总和 76。29 人名单试算 54，暂存刷新读回 72.5 和 0，滚动 300px 表头不动，公布后学生查到 72.5。
4. 复核提交与教师答复均 200。首次更正被驳回，重新提交获批，库内批准、驳回各一，学生查到 88.5。
5. 归档标记 1→0，历史 2 条。首次仅点核对变更，special.json 的 NULL 为中间状态，补点确认保存后接口 200，数据库为 2029-06-01 10:30。教师登记补考，教务 101 分拦截，取消后核定数 0，双击确认后 1 条，学生显示补考 93。模拟核定失败另行拦截，无真实写入。
6. 通知已读同步。资料批准取消、Escape 回焦、模拟 503、双击重试、驳回，实际批准和驳回各一。批准后姓名更新，驳回后保持不变。模拟冲突与断网各保留 67.5 输入。

## 部署和恢复

独立 target/b106 执行 Maven 离线 package，gk.integration=true，日志 target/b106/build.log，85 项失败、错误、跳过均为 0。最终 [WAR](../../target/grade-keeper.war) SHA-256 为 `2415626F506AB848BA72BC25BB7F97797A76C1D622E3EEF11F2E5F9FFCF5D54B`。

原 8080 未监听。原 WAR 为 DD9C14179AC9E0B91DC2110856B690E386A0515C99293455E2F430EE6299E6F9。备份在 C:/Users/21839/.gradekeeper/backups/B106-20261228-202217，含原目录、WAR 与 Context。沿用 D:/APP/tomcat9/conf/Catalina/localhost/grade-keeper.xml 指向项目 target/grade-keeper，仅同步 16 个差异前端文件和项目 WAR。webapps 未放同名应用。保留原 db.properties 与用户配置。[登录页](http://127.0.0.1:8080/grade-keeper/index.html) 返回 200，使用页面演示教师登录、退出均 200，未执行数据库初始化或业务写入。恢复时先停止该 Tomcat，核对 docBase，恢复备份目录和 WAR，启动后复验登录与资源。target 含运行目录，避免在主目录执行 clean。

## 截图与后续

[学生](B1-06-preview/student.png) · [教师](B1-06-preview/teacher.png) · [卡片](B1-06-preview/cards.png) · [列表](B1-06-preview/list.png) · [工作台](B1-06-preview/workspace.png) · [教务](B1-06-preview/registrar.png) · [审批](B1-06-preview/approve.png) · [表单](B1-06-preview/new.png) · [危险确认](B1-06-preview/danger.png) · [通知](B1-06-preview/student-panel.png) · [抽屉](B1-06-preview/drawer.png) · [手机版](B1-06-preview/workspace-phone.png) · [纠错](B1-06-preview/profileApproval.png) · [导入](B1-06-preview/importsave.png) · [补考](B1-06-preview/studentExam.png)

B2 独立处理登录页。B3 学生详情、B4 教师课程与表格、B5 教务筛选及审批分别复核各端密度、阴影和局部加载。B6 统一检查交互态和长内容。D 阶段安排真机、读屏器测试。冻结范围为 [公共组件指南](B1-component-guide.md) 和清单所指工作区版本，不代表全部业务页已还原。
