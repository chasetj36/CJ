# 开发集成与交付验收 · 2026-12-16

**结论**　当前工作区候选通过独立构建、自动化测试、隔离初始化及升级检查、三端主线和应用重启复查。未发布到 GitHub 或目标环境。交付包须与外部数据库配置配套使用。

## 版本与集成

| 核查项 | 核查结果 |
|---|---|
| 候选来源 | main 基线 `0da0d9420adaeb467762a5a57add128c71605042` 加工作区的 [db.properties](../../src/main/resources/db.properties) 调整。构建前 src、db、pom.xml 相对 HEAD 只有这一个差异。复制后的 133 个跟踪输入与工作区逐个比对相同。候选包并非纯 HEAD 构建。 |
| 远程 | 通过 git branch -avv 与 git ls-remote --heads origin 分开核对。origin 为 git@github.com:chasetj36/CJ.git，查询时远端仅 main，实时值、origin/main 和本地 HEAD 相同。此结论仅覆盖基线。 |
| 协作记录 | 本地全部引用共 39 条提交，作者 chasetj36。可见主线包含 5eb0ba9 师生协作、d26aceb 同步记录、0da0d94 更正归档与冲突恢复。按[成员核验](../pm/tasks.md#L618)记录单人直接集成。未发现合并提交、具名评审或 Git 冲突处理凭据。未单独核对 GitHub PR 列表，不能据此推断历史分支从未存在。成绩暂存冲突属于应用测试。 |
| 进入本轮时 | tasks.md 已修改，三份署名版 Word 显示删除、三份短文件名文档未跟踪，未处理其归属。并发、末步回滚、难度汇总、发布前测试四组报告与证据均未跟踪。源码、SQL、pom.xml 当时与基线一致。 |
| 交付边界 | 本轮只更新配置、工具、文档与证据，无业务逻辑或数据库脚本修改。原 target、登录资料和本机配置不纳入交付。没有提交或推送，接手时须一并移交本地改动与未跟踪材料。 |

## 证据持久化

[校验清单](delivery-evidence/retention.json)按相对路径、字节数和 SHA-256 列出 [retained](retained/) 中 42 份文件，共 1,691,945 字节，42 个不同散列。原路径为 target 加清单中的 file。复制后从原件和副本重算，42/42 一致。包括 23 份实用性录屏、截图、测量及归档与冲突专项检查，以及 19 份历史发布摘要。实用性三份报告和任务登记册已改用长期路径。

清单的 comparedAndIdentical 每对数字依次为检查文件数、已有同哈希文件数。创新性第一轮 10/10 已有，更正专项 18 份中 12 份相同。该专项其余 6 份为同类过程画面，已有第一轮过程截图和专项结果，未再收录。难度三轮与发布前原始材料均已在 docs 中找到相同内容。保留必要证据，未复制整个 target、WAR、测试数据库或本机凭据。登记册中早期调试目录和临时样张等文字仍为历史位置，不构成长久保存承诺。

本机 Git 启用 core.autocrlf，验收目录的 .gitattributes 对 retained 和 delivery-evidence 禁用自动换行转换。42 份归档和 9 份本轮证据逐项比较 Git 默认过滤与原始字节的对象哈希，51/51 一致。交付时一并保留这份属性文件。

## 构建与版本差异

[构建记录](delivery-evidence/build.json)含各套件汇总、升级顺序、时间及哈希。JDK 17.0.20.1、Maven 3.9.9、MySQL 8.4.9、Tomcat 9.0.123。北京时间 15:43:25 至 15:43:53，含建库检查，Maven 用时 19.210 秒。独立副本 target/delivery-9c813f 运行 mvn -o -Dgk.integration=true -DargLine=-Duser.home=独立目录 package。7 个 Surefire 套件均核对了隔离用户目录。**84 通过、0 失败、0 错误、0 跳过**，未遇构建阻塞。

| 版本 | WAR SHA-256 |
|---|---|
| [前次发布验收](release-pretest-round1.md) | `92d700af0bbe36bf2a0b8bba37ec99e1abbb39d69fe45d25322e57a125fd1f27` |
| 本轮 target/delivery-9c813f/target/grade-keeper.war | `396b8393e68b35df4e92a9d02f1bf0e6fd059a9e1b13a008290c0e32ddbc1541` |

解压内容逐项计算 SHA-256，两包各 171 个文件，仅 WEB-INF/classes/db.properties 不同。移除了演示数据库口令默认值，需按 [README](../../README.md) 提供外部配置。旧包及历史提交仍含演示默认值，经核对与本机口令不同。旧包留在原位置，不应用其代替本轮候选。重置脚本改为 MySQL 交互询问，去掉全量初始化后多余的 003，已静态检查。该脚本面向本机默认库，本轮未运行它。

## 隔离部署与复查

两个隔离库均用临时库名替换 SQL 中的默认库名，并指定客户端默认库。新库用于全量测试，浏览器验收前仅在该临时库重新初始化。测试身份用随机口令和测试名称，指定教务管理课程 1，测试学期 2026-2027-1。独立 CATALINA_BASE 仅监听本机 19463，复制候选 WAR 到空 webapps。浏览器 Chromium 131.0.6778.33。下表结果来自[三端接口、启动记录及数据库查询](delivery-evidence/deployment.json)，时间戳为 UTC。calls 按时间、测试账号 ID、方法、路径、HTTP 状态排列。results 每阶段依次记录单据状态与版本、当前与正式分、本人公布编号与分数、审批状态及通知目的地。

| 场景 | 验收条件 | 实际结果与证据 |
|---|---|---|
| 新建与升级 | 新库能初始化，旧结构可逐步升级 | 通过。当前 schema + seed 得到 17 账号、11 成绩、4 课程。独立旧库用 507f486 的 schema 和 seed，依次执行 002–010。三项数量保持 17/11/4，对比新库无缺失表列名。未对所有约束逐一比对。 |
| 启动与分流 | 从统一登录入口按身份落页 | 通过。首次 HTTP 200，连接池建立。教师、学生、教务分别进入 dashboard、my-grades、registrar，登录均为 200。 |
| 录入与首次公布 | 暂存可刷新，确认才有正式分 | 通过。教师进入我的课程，录入 72 和 83。[暂存刷新](delivery-evidence/01-stage.png)后目标学生 72 / NULL，确认后版本 2、公布编号 1。[学生查分](delivery-evidence/02-student.png)为 72.0。 |
| 教师更正 | 能核对差异，待审不提前公布 | 通过。[解锁并预览](delivery-evidence/03-preview.png)后提交，版本 3、pending，正式分 72，无新增公布。 |
| 教务批准 | 产生新版本及对应通知 | 通过。[审批](delivery-evidence/04-approval.png)返回 200，版本 4、approved。学生点通知打开[公布记录 8](delivery-evidence/05-result.png)，72.0 → 88.5。 |
| 重启持久性 | 重启后新会话仍能查到原结果 | 通过。停止独立进程 31136，再启动 10656，首页 200。学生重新登录，[再次点击通知](delivery-evidence/06-restart.png)仍为 course=1、publication=8。批准后与重启后所查各字段完全一致。 |

## 移交与限制

- 移交 [README](../../README.md)、配置模板、[重置工具](../../tools/reset-db.cmd)、[任务登记册](../pm/tasks.md)、[漏录](practicality-round1.md)、[补齐](practicality-fill-completion.md)、[跨页](workspace-keyboard-pagination.md)、本报告及 delivery-evidence 和 retained 两个目录。另需包含尚未跟踪的[并发](concurrent-approval.md)、[回滚](late-approval-rollback.md)、[难度](difficulty-overall-acceptance.md)、[发布前](release-pretest-round1.md)和对应证据目录。
- 本轮只验证独立环境及演示数据。目标环境、真实存量库、升级库三端全流程、备份恢复、其他浏览器和完整越权矩阵仍待独立验证。全新种子未预置教务角色，不能仅凭种子演示审批。构建目录中的本轮 WAR 可供本机核对，清理前应另行保存需要交付的包并校验散列。
- 开发集成与交付占该维度 20%，折合项目总评 4 个百分点。可提供单人主线、版本核对、证据保存、可重复构建、测试、部署和重启记录。缺少多人并行开发、PR 评审合并与冲突解决凭据，当前工作区交付尚未形成远端版本。分数由老师评定。
