# 学生成绩更正通知直达正式公布版本验收

2026-12-15 在 Chromium 131.0.6778.33 中，从教师、教务、学生的正常登录入口验收。改动前后均使用临时 Tomcat 和独立 MySQL 库。两次获批更正均发生在开课 2（2026–2027 学年第 1 学期），并保留同课程代码的开课 1（2025–2026 学年第 2 学期）用于核对跳转。所有成绩和账号为测试数据。

| 场景 | 实测结果 | 截图 |
| --- | --- | --- |
| 第一次更正获批 | 从 72.0 更正为 88.5，成绩变更的学生收到「成绩更正已公布」，通知绑定本人的公布记录 4。另一名仍为 83.0 的学生仅保留首次成绩公布通知。 | [更正通知](correction-notification-evidence/09-correction-notice.png) |
| 第二次更正获批后点击第一条通知 | 自动切到开课 2 的学期，展开正式公布轨迹并聚焦记录 4。条目显示 72.0 → 88.5 和该次更正说明，页顶仍显示 91.0。 | [定位第一次更正](correction-notification-evidence/10-first-correction-target.png) |
| 第二次更正获批后点击第二条通知 | 自动聚焦同一开课的记录 10，显示 88.5 → 91.0 和第二次更正说明。页顶显示最新的 91.0。 | [定位第二次更正](correction-notification-evidence/11-second-correction-target.png) |
| 既有成绩通知 | 仍跳到 `my-grades.html?course=2` 的单科详情，正式公布轨迹保持原来的折叠状态。 | [旧通知落点](correction-notification-evidence/12-legacy-notice.png) |
| 同码不同学期、版本所属开课不匹配 | 两条新通知均落到开课 2 的正确学期。把开课 2 的记录 ID 放到开课 1 的链接，接口返回 HTTP 404。页面提示后显示本人开课 1 的 65.0。 | [开课不匹配](correction-notification-evidence/13-wrong-course.png) |
| 他人记录和未加入的开课 | 同班另一名学生直接请求他人的公布记录，接口返回 HTTP 404，页面只显示本人的 83.0。请求未加入开课的公布记录返回 HTTP 403。 | [本人可查看的成绩回退](correction-notification-evidence/14-foreign-student.png) |
| 不存在的记录 | 直接在合法开课链接指定不存在的记录，接口返回 HTTP 404，页面提示并保留该开课成绩。点击指向不存在记录的测试通知，则提示并回到本人全部科目成绩。 | [失效通知回退](correction-notification-evidence/15-stale-target.png) |
| 待审和驳回 | 待审时学生沿用最近一次正式成绩，没有新的更正公布通知。第三次申请被驳回后，仍有三条正式公布记录（72.0、88.5、91.0），学生当前成绩仍为 91.0，通知数量不变。 | [审批历史中的驳回](correction-notification-evidence/16-rejected.png) |
| 通知写入失败的回滚 | 第二次批准时，在独立库用临时触发器让更正通知写入失败。接口返回 HTTP 500，数据库中的成绩、公布记录、通知及待审状态均保持原值。撤除触发器后重试成功。 | [数据库快照](correction-notification-evidence/checks.json) |

## 前后操作步数

从通知详情已打开开始，到学生能看见本次正式公布的分数变化与说明为止。每次点击记一步。改前用旧 WAR 实际批准一次并测量，改后用新 WAR 分别点击两条更正通知。

| 版本 | 实测操作 | 步数 |
| --- | --- | ---: |
| 改前 | 点击「查看相关事项」，再手动展开「查看正式公布轨迹」。 [改前截图](correction-notification-evidence/00-baseline-two-clicks.png) | 2 |
| 改后 | 点击「查看相关事项」，系统自动展开轨迹并定位本次记录。 [改后截图](correction-notification-evidence/10-first-correction-target.png) | 1 |

改前的两步只统计点击，历史有多个版本时，仍需按说明或公布时间辨认。14 项浏览器验收检查、84 项 Maven 测试、JavaScript 语法检查和 WAR 构建均通过。隔离测试库已清理。

[改前原始操作记录](correction-notification-evidence/baseline.json) · [改后浏览器结果和数据库快照](correction-notification-evidence/checks.json)
