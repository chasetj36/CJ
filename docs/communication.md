# 站内通知与成绩复核

入口：教师、学生侧栏的“通知与成绩复核”；学生已公布成绩卡片也有申请入口。

学生仅可对本人已加入课程的已公布成绩提交 1–1000 字说明。
同一课程只允许一条待处理申请；教师答复后可再次申请。
申请记录保存申请时的已公布分数，教师解锁后的草稿不会出现在申请中。
任课教师可查看并答复自己的申请，答复不可重复提交，也不会自动修改成绩。
实际改分沿用工作台的解锁、保存、重新确认流程。

成绩最终确认、学生提交申请、教师答复时生成站内通知。
通知与对应业务操作在同一事务内提交，失败一起回滚。
通知仅本人可读和标记；列表显示最近 200 条，全部标为已读会覆盖更早通知。
此次升级不补发升级前的成绩公布通知。页面通过刷新读取最新消息。

## 已有数据库升级

执行 db/migrations/002_reviews_notifications.sql，再部署新 WAR。
脚本仅创建 grade_review、notification 两张表，可以重复执行，不重置已有业务表。
本地本次已完成升级。不要使用 tools/reset-db.cmd 来升级已有数据库。

全新初始化使用 db/schema.sql；其中已包含两张新增表。

## 接口

- GET /api/reviews：当前学生自己的申请，或当前任课教师负责的申请。
- POST /api/reviews：学生提交 {courseId,message}。
- POST /api/reviews/{id}/reply：任课教师答复 {message}。
- GET /api/notifications：本人最近 200 条通知、总数和未读数。
- POST /api/notifications/{id}/read：本人单条标为已读。
- POST /api/notifications/read-all：本人全部标为已读。

## 验证

mvn -o test 运行默认单元测试。
mvn -o test "-Dgk.integration=true" 同时运行数据库集成测试。
集成测试在独立事务中创建临时课程、成员、成绩和复核记录，结束后回滚。
需要先执行增量建表脚本并提供可用的本地 MySQL 配置。
浏览器流程结果存于 target/browser-review/communication-results.json。
