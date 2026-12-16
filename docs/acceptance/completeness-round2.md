# 完整度第 2 轮验收｜暂存冲突后恢复并公布

**结论。** 旧页面的暂存请求被拒绝后，数据库保留先保存的成绩，旧页面仍可查看尚未保存的输入。教师按提示读取最新版、补录并暂存，最终正常完成首次公布。本轮未发现恢复路径中断，业务代码未修改。

## 验收环境

2026-12-15 使用当前源码构建的绩枢 1.0.0 WAR。浏览器为 Chromium 131.0.6778.33，服务端为独立 Tomcat 9.0.123 和 JDK 17.0.20.1，数据库为隔离 MySQL 8.4.9。WAR 的 SHA-256 为 `586beb394efe3586bb20e6bbf94c7af85dd3a8effccd0937d9f9a31f41dc42c8`。

同一任课教师通过两个独立浏览器会话，从登录页和「我的课程」进入同一张成绩单。验收课程为 `COMP-QA-CONFLICT`，教学班有两名学生，初始成绩为甲 72.0、乙 65.0。两份会话都加载了可编辑的版本 1。

## 操作、接口和数据库结果

| 阶段 | 浏览器动作与实际结果 | 接口和数据库核对 | 证据 |
| --- | --- | --- | --- |
| A 先暂存 | 会话 A 把甲改为 86.5 并点击「暂存」。 | `PUT /api/sheets/1` 返回 HTTP 200，版本由 1 升至 2，库中为甲 86.50、乙 65.00。 | [接口记录和数据库快照](completeness-round2-evidence/checks.json) |
| B 使用旧版本暂存 | 会话 B 把乙改为 91.5，页面弹出「保存未成功：数据已有更新」，输入框仍可看到 91.5。 | 请求携带旧版本 1，返回 HTTP 409 `VERSION_CONFLICT`。与 A 成功后的快照逐项比较，分数、成绩单版本、变更日志和公布记录均无变化。 | [冲突提示与保留的输入](completeness-round2-evidence/01-version-conflict.png) |
| B 读取最新版 | 点击「查看最新值」后出现覆盖未保存修改的提示。核对乙的 91.5，再点击「放弃修改并刷新」，看到甲 86.5 和乙原来的 65.0。 | 读取课程接口 HTTP 200，当前成绩单为版本 2。 | [刷新前提示](completeness-round2-evidence/02-refresh-warning.png) · [最新版保留甲的成绩](completeness-round2-evidence/03-latest-with-a-saved.png) |
| 恢复录入并暂存 | 在最新版重新录入乙的 91.5 并暂存。刷新后仍显示甲 86.5、乙 91.5。 | 暂存 HTTP 200，版本升至 3。数据库两条暂存成绩均在，正式公布记录仍为 0。 | [恢复后刷新](completeness-round2-evidence/04-recovered-after-refresh.png) |
| 最终确认 | 会话 B 完成首次确认并公布，两个分数框只读，暂存不可用。 | 确认 HTTP 200，成绩单为 `confirmed`、版本 4。审计日志有一次确认，两名学生各有一条正式公布记录。 | [公布后成绩单锁定](completeness-round2-evidence/05-confirmed-locked.png) |
| 学生退出重登查分 | 两名学生分别退出后重新登录，在「我的课程与成绩」看到本人正式成绩并展开公布轨迹。甲为 86.5，乙为 91.5。 | 两个学生各自的公布记录接口只返回一条正式结果，含本人分数和本次说明。冲突拒绝没有产生额外公布版本。 | [学生甲](completeness-round2-evidence/06-first-student.png) · [学生乙](completeness-round2-evidence/07-second-student.png) |

本轮 5 组浏览器检查、84 项 Maven 测试和 WAR 构建通过。隔离库和临时 Tomcat 已清理。 [原始验收记录](completeness-round2-evidence/checks.json)
