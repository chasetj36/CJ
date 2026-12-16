# 绩枢创新性整体验收｜答辩汇总

**实测结论。** 同一开课依次完成 72.0 首次公布、72.0 → 88.5 和 88.5 → 91.0 两次教务批准。第二次批准后，两条通知分别定位自己的正式公布记录，页顶都显示最新成绩 91.0。第三次申请驳回后仍保留三个正式版本。

2026-12-15 从当前工作区重新构建 WAR，使用 Chromium 131.0.6778.33、临时 Tomcat 和隔离 MySQL 验收。教师、教务、学生从登录页分流。本轮 9 组浏览器检查、84 项 Maven 测试和 WAR 构建通过，未发现阻塞项，业务代码未改动。浏览器记录附有 WAR 的 SHA-256 和数据库状态。 [本轮原始记录](innovation-overall-evidence/checks.json)

## 实测与证据

| 环节 | 本轮实测结果 | 证据 |
| --- | --- | --- |
| 教师首次公布与发起更正 | 从「我的课程」进入正确开课，首发 72.0 后锁定。解锁后可核对 72.0 → 88.5 的差异，填写原因并提交。 | [教师更正差异](innovation-overall-evidence/01-teacher-diff.png) |
| 待审时学生查看 | 首次待审时仍看到 72.0 和一条正式记录，第二次待审时仍看到 88.5 和两条正式记录。两个待审阶段都没有新增更正公布通知。 | [待审时的学生页面](innovation-overall-evidence/02-student-pending.png) |
| 教务连续批准两次 | 指定教务核对新旧分数、填写意见并批准，成绩依次变为 88.5 和 91.0。范围外教务看不到申请，提交审批返回 HTTP 403。 | [教务审批](innovation-overall-evidence/03-office-approve.png) · [数据库记录](innovation-overall-evidence/checks.json) |
| 第二次批准后点击两条通知 | 分别定位到 72.0 → 88.5 和 88.5 → 91.0，条目都显示该次公布说明。页顶始终为 91.0，自动选中 2026–2027 学年第 1 学期。 | [第一次更正落点](innovation-overall-evidence/04-first-notice.png) · [第二次更正落点](innovation-overall-evidence/05-second-notice.png) |
| 旧通知与权限边界 | 既有开课通知正常打开原单科详情。版本失效、开课不匹配或属于其他学生时返回 HTTP 404，未加入课程返回 HTTP 403。页面回到本人可查看的成绩。未改分的学生没有新更正通知。 | [权限回退](innovation-overall-evidence/06-permission-fallback.png) · [浏览器断言结果](innovation-overall-evidence/checks.json) |
| 第三次申请驳回 | 申请改为 96.0 被驳回。学生仍看到 91.0 和三个正式版本，通知数量不变。 | [驳回记录](innovation-overall-evidence/07-rejected.png) |

## 创新性评分权重与证据

创新性占总评 **15%**。以下是评分表的权重折算，实际得分由老师根据证据评定。

| 评分项 | 创新性内占比 | 折合总评 | 证据支撑 |
| --- | ---: | ---: | --- |
| 同类对照与落地改进 | 70% | **10.5 个百分点** | Moodle Gradebook 具名对照覆盖锁定、历史、审批、学生查看和通知。绩枢已实现更正通知直达版本，原流程实测 2 次点击，本轮两条通知各 1 次点击。 [官方对照表](innovation-moodle-gradebook-comparison.md) · [改前操作记录](correction-notification-evidence/baseline.json) · [本轮点击记录](innovation-overall-evidence/checks.json) |
| 选题差异化 | 30% | **4.5 个百分点** | 用高校教学班已公布总评说明设计取舍。教师提交差异，指定教务审批，待审和驳回期间保留已公布成绩。学生既能看到最新正式结果，也能追溯通知对应的历史版本。 [学生待审截图](innovation-overall-evidence/02-student-pending.png) · [旧版本与最新成绩同屏](innovation-overall-evidence/04-first-notice.png) |

点击数从通知详情已经打开开始，到看到对应的新旧分数与说明为止。原路径需点击「查看相关事项」和展开轨迹，本轮只需点击「查看相关事项」。点击数用于证明操作减少。

## 待核实与待复验

| 事项 | 当前证据边界 |
| --- | --- |
| Moodle Gradebook 对应能力 | 已核对 Moodle LMS 5.1 官方资料，课程总评的教务审批、本人历次正式版本和按版本通知直达仍待用 Moodle 实例核实。 |
| 部署环境与其他浏览器 | 本轮实测范围为当前 WAR、隔离 MySQL 和桌面 Chromium。答辩部署环境及其他浏览器待复验。 |
| 通知写入故障下的事务 | 第 2 轮已在独立库注入写入失败并确认整笔回滚，本轮重跑正常审批与驳回，未重复注入故障。 [第 2 轮回滚证据](correction-notification.md) |

## 创新性答辩演示（约 1 分钟）

| 顺序 | 屏幕动作 | 讲解词 |
| --- | --- | --- |
| 1 | 先展示 Moodle 具名对照表，再切到教师更正预览。 [具名对照](innovation-moodle-gradebook-comparison.md) · [教师预览](innovation-overall-evidence/01-teacher-diff.png) | 「我们用 Moodle Gradebook 的成绩锁定、变更历史和学生成绩报告作对照。绩枢这次重点解决高校已经公布的总评怎么改、学生怎么查。」 |
| 2 | 展示学生待审时的 72.0，再展示指定教务核对并批准的画面。 [学生待审](innovation-overall-evidence/02-student-pending.png) · [教务审批](innovation-overall-evidence/03-office-approve.png) | 「老师先确认新旧分数差异，再提交原因。教务批准前，学生仍然可以查到上一次正式公布的成绩。」 |
| 3 | 在第二次批准后的同一位学生页面，依次展示两条通知的落点。先指页顶的 91.0，再指蓝框里的历史分数与说明。 [第一条通知](innovation-overall-evidence/04-first-notice.png) · [第二条通知](innovation-overall-evidence/05-second-notice.png) | 「页顶都是最新的 91.0。第一条通知对应 72.0 改到 88.5，第二条对应 88.5 改到 91.0。两次更正都可以按各自的通知查回去。」 |
| 4 | 收尾时展示点击数对比。 [改前与改后记录](correction-notification.md#前后操作步数) | 「从已经打开的通知详情算起，原来要点两次，现在点一次就能看到本次的分数变化和公布说明。」 |

截图来自隔离环境的真实浏览器验收，数据为测试账号和测试成绩。
