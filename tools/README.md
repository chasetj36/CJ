# 开发与维护工具

[项目首页](../README.md) · [数据库说明](../db/README.md)

这些工具面向本地开发环境，部分路径与端口按原工作区配置。答辩使用[根目录 01–04](../使用说明.md)，调用 [unified.ps1](unified.ps1) 和 [DemoData.java](DemoData.java)。只在 33503 可丢弃的测试实例上设置 GK_TEST_PORT=33503 使用旧重建工具。历史账号工具改为交互读取口令，勿在答辩库运行。

| 用途 | 文件 |
|---|---|
| 启动与配置 | [open-app.cmd](open-app.cmd) 打开 8080 应用，[tomcat-setenv.bat](tomcat-setenv.bat) 提供 Tomcat 启动配置 |
| 前端开发 | [sync-web.cmd](sync-web.cmd) 同步静态资源，[dev-watch.ps1](dev-watch.ps1) 监听变更 |
| 初始化 | [reset-db.cmd](reset-db.cmd) 会重建数据库，仅适用于可丢弃的开发数据 |
| 课程分配 | `BalanceCourseData.java`、`ReassignTeaching.java` |
| 学生与资料 | `EnableStudentHome.java`、`UpgradeProfileContacts.java`、`VerifyProfileContacts.java`、`RecoverContactTest.java` |
| 账号维护 | `ExportLoginFiles.java`、`SetDemoPasswords.java` |
| 项目管理 | [MYAItool 辅助包](MYAItool/universal-ai-project-manager/README.md)，独立于应用构建 |

执行维护程序前先阅读文件中的参数说明并确认数据源。账号导出和密码重置涉及敏感信息，输出只保存在本机，避免提交到仓库。
