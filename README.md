# 绩枢 · 高校成绩管理系统

**第三组课程项目** · [F1 封版验收](docs/visual-upgrade/F1-final-release.md) · [当前原型清单](docs/prototypes/当前版原型/页面清单.png) · [13 张页面图](docs/prototypes/当前版原型/)

绩枢支持教师按教学班录分、学生查询与复核、教务审批更正和核定考试结果。系统将暂存成绩与正式公布成绩分开，审批期间学生仍可查到原正式成绩。

[文档导航](docs/README.md) · [答辩环境](docs/visual-upgrade/D1-03-unified-delivery.md) · [验收报告](docs/visual-upgrade/B7-feedback-acceptance.md) · [开发约定](CONTRIBUTING.md)

![教师课程录分工作台](docs/visual-upgrade/D1-preview/initial.png)

## 按角色体验

| 角色 | 操作路径 | 实测截图 |
|---|---|---|
| 教师 | 看板 → 我的课程 → 选择教学班 → 分项试算或批量导入 → 暂存与确认公布 | [看板](docs/visual-upgrade/D1-preview/teacher.png) · [课程](docs/visual-upgrade/D1-preview/courses.png) |
| 学生 | 我的课程与成绩 → 单科详情 → 申请复核 → 查看答复与新成绩 | [成绩首页](docs/visual-upgrade/D1-preview/student.png) · [补考结果](docs/visual-upgrade/D1-preview/effective.png) |
| 教务 | 工作台 → 课程进度与截止管理 → 更正审批 → 考试核定与归档 | [工作台](docs/visual-upgrade/D1-preview/registrar.png) · [审批历史](docs/visual-upgrade/D1-preview/approved.png) |

## 统一运行环境

[现场操作卡](使用说明.md) · [D1-03 验收](docs/visual-upgrade/D1-03-unified-delivery.md)

使用本机 [8080 站点](http://127.0.0.1:8080/grade-keeper/index.html) 和 MySQL 3306 的 grade_keeper。根目录 01 启动、02 三角色独立窗口、03 安全下线、04 恢复。旧 D1 副本已封存。学生 stu001 至 stu030、教师 tea001 和 tea002、教务 adm001 和 adm002，共 34 个虚构账号。使用部署时设置的统一口令。

## 从源码建立同一套数据

需要 JDK 17、Maven 3.8+、MySQL 8.4、Tomcat 9（javax.servlet）。快捷入口使用 Windows PowerShell 5.1、Edge、可执行 java 命令和可写的 Tomcat 配置目录。以同一 Windows 用户运行脚本和 Tomcat。

1. 在项目根目录运行 `mvn package`。首次部署保持应用离线。已有项目先备份，切勿对运行目录执行 clean。
2. 用 MySQL 客户端连接本机 3306，运行 `SELECT @@port, @@server_uuid, @@datadir;` 并记录 UUID。确认 **grade_keeper 尚不存在**，从项目根执行 `SOURCE db/schema.sql;`。该脚本会重建表，已含 B7 的 student_note。不要再导入 db/seed.sql，后者仅用于独立开发测试实例。
3. 在用户主目录 .gradekeeper 下创建 db.properties。使用本机授权的数据库用户，保留凭据在仓库外。

```properties
db.url=jdbc:mysql://127.0.0.1:3306/grade_keeper?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
db.username=本机数据库用户
db.password=本机数据库口令
```

4. 在同一目录建立 UTF-8 的 cj.json，按实际情况修改路径、服务名及 UUID。local 选仓库外、仅本人可访问的全新目录。

```json
{"tomcat":"D:/APP/tomcat9","local":"D:/CJ-local/delivery","uuid":"填写上一步的实例 UUID","service":"MySQL84"}
```

5. 在 Tomcat 的 conf/Catalina/localhost/grade-keeper.xml 配置下列 Context，将路径替换成项目展开目录绝对路径，启用 Host autoDeploy。文件以 UTF-8 保存，若项目改名，先备份再同步修改 docBase（已下线时检查 conf/grade-keeper.off）。保留默认 8080，无需再复制 WAR 到 webapps。

```xml
<Context docBase="D:/XueXi/javaweb/绩枢/target/grade-keeper"><Manager pathname="" /></Context>
```

6. 从项目根在交互终端运行 `powershell.exe -NoProfile -ExecutionPolicy Bypass -File tools/unified.ps1 init`。输入符合系统策略的演示口令（建议至少 12 位，包含字母和数字）。工具仅向空表导入 db/demo.json，逐账号加盐哈希并核对所有行，生成本地 base.json、摘要和 reserve.json。自行在受保护的 local/accounts.txt 记录口令，勿提交或对外共享。若数据已成功写入但首次基准生成失败，修复路径问题、确认数据仍为初始状态后用 capture 代替 init，已有基准不会被重写。
7. 双击 02 并分别登录。04 输入 YES 后仅恢复项目表，备份为 local/before-时间.json。恢复失败时先确认事务结果，保留备份。如需回退，先确保应用已下线且无其他写入，在项目根运行以下 PowerShell 命令，替换文件名，然后用 01 重新挂载。

```powershell
$c = Get-Content "$HOME/.gradekeeper/cj.json" -Raw -Encoding UTF8 | ConvertFrom-Json
java -cp "target/grade-keeper/WEB-INF/classes;target/grade-keeper/WEB-INF/lib/*" tools/DemoData.java rollback $c.uuid "$($c.local)/before-时间.json" "$($c.local)/rollback-新时间.json"
```

仅限本机虚构数据演示。统一口令不能用于真实教学或公网环境。SQL 迁移参见 [数据库说明](db/README.md)。


## 测试与验收

- `mvn test` 运行默认测试。数据库集成测试需要显式开启。
- **仅在独立测试副本中（先在隔离实例载入 schema.sql 和 seed.sql）**，确认测试 JVM 的 `user.home` 指向隔离配置后执行 `mvn "-Dgk.integration=true" "-DargLine=-Duser.home=D:/isolated/qa" package`。依赖已缓存时可增加 `-o` 离线构建。
- [B6 回归记录](docs/visual-upgrade/B6-final-acceptance.md)中 85 项通过，含 63 项集成测试。[D1 实测记录](docs/visual-upgrade/D1-03-unified-delivery.md)覆盖三角色并行、受控离线演练和事务恢复。

## 目录导航

| 路径 | 内容 |
|---|---|
| [src/main/java](src/main/java/) | Servlet、业务服务、DAO、模型与公共组件 |
| [src/main/webapp](src/main/webapp/) | 三端页面、样式、脚本和图像 |
| [src/main/resources](src/main/resources/) · [src/test](src/test/) | 默认配置与自动化测试 |
| [db](db/README.md) | 建表、基础种子及增量迁移 |
| [tools](tools/README.md) | Windows 开发脚本、数据维护工具和项目管理辅助包 |
| [docs](docs/README.md) | [需求说明、用户故事与产品待办](docs/README.md#需求与原型)、原型、项目记录、验收报告和演示截图 |
| [pom.xml](pom.xml) | Maven 依赖、测试与 WAR 打包配置 |

本机的 `target/`、`登录资料/` 和工具缓存由 Git 忽略。旧版接口表、数据约束和历史交付说明见 [2026-12-16 项目说明](docs/acceptance/project-20261216.md)。
