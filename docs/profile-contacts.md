# 个人资料与联系方式变更提醒

更新：2026-11-16。用户确认增加性别、联系电话和电子邮箱，并通知当前任课教师。本文件覆盖早期个人信息页面“全部只读、只有四项”的说明。

## 使用方式

学生进入“个人信息”，基本信息展示姓名、性别、学号、当前班级、登录账号；联系方式展示电话和邮箱。未录入显示“未填写”。“编辑联系方式”使用居中对话框，允许本人修改或清空，关闭保留当前页未提交内容；成功保存后自动关闭并显示提醒教师人数。

性别与其他基本档案由教师在班级目录的“修改”中维护；学生可在“通知与申请→申请资料纠错”选择性别，请指定教师核对。教师可从学生行的“资料”查看最新联系方式，也可从变更通知的“查看相关事项”直接定位。

## 保存与通知规则

- PUT api/profile/contacts只接受本人会话，表单仅phone、email、version。不能指定其他学生、修改性别、姓名、登录名或课程分组。教师调用403。
- 联系方式可留空；电话允许7—15位数字和常用分隔符，总长不超过20；邮箱限254字符并校验格式。没有短信验证码、邮件发送或真实性验证。
- 以student.contact_version校验并发修改。冲突返回CONTACT_CHANGED，窗口可读取最新资料并保留输入，核对后再次保存。
- 实际变化才更新contact_updated_at及版本，通知course_member所关联课程的当前任课教师，DISTINCT teacher_id去重。无变化不更新时间、不发通知；没有任课教师时仍可保存。
- 学生行锁、资料更新、全部通知同一事务，任一步失败回滚。通知只含学生姓名、班级、变更字段及现有通知时间，不复制历史号码或邮箱。destination为student:<账号id>，教师页面转换为固定classes.html?studentId=...，详情读取最新数据。
- 教师班级目录延续现有共享学生目录权限，新增GET api/students/{id}；学生调用仍403。教师档案修改不触碰联系方式、联系版本、登录名、历史课程分组和成绩。

## 数据库与源码

student新增gender、phone、email、contact_updated_at、contact_version，原记录默认空/NULL/0。profile_request的ck_profile_field允许gender，其他约束保留。性别纠错支持男、女、未填写，审批前校验原值，防止覆盖更新后的档案。

增量脚本db/migrations/004_profile_contacts.sql用于既有库的一次升级；tools/UpgradeProfileContacts.java按元数据检查，支持幂等执行，并核对原始数据。schema.sql只同步新建库定义，本轮没有执行schema.sql、seed.sql或任何重置脚本。

主要源码：ContactProfileService、ProfileServlet、MyDao/MyProfile、StudentDao/StudentBrief、StudentServlet/ClassService/StudentForm、StudentExtensionService，以及profile.html、profile.js、profile.css、公共app.js/app.css、affairs.html/affairs.js。原文件备份在target/profile-contacts-before/。

## 验证与部署

Java共63项全部通过；新增10项覆盖去重通知、无变化、清空、无课程、格式及角色、陈旧版本、第二条通知失败时整体回滚、性别审批与冲突。数据库测试均使用事务回滚。

浏览器最终27组通过，逐一核验15学生及5教师；覆盖本人数据隔离、表单校验、草稿/焦点、提交中禁止关闭、读取/保存失败、并发冲突恢复、清空与无变化、性别申请、通知定位详情、320/390/768/1000/1440/1920宽度。最终模拟提交6次，无脚本错误。证据target/browser-review/profile-contacts-results.json和profile-contacts.cjs；真实空资料截图profile-contacts-live.png；交互与教师详情截图profile-contact-dialog.png、profile-teacher-detail.png使用模拟联系方式。

WAR已重新打包；最后仅更新源码注释，使用skipTests打包，63项测试报告仍为同轮完整构建结果。23个静态文件及编译类与展开部署哈希一致。

## 本轮测试事故及恢复

首轮浏览器测试使用**/api/profile*通配符，漏匹配带斜杠的profile/contacts，导致学生101实际保存一次测试号码、邮箱，版本变为1，2026-11-16 19:03:59生成5条教师提醒。第二轮加入写请求阻断后，未模拟请求被阻断；随后修正为完整API路径的显式处理，并对未识别写请求兜底中止。

tools/RecoverContactTest.java只在联系人值、版本、时间、5条通知内容及未读状态精确匹配时恢复本次误写。清理前快照target/profile-contacts-test-recovery-before.json；恢复学生电话/邮箱为空、版本0、联系方式更新时间NULL；原student.updated_at从target/teaching-allocation-before-1794753376914.json的已核对学生行恢复。只删除上述5条通知；账号、课程、成绩、原申请及其他通知逐表/逐行核对未变。恢复报告target/profile-contacts-test-recovery.json。

最终tools/VerifyProfileContacts.java只读核验15名学生原始列及创建/更新时间均与备份一致，新字段全部未填写、版本0，联系方式测试提醒剩余0。证据target/profile-contacts-final-data-check.json。后续实际学生填写后，不应再把“全部未填写”作为校验条件。

没有提交或推送，三份原始DOCX未改；S31/S33原遗留保持ready。
