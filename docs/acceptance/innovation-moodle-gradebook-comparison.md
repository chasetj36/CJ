# Moodle Gradebook 与绩枢的已公布成绩更正对照

2026-12-15 复核 Moodle LMS 5.1 官方文档，并用当前绩枢版本从正常页面入口重跑同一开课连续两次更正。Moodle 能力以官方文档为依据，未搭建 Moodle 实例。官方资料未确认的能力标为「待核实」。

| 对照维度 | Moodle Gradebook（Moodle LMS 5.1） | 绩枢（GradeKeeper）实测 |
| --- | --- | --- |
| 成绩锁定 | 支持锁定成绩或评分项，也可指定锁定日期。锁定会阻止活动模块更新成绩，并禁用评分报表中的快速评分。锁定与隐藏分别设置。 [Grade locking](https://docs.moodle.org/501/en/Grade_locking) | 教师首次公布后成绩单只读，确认解锁后可编辑。提交后显示「更正审批中」，教务批准公布后成绩单重新锁定。 |
| 变更历史 | 教师可按学生、评分项、评分人和日期查询记录，可仅看修订并导出。站点可以配置历史保留期或关闭历史。 [Grade history](https://docs.moodle.org/501/en/Grade_history) | 教师提交前和教务审批时均可查看新旧分数。教务审批历史保留处理意见，学生的正式公布轨迹保留 72.0、88.5、91.0 三个总评版本及公布说明。 |
| 审批过程 | Assignment 活动的评分流程支持复核、准备发布和发布。Gradebook 是否原生支持已公布课程总评由教师提交、指定教务批准后再公布，**待核实**。 [Assignment settings](https://docs.moodle.org/501/en/Assignment_settings#Marking_(grading)_workflow) | 在指定教务的开课中，教师提交差异和更正原因，范围内教务核对并批准。范围外教务审批返回 HTTP 403；驳回后不生成公布版本和更正通知。 |
| 学生可看到的结果 | User report 显示本人当前课程的评分项、可配置权重、可选教师反馈和总评。待审期间是否保留原总评，以及学生是否能查阅本人历次正式公布版本，**待核实**。 [User report](https://docs.moodle.org/501/en/User_report) | 首次待审显示 72.0，第二次待审显示 88.5。第二次获批后页顶显示最新 91.0，学生仍可查阅两次更正及各自说明。 |
| 更正通知直达版本 | Assignment 官方文档说明教师可在评分后通知学生。课程总评更正通知能否直接定位该次正式公布版本，**待核实**。 [Assignment settings · Notifications](https://docs.moodle.org/501/en/Assignment_settings#Notifications) | 第 2 轮已落地。两条更正通知各自打开指定开课、学期和历史条目。以通知详情已打开为起点，到看见本次变动与说明为止，实测从 **2 次点击降为 1 次**。 [改前与改后步骤](correction-notification.md) · [本轮重跑](innovation-overall-acceptance.md) |

**绩枢的场景差异**是把教学班已公布总评的更正、指定教务审批、待审保留原成绩和学生按次追溯串成一条流程。

[第一轮三角色验收](innovation-correction-round1.md) · [整体答辩验收汇总](innovation-overall-acceptance.md)
