# 交接记录 — GK-CJ-2026

As of: 2026-11-09T14:01+08:00
Revision: 11（8 项异常补测全部通过，S32 补上第五条；--text 修复已同步并复验）
Objective: 完成「绩枢」33 条用户故事的服务端实现与实测，交付课程作业
Authoritative records:
- 需求与验收：唐俊+轻量需求说明 / 用户故事清单 / 产品待办列表（三份 docx，改动需授权）
- 视觉：原型图片/ 32 张（1440×900 画布，与视口 1:1）
- 状态：docs/pm/tasks.md（唯一权威）
- 决策与风险：docs/pm/risks-decisions.md
- 技术与环境细节：.workbuddy/memory/PROGRESS.md 与 2026-11-0x.md 日志
- 提交规范：CONTRIBUTING.md

## 一、项目是什么

JavaWeb 课程作业，教师端 + 学生端成绩管理系统「绩枢」（GradeKeeper）。
软工 2501 班唐俊，学号 24068240234，仓库 GitHub chasetj36/CJ。
技术栈：原生 HTML/CSS/JS（8 页，app.js 约 2950 行）+ Servlet + HikariCP + MySQL 8.4，
JDK 17 + Tomcat 9 + Maven，9 张表，12 个 Servlet。
业务主线：建班级 → 加学生 → 建课程 → 加入成员 → 建成绩单 → 录分暂存 → 最终确认
→ 学生查分 → 解锁更正 → 重新确认。

## 二、已完成成果（证据等级见 tasks.md）

已验收 33 条：S01—S33 全部（2026-11-08 17:55 补上 S27，并复测 S18、补点 S15）。
待验收 0 条。未实现 0 条。看板假数据已在 2026-11-08 退场，MOCK 在看板页不再被引用。
工程任务已全部关闭（T-04 推送、T-05 README、T-07 构建目录清理、T-08 入库决策）。
T-05 于 2026-11-08 18:35 完成：README.md 223 行，接口表逐条对着 Servlet 的
注解与方法核过，正文不含明文口令。

2026-11-09 交付前自检（docx 原文逐条对 tasks.md）：编号 S01—S33 两边全对齐，
33 条优先级全为"必须"，无缺号无重复。但 done 只表示逐条实测过，不等于每条 docx
的每个异常分支都测过 —— S21 缺 2 项、S22 缺 2 项、S32 缺 4 项，共 8 项只有间接证据。
当时写进三条的"下一步"列，状态不降级。

2026-11-09 14:01 补测完成：上述 8 项全部实测通过，S32 另补第五条异常
（解锁只影响本班，其余班状态与版本不变），三条"下一步"已改回"无"。明细见 tasks.md 顶部。
S32 原文五条异常、上一轮记成四条，本轮已补齐 —— docx 的异常列要按分号逐条数，不要目测。

已落地的关键机制：
- AuthFilter 角色分流 + 强制改密拦截；教师/学生越权分别 403
- 一笔事务贯穿：建学生（账号+档案+归属）、改学生、删学生、暂存（分数+版本号+change_log+汇总重算）
- 乐观锁版本号，冲突 409 VERSION_CONFLICT；确认后写 published_score 冻结公布分
- 解锁退回草稿但保留 confirmed_by/at；变更历史 LEFT JOIN 保留整单级记录
- 删除课程/班级均带 NOT EXISTS 三重门槛，409 时说明引用类型与条数
- 按班批量加入（S15）：事务内按 student.class_id 现取名单、快照写加入时的班级；
  重复加入与本班已确认一律计为"跳过"，不整笔拒绝；一次请求可带多个班并分班回报计数
- 单独加入（S16）：同一接口的 studentId 分支，判定顺序为"学生不存在 404 → 已在本课 409
  重复 → 该班已确认 409"；搜索走 GET /api/students，结果保留已在课程的人并打标签，
  否则"再次添加提示重复"这条验收无处触发
- 移出成员（S17）：DELETE /api/courses/{id}/members/{studentId}，判定顺序为
  "课程 404 → 非本人 403 → 不在本课 404 → 该班已确认 409 → 已有成绩 409 → 删"；
  "有成绩"按 score 或 published_score 非空判定（0 分算成绩，NULL 才是未录入）；
  移走本组最后一人时连带删掉那张空成绩单，删除语句带 draft + 无非空分数三重条件，
  因为 grade 挂 ON DELETE CASCADE
- 看板（S25/S30）：GET /api/dashboard 一条 SQL 按 teacher_id 聚合到"课程 × 加入时班级"，
  课程级数字由班级行相加得出，两级同源同口径（BR13）；不及格按该课自己的 pass_score 判，
  未录入（score 为 NULL）只计未录，0 分算成绩；返回体不含任何分数值；
  待录入口径是"存在未确认的班"，与"还有未录入的人"分开成两句文案
- 看板前端不留 MOCK 兜底：接口失败直接显示失败原因，宁可没有数字也不给假数字

验证说明：S15（11-06 21:39）、S16（11-06 21:53）、S17（11-06 22:11）与
S25/S30（11-08 17:0x—17:2x）都是当场起服务实测的，S16、S17、S25/S30 另在真实浏览器里
点过界面；其余 26 条 V1 证据仍来自 .workbuddy/memory 的历次记录。
本轮已确认：mvn -o -q package -DskipTests 退出码 0；war 与 target/grade-keeper 的静态 md5 一致；
两轮实测后都执行过 tools\reset-db.cmd，九表回到基线。
git 工作区仍为 main 领先 origin/main 2 个提交（3c5d60b、e7a31dc）。未跟踪项有三类：
MYAItool/、docs/，以及 S15—S18 新增的 5 个文件（CourseMembersForm、MemberJoinResult、
StudentSearchHit、DashboardRow、DashboardServlet）；已改但未提交的源文件 9 个。

## 三、当前工作与阻碍

1. 功能上已无未实现、也未验收的故事（33/33 done）。成员三个入口（S15/S16/S17）、
   工作台三种形态（S27）与看板（S25/S30）都已打通并实测，主链路不再依赖种子或假数据。
2. 口径已六次更正，后续一律先读原文再动手：S15 的重复/已确认是按班计数而非整笔拒绝；
   S16 的判定顺序是"不存在 → 重复 → 已确认"；S17 是"锁定 → 成绩"；
   S25 的不及格按课程自己的 pass_score 判且草稿分数也算；S30 的待录入是"存在未确认的班"；
   S27 的失败态不能落成空态（读不到名单与课程是空的，是两件事）。
3. 原型与数据的三处差异，均为数据模型不支持，已如实记录未擅自编造：
   - S16 原型「（转入前为原班级）」：student 表只存当前 class_id，不留转班历史；
   - 看板课程图标原型按类型给图形：course 表没有类型字段，改用代码前两位文字；
   - 看板人数 pill 原型有颜色区分（未录橙、不及格红），实现统一用默认底色，本轮未改。
4. 推送（T-04）已于 2026-11-08 18:03 完成：git push origin main，2b3c35c..fa96bdd，
   三个积压提交（3c5d60b、e7a31dc、fa96bdd）一起上远端，rev-list origin/main..HEAD 为 0。
5. docs/ 与 MYAItool/ 已随 fa96bdd 入库（唐先生选择"三个都入库"），不再有未跟踪残留；
   docs/pm 四份仍是唯一权威记录，改动照旧先在 tasks.md 落状态。
6. 环境：8080 由唐先生手工启动（open-app.cmd）后实测；agent 内拉起的进程会在回合结束被回收。

## 四、下一步可执行动作

故事与工程任务都已清账，剩下的都是可选项：
1. 若继续动界面：app.css 的 --text-1 已改为 --text，并已同步、浏览器复验生效（染色法）
2. 课程作业交付前的自检做过两轮（编号对齐 + 8 项异常补测），若要再核，重点放在
   BR01—BR20 与代码的对应
3. db.properties 里的数据库口令是明文且已入库（仓库为私有），要长期使用应改读环境变量
4. 改静态文件后必须跑 tools\sync-web.cmd —— 构建目录才是 Tomcat 的 docBase，
   不跑等于改了没生效（本轮 CSS 就踩在这里）

## 五、续接时必须先做的检查

1. 读 docs/pm/tasks.md 的状态列，不要用 PROGRESS.md 的历史数字（旧版 26 条是错的）
2. git status 与 git log --oneline -3 对齐，确认是否已推送
3. netstat 查 8080；无监听就请唐先生双击 tools\open-app.cmd，不要在 agent 内起服务
4. 复位数据：tools\reset-db.cmd（执行前需征得同意，脚本内含口令会被审批拦截）
5. 改静态跑 tools\sync-web.cmd；改 Java 跑 mvn -o -q package -DskipTests，热重载等 15—20 秒
6. 种子基线：account 17 / student 15 / clazz 4 / course 4 / course_member 11 /
   grade_sheet 3 / grade 11 / change_log 9 / grade_summary 3
7. 成员接口有两个入口，都在 POST /api/courses/{id}/members 上，请求体二选一：
   - 批量：{"classIds":[1,2]} → {added, skipped, memberCount, results:[{classId, className,
     added, skipped, locked, reason}]}；空选 400、班级不存在 404、非本人课程 403；
     已确认班返回 locked=true 且整班计入 skipped
   - 单个：{"studentId":105} → {added, skipped, memberCount, studentId, studentNo,
     displayName, classId, className}；学生不存在 404、已在本课 409 DUPLICATE_MEMBER、
     该班已确认 409 GROUP_CONFIRMED、studentId<=0 400、两者同时给 400
   搜索：GET /api/students?keyword=&courseId=，返回 [{accountId, studentNo, displayName,
   classId, className, inCourse}]，最多 20 条；缺 courseId 400、非本人课程 403、
   关键词为空返回空数组（不发 SQL）。
   - 移出：DELETE /api/courses/{id}/members/{studentId}，无请求体 → {courseId, studentId,
     displayName, classId, className, memberCount, groupMemberCount, sheetRemoved}；
     课程 404、非本人 403、学生不在本课 404、该班已确认 409 GROUP_CONFIRMED、
     已有成绩 409 HAS_SCORE、id <= 0 或非数字 400。判定顺序锁定在前、成绩在后。
8. 看板接口：GET /api/dashboard，只读，教师专用（学生 403、未登录 401）。
   - 不带参数统计本人全部课程；带 ?courseId=N 只统计这一门（不存在 404、非本人 403、非数字 400）。
   - 返回 {summary:{courseCount, pendingCount, confirmedSheetCount, draftSheetCount},
     courses:[{id, code, name, memberCount, enteredCount, missingCount, failedCount,
     progress, sheets:[{classId, className, sheetId, status, memberCount, enteredCount,
     failedCount}]}], pending:[{courseId, code, name, missingCount, unconfirmedCount, hint}]}。
   - 不含任何分数值；progress 在 0 人课程上取 0，不出 NaN。
   - 前端：接口失败显示"看板加载失败：<原因>"，不用 MOCK 兜底；courseCount=0 时切
     #dashEmpty 整页空态（原型 S11），隐藏统计卡与空表格。
9. 项目管理技能已装用户级 C:/Users/21839/.workbuddy/skills/universal-ai-project-manager/
   （21 个文件），2026-11-06 21:26 用 Skill 工具调用成功，返回的 base directory 指向该路径。
   项目级 .workbuddy/skills/ 下的同名副本仍在，但不会被运行时索引，不要当成生效版本。
10. 工作台三种形态（S27）：有成员 → #wsBody 两栏；无成员 → #wsEmpty；读不出来 → #wsFail。
   三者互斥，由 renderWorkspace 里 showBody / showEmpty / showFail 统一切换；
   reloadGroup 在移出最后一名成员后也走 showEmpty（后端会连空分组一起清掉）。
   CSS 上必须写 .ws-empty[hidden] 与 #wsBody[hidden] 的 display:none —— 两者都是 flex，
   只加 hidden 属性收不起来。空态版式数值见 tasks.md 2026-11-08 17:55 第 2 条。
   成绩区搜索 0 命中时插入 #gradeNoHit 一行空结果（colspan=3，无 input、无 data-no，
   不进 collectRows），条件消失即移除。

## 六、验证方法与禁忌

测试账号与口令不入文档，按 tools/reset-db.cmd 与 2026-11-06 日志的约定取用。
含口令的操作：登录体写临时 json 用 curl -d @file；MySQL 用 --defaults-extra-file；
浏览器用 curl 拿 JSESSIONID 后注入 cookie，不在页面里填口令。用完即删临时文件。
种子学生 must_change_pwd=1，造场景前先置 0，否则登录会被送去 account.html。
造"无成员课程"最省事的办法是用教师账号 POST /api/courses 新建一门，天然零成员。

判断完成的标准：接口返回正确不算完，要查库确认明细与 change_log 同步，
页面尺寸要按原型量（画布 1440×900 与视口 1:1，量出的像素直接用）。
失败态用 page.route 把接口拦成 500 来造，不要靠改后端代码。

## 七、Closure

状态：open（功能已完成、已推送，收尾中）。
33 条故事全部按验收口径计为 done（33/33 = 100%），无待验收项。
代码与记录已推送 GitHub chasetj36/CJ，main 为 fa96bdd（2026-11-08 18:03）。
不归档、不发布、不通知他人。
