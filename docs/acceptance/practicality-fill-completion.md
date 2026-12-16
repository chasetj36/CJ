# 第一轮实用性跟进：最后一条补录暂存后的反馈

验收日期为 2026-12-15。使用当前 WAR、临时 Tomcat、独立 MySQL 库和测试教师账号，从登录页进入课程工作台验收。测试库已清理。

| 场景 | 实测结果 | 截图 |
| --- | --- | --- |
| 还有漏录 | 未录入筛选显示目标行；已保存的 0 分未被筛出；二班补完两条中的一条并暂存后，筛选保留，剩余一条继续显示。 | [还有漏录](../../target/practicality-fill-completion/01-还有漏录.png) |
| 填完尚未暂存 | 分数保留在原录入框，底栏为「还有修改未暂存」。 | [未暂存](../../target/practicality-fill-completion/02-填完但尚未暂存.png) |
| 暂存成功 | 显示「本班已全部录入」和「查看全部学生」；点击后返回当前班 8 人名单，0 分仍为 0，补录成绩刷新后仍在，另一班数据未受影响。 | [完成](../../target/practicality-fill-completion/03-暂存后本班已全部录入.png)、[回到全班](../../target/practicality-fill-completion/05-回到全班复核.png) |
| 暂存失败 | 两个会话保存同一班，旧版本实际返回 HTTP 409；保留原版本冲突弹窗、输入和筛选，冲突中的分数未入库。 | [冲突提示](../../target/practicality-fill-completion/06-暂存失败保留原提示.png)、[关闭提示后输入仍在](../../target/practicality-fill-completion/07-失败后输入仍在.png) |
| 搜索无结果 | 完成班级在未录入筛选下搜索虚构名字仍显示原搜索空结果；清除搜索后恢复完成提示。 | [搜索无结果](../../target/practicality-fill-completion/04-搜索无结果.png) |
| 空班与教务核定 | 无成员的课程沿用无学生空态。二班的教务核定缺考未算作漏录，其他应录成绩补齐后正常显示完成。 | [空班](../../target/practicality-fill-completion/08-空班.png) |

全量 84 项 Java/MySQL 测试及 WAR 构建通过。浏览器验收的操作数据和截图为专用测试数据。
