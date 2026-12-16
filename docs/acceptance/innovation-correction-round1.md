# 创新性第一轮实测：已公布成绩更正

2026-12-15 使用 Chromium 131.0.6778.33、当前项目 WAR、临时 Tomcat 和隔离 MySQL 库验收。教师、教务与学生使用各自专用账号从登录页进入，主要操作均通过页面完成。隔离库预置了两门同名、同代码 `COR-QA` 的不同学期开课。更正对象是 2026–2027 学年第 1 学期的开课 2、测试班成绩单 22、验收学生甲。开课 1 是 2025–2026 学年第 2 学期的定位对照，学生甲在该开课显示 65.0。

## 三角色实测结果

| 阶段 | 操作入口与观察结果 | 截图 |
| --- | --- | --- |
| 教师首次公布 | 「我的课程 → 课程工作台 → 最终确认」。学生甲初次公布 72.0，分数框转为只读。 | [首次公布后锁定](innovation-correction-evidence/01-teacher-locked.png) |
| 教师发起更正 | 「解锁改分 → 提交更正审批」。预览列出学生甲的 72.0 → 88.5，填写更正原因后提交，按钮显示「更正审批中」。 | [教师新旧差异](innovation-correction-evidence/02-teacher-diff.png) · [待审状态](innovation-correction-evidence/03-teacher-pending.png) |
| 学生在审批期间查看 | 从「我的课程与成绩 → 查看详情 → 查看正式公布轨迹」重新打开，仍看到 72.0，历史只有首次公布记录，站内未出现本次更正的公布通知。 | [学生待审期间只看到原结果](innovation-correction-evidence/04-student-while-pending.png) |
| 教务批准 | 「教务工作台 → 待审批更正 → 查看并审批」。核对同一条差异和教师原因，填写审批意见后执行「批准并公布」。审批历史显示「已批准并公布」及审批意见。 | [教务审批界面](innovation-correction-evidence/05-registrar-review.png) · [审批历史](innovation-correction-evidence/06-registrar-history.png) |
| 学生核对新结果 | 单科详情显示 88.5，正式公布轨迹保留 88.5 和 72.0，最新条目标出「总评由 72.0 变为 88.5」并显示教师的公布说明。教师刷新后也看到 88.5 且成绩单只读。 | [学生两次正式公布记录](innovation-correction-evidence/07-student-published-versions.png) |
| 实际通知去向 | 首次公布与更正获批后各有一条「课程成绩已公布」，标题和正文相同。分别点击「查看相关事项」，均进入 `my-grades.html?course=2`，自动选中正确学期的单科详情，显示最新 88.5。「查看正式公布轨迹」处于折叠状态，两条通知都未定位自己对应的历史条目。 | [更正后的通知](innovation-correction-evidence/08-approved-notification.png) · [实际落点](innovation-correction-evidence/09-notice-destination.png) |

MySQL 核对结果为待审时申请状态 `pending`、学生甲已公布分数 72.00，批准后申请为 `approved`、已公布分数 88.50，并保留版本 1 和 3 的正式公布记录。测试班另一名学生的分数保持 83.00。实测记录中的版本 2 对应解锁后的成绩单版本。原始核对结果已留存，临时数据库及 Tomcat 已清理。 [浏览器结果和数据库快照](innovation-correction-evidence/checks.json)

![学生端的 88.5 与 72.0 两次正式公布](innovation-correction-evidence/07-student-published-versions.png)

## 建议下一轮优先改进

**让更正通知直达本次正式公布记录。** 本轮两条通知已经准确命中开课，学生仍要手动展开轨迹并判断哪条记录对应通知。更正通知应能识别为更正获批，并直接打开、定位本次公布条目，让学生看到新旧分数和公布说明。

| 验收条件 | 可观察结果 |
| --- | --- |
| 获批后点更正通知 | 学生从「通知与申请」点击更正通知后，自动选中正确的开课与学期，展开正式公布轨迹并定位到本次条目。本例直接看见 72.0 → 88.5 和公布说明。 |
| 同一开课再更正一次 | 从两条更正通知进入时，各自定位到对应的正式公布记录。成绩页的当前分数仍显示最近一次正式结果。 |
| 旧通知或版本不可查看 | 没有版本目标的旧通知仍跳到原单科详情。版本已失效或不属于本人时显示提示，返回本人可查看的成绩入口，页面不显示待审或他人的记录。 |

本轮完成对照与现状验收，业务代码未修改。下一轮改进待确认。 [Moodle Gradebook 具名对照表](innovation-moodle-gradebook-comparison.md)
