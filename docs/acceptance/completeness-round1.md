# 完整度第一轮验收｜教师建课至学生查分

**结论。** 2026-12-15 在隔离环境中，从正常登录入口用两门新课连续跑完同一条流程。两次均可建课、加入班级、建立成绩单、暂存、首次公布并由学生重新登录查分。

## 部署版本与数据来源

- 从当前工作区执行 `mvn -o '-Dgk.integration=true' package`，构建绩枢 1.0.0 的 `target/grade-keeper.war`，84 项 Maven 测试和 WAR 构建通过。实测 WAR 的 SHA-256 为 `ed97421090badd9d312835eeb9ca01e7ccab051239821f8683b87b6a2947afc1`。
- 按项目说明部署到独立、仅监听本机的 Tomcat 9.0.123，使用 JDK 17.0.20.1、隔离 MySQL 8.4.9 和 Chromium 131.0.6778.33。结构来自项目的 `db/schema.sql`，连接配置放在独立 Tomcat 的运行用户目录。 [项目部署说明](../../README.md#4-构建与部署)
- 测试库仅预置 1 名教师、1 个教学班和 2 名学生的账号与档案。验收开始时，课程、课程成员、成绩单、成绩行和公布记录均为 0。两门课的业务数据全部经正式页面生成。 [原始数据库快照](completeness-round1-evidence/checks.json)

## 实际操作与结果

两次分别新建 `COMP-QA-1` 和 `COMP-QA-2`，均为 2026–2027 学年第 1 学期，分别加入同一个 2 人测试班，各自形成独立的成绩单。

| 步骤 | 两次实测结果 | 证据 |
| --- | --- | --- |
| 登录、建课与编入班级 | 教师从登录页进入「我的课程 → 新建课程 → 进入课程 → 按班批量加入」，选中完整度验收班，结果均新增 2 人。随后按页面入口建立成绩单。接口返回的名单和数据库班级快照一致。 | [按班加入结果](completeness-round1-evidence/1-01-class-joined.png) |
| 录分、暂存和刷新 | 两张成绩单均录入 0 分和 83.5 分，暂存返回 HTTP 200。刷新后一条仍为 0 分，另一条仍为 83.5 分。库中 `score` 为 0.00 和 83.50，`published_score` 均为 `NULL`。 | [暂存后刷新](completeness-round1-evidence/1-02-draft-after-refresh.png) |
| 暂存期间学生查看 | 两名学生从登录页进入「我的课程与成绩」，只看到「未公布」。成绩接口返回 `published=false` 和空分数，正式公布记录查询返回空列表。 | [未公布的学生页面](completeness-round1-evidence/1-03-student-before-publish.png) |
| 教师首次确认公布 | 填写公布说明并执行「最终确认 → 确认公布」。保存成功后分数框只读、暂存及最终确认不可用。教师刷新后状态仍为 `confirmed`。 | [首次公布后锁定](completeness-round1-evidence/1-04-teacher-locked.png) |
| 学生查分、退出与重登 | 学生甲显示 0.0，学生乙显示 83.5。退出后原会话访问身份接口返回 HTTP 401。两人各自重新登录并展开正式公布轨迹，每人每课都看到一条属于本人的正式公布记录和对应说明。 | [0 分重登截图](completeness-round1-evidence/1-05-student-relogin.png) · [83.5 分重登截图](completeness-round1-evidence/1-06-student-relogin.png) · [第二门课复跑](completeness-round1-evidence/2-05-student-relogin.png) |

最终数据库有 2 门新课、4 条成员记录、2 张已确认的成绩单、4 条成绩和 4 条正式公布记录。8 组浏览器检查通过。测试库和临时 Tomcat 已清理。 [接口与数据库核对记录](completeness-round1-evidence/checks.json)

## 阻塞分级

| 类型 | 本轮结论 |
| --- | --- |
| 有替代路径的局部问题 | 未发现 |
| 关键步骤受限 | 未发现 |
| 核心流程中断 | 未发现 |

首轮自动化尝试在打开成绩单弹窗后遇到两个同名按钮，脚本未选定弹窗内的确认按钮。将验收脚本的点击范围限定到弹窗后，从空库完整跑通两门新课。业务代码未修改。
