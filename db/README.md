# 数据库脚本

[项目运行步骤](../README.md) · [维护工具](../tools/README.md)

| 场景 | 选择 |
|---|---|
| 新建空白开发实例 | 依次执行 [schema.sql](schema.sql) 和 [seed.sql](seed.sql) |
| 升级已有数据库 | 备份后比对当前结构，按编号执行 [migrations](migrations/) 中尚未应用的迁移 |
| 查看早期配套数据 | [扩展课程](additional-subjects.sql) · [学生首页](enable-student-home.sql) |
| 重置答辩演示 | 根目录 04，见[操作卡](../使用说明.md)。首次安装请按 [README](../README.md) 使用 schema.sql 与 demo.json。新结构包含 011 的 student_note |

**执行前检查目标实例。** 多个环境都使用 `grade_keeper`，库名相同不能证明连接正确。先核对 `SELECT @@port, @@datadir, @@server_uuid;`，确认已备份，再操作。

建表脚本会删除已有表，种子脚本会清理业务数据。已有数据库不要重新执行这两份脚本。新建库已包含当前结构，无需再顺序重放所有迁移。

## 迁移索引

| 编号 | 变更 |
|---|---|
| [002](migrations/002_reviews_notifications.sql) · [003](migrations/003_student_extensions.sql) · [004](migrations/004_profile_contacts.sql) | 成绩复核、通知、学生功能和联系方式 |
| [005](migrations/005_grade_leaderboard.sql) · [006](migrations/006_academic_terms.sql) | 班级成绩榜、课程学期 |
| [007](migrations/007_grade_components.sql) · [008](migrations/008_component_schemes.sql) | 分项权重、分项方案与成绩快照 |
| [009](migrations/009_registrar_workflow.sql) · [010](migrations/010_exam_assessments.sql) | 教务审批、考试记录与核定 |
| [011](migrations/011_correction_student_note.sql) | 成绩更正的学生可见说明，旧记录保留空值 |
