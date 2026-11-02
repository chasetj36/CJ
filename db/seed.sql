-- ============================================================================
-- 绩枢 · 成绩管理平台   种子数据脚本
-- ----------------------------------------------------------------------------
-- 版本   1.0
-- 日期   2026-11-02
-- 目标   MySQL 8.4.9 / 数据库 grade_keeper
-- 用法   mysql -u root < db/seed.sql
-- 前置   先执行 db/schema.sql
-- ----------------------------------------------------------------------------
-- 数据来源说明：
--   · 软工2501 的 7 名学生姓名与学号、JAVA-WEB 的 4 条成绩、成绩单草稿状态
--     全部取自原型图 S03 / S15，与界面逐字一致。
--   · 软工2502（6 人）、软工2503（2 人）的姓名与学号在原型中未给出，
--     按同一命名规则补全，属于合成数据，可随时替换为真实名单。
--   · 软工2404 保持 0 人，用于验证空班级的边界表现。
-- ----------------------------------------------------------------------------
-- 统一初始口令：Init1234（8 位，含字母和数字，符合需求 4.3）
-- 口令哈希：PBKDF2-HMAC-SHA256，310000 次迭代，盐 gradekeeper2026!
--   种子数据全部账号共用同一盐，仅为便于本地初始化；
--   正式的学生账号由系统生成，必须一人一盐（见 S07 与 BR04）。
-- ============================================================================

USE grade_keeper;

SET NAMES utf8mb4;

-- 清空并按依赖倒序重置，保证脚本可重复执行
DELETE FROM change_log;
DELETE FROM grade;
DELETE FROM grade_sheet;
DELETE FROM course_member;
DELETE FROM course;
DELETE FROM student;
DELETE FROM account;
DELETE FROM clazz;

ALTER TABLE change_log    AUTO_INCREMENT = 1;
ALTER TABLE grade         AUTO_INCREMENT = 1;
ALTER TABLE grade_sheet   AUTO_INCREMENT = 1;
ALTER TABLE course_member AUTO_INCREMENT = 1;
ALTER TABLE course        AUTO_INCREMENT = 1;
ALTER TABLE student       AUTO_INCREMENT = 1;
ALTER TABLE account       AUTO_INCREMENT = 1;
ALTER TABLE clazz         AUTO_INCREMENT = 1;


-- ----------------------------------------------------------------------------
-- 1. 班级（4 个，人数分别为 7 / 6 / 2 / 0）
-- ----------------------------------------------------------------------------
INSERT INTO clazz (id, name, major, grade_year, class_no) VALUES
  (1, '软工2501', '软件工程', 2025, '01'),
  (2, '软工2502', '软件工程', 2025, '02'),
  (3, '软工2503', '软件工程', 2025, '03'),
  (4, '软工2404', '软件工程', 2024, '04');


-- ----------------------------------------------------------------------------
-- 2. 账号
-- ----------------------------------------------------------------------------
-- 教师 2 名：张伟是主用账号；李娜用于验证越权拦截（教师不能读写他人课程）
-- 学生 15 名：登录名＝学号，创建后不可改
INSERT INTO account (id, login_name, password_hash, role, display_name, must_change_pwd) VALUES
  (1, 'zhangwei', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'teacher', '张伟', 0),
  (2, 'lina',     'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'teacher', '李娜', 0),

  (101, '2026010101', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '陈晓阳', 0),
  (102, '2026010102', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '林思远', 1),
  (103, '2026010103', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '王雨桐', 1),
  (104, '2026010104', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '赵子墨', 1),
  (105, '2026010105', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '孙嘉怡', 1),
  (106, '2026010106', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '周浩然', 1),
  (107, '2026010107', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '吴欣悦', 1),

  (201, '2026010201', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '郑嘉豪', 1),
  (202, '2026010202', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '黄思琪', 1),
  (203, '2026010203', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '徐子涵', 1),
  (204, '2026010204', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '何俊杰', 1),
  (205, '2026010205', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '马晓彤', 1),
  (206, '2026010206', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '罗天宇', 1),

  (301, '2026010301', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '谢明轩', 1),
  (302, '2026010302', 'pbkdf2_sha256$310000$Z3JhZGVrZWVwZXIyMDI2IQ==$SrsaNPF62HqGj9uDOzz6m9Kx1nHRo1YGSP9g8PP85qw=', 'student', '高雨晴', 1);


-- ----------------------------------------------------------------------------
-- 3. 学生档案
-- ----------------------------------------------------------------------------
-- 陈晓阳（101）的 must_change_pwd 置 0，便于直接登录验证学生端页面；
-- 其余学生保持 1，用于验证首次登录强制改密流程（S28）。
INSERT INTO student (account_id, student_no, class_id, phone, email) VALUES
  (101, '2026010101', 1, '13800000101', '2026010101@stu.example.edu.cn'),
  (102, '2026010102', 1, '13800000102', '2026010102@stu.example.edu.cn'),
  (103, '2026010103', 1, '13800000103', '2026010103@stu.example.edu.cn'),
  (104, '2026010104', 1, '13800000104', '2026010104@stu.example.edu.cn'),
  (105, '2026010105', 1, '13800000105', '2026010105@stu.example.edu.cn'),
  (106, '2026010106', 1, '13800000106', '2026010106@stu.example.edu.cn'),
  (107, '2026010107', 1, '13800000107', '2026010107@stu.example.edu.cn'),

  (201, '2026010201', 2, '13800000201', '2026010201@stu.example.edu.cn'),
  (202, '2026010202', 2, '13800000202', '2026010202@stu.example.edu.cn'),
  (203, '2026010203', 2, '13800000203', '2026010203@stu.example.edu.cn'),
  (204, '2026010204', 2, '13800000204', '2026010204@stu.example.edu.cn'),
  (205, '2026010205', 2, '13800000205', '2026010205@stu.example.edu.cn'),
  (206, '2026010206', 2, '13800000206', '2026010206@stu.example.edu.cn'),

  (301, '2026010301', 3, '13800000301', '2026010301@stu.example.edu.cn'),
  (302, '2026010302', 3, '13800000302', '2026010302@stu.example.edu.cn');


-- ----------------------------------------------------------------------------
-- 4. 课程（4 门，张伟 3 门，李娜 1 门）
-- ----------------------------------------------------------------------------
-- 课程 1 对齐原型 S15：JAVA-WEB / JavaWeb应用开发 / 张伟 / 默认口径 100 分、1 位小数、60 分及格
-- 课程 4 归属于李娜且无成员，用于验证教师只能看到本人课程（BR02）
INSERT INTO course (id, code, name, teacher_id, max_score, decimal_places, pass_score) VALUES
  (1, 'JAVA-WEB', 'JavaWeb应用开发', 1, 100.00, 1, 60.00),
  (2, 'DB-PRIN',  '数据库原理',      1, 100.00, 1, 60.00),
  (3, 'DATA-STR', '数据结构',        1, 100.00, 1, 60.00),
  (4, 'NET-SEC',  '网络安全基础',    2, 100.00, 1, 60.00);


-- ----------------------------------------------------------------------------
-- 5. 课程成员（按加入时的班级分组）
-- ----------------------------------------------------------------------------
-- JAVA-WEB 4 人（软工2501 前 4 名）→ 对齐 S15 成员区
-- DB-PRIN  5 人（软工2501 前 5 名）
-- DATA-STR 2 人（软工2502 前 2 名）
INSERT INTO course_member (course_id, student_id, class_snapshot_id, joined_at) VALUES
  (1, 101, 1, '2026-09-08 08:30:00'),
  (1, 102, 1, '2026-09-08 08:30:00'),
  (1, 103, 1, '2026-09-08 08:30:00'),
  (1, 104, 1, '2026-09-08 08:30:00'),

  (2, 101, 1, '2026-09-08 08:35:00'),
  (2, 102, 1, '2026-09-08 08:35:00'),
  (2, 103, 1, '2026-09-08 08:35:00'),
  (2, 104, 1, '2026-09-08 08:35:00'),
  (2, 105, 1, '2026-09-08 08:35:00'),

  (3, 201, 2, '2026-09-09 10:00:00'),
  (3, 202, 2, '2026-09-09 10:00:00');


-- ----------------------------------------------------------------------------
-- 6. 成绩单（课程 × 快照班级）
-- ----------------------------------------------------------------------------
-- 单 1：JAVA-WEB / 软工2501 —— 草稿，对齐 S15
-- 单 2：DB-PRIN  / 软工2501 —— 已确认，version=5
--        版本演进：暂存(1) → 确认(2) → 解锁(3) → 改分(4) → 再确认(5)
--        用于验证 S20 只读态、S31 变更历史、S32 解锁改分
-- 单 3：DATA-STR / 软工2502 —— 草稿，成绩全未录入
INSERT INTO grade_sheet (id, course_id, class_id, status, version, confirmed_by, confirmed_at, created_at) VALUES
  (1, 1, 1, 'draft',     0, NULL, NULL,                  '2026-09-08 08:40:00'),
  (2, 2, 1, 'confirmed', 5, 1,    '2026-10-29 16:20:00', '2026-09-08 08:45:00'),
  (3, 3, 2, 'draft',     0, NULL, NULL,                  '2026-09-09 10:10:00');


-- ----------------------------------------------------------------------------
-- 7. 成绩行
-- ----------------------------------------------------------------------------
-- 单 1 的四条与 S15 逐格对齐：
--   陈晓阳 未录入(NULL) / 林思远 0.00 / 王雨桐 59.90 / 赵子墨 未录入
--   （原型里赵子墨输入框中的「60」是正在编辑、尚未暂存的内容，故库中为 NULL）
-- 单 2 的五条为已确认最终分数，其中林思远经解锁从 58.50 更正为 85.50
INSERT INTO grade (sheet_id, student_id, score, updated_by, updated_at) VALUES
  (1, 101, NULL,  NULL, '2026-09-08 08:50:00'),
  (1, 102, 0.00,  1,    '2026-10-26 14:05:00'),
  (1, 103, 59.90, 1,    '2026-10-26 14:06:00'),
  (1, 104, NULL,  NULL, '2026-09-08 08:50:00'),

  (2, 101, 90.00, 1, '2026-10-29 16:20:00'),
  (2, 102, 85.50, 1, '2026-10-29 16:20:00'),
  (2, 103, 78.00, 1, '2026-10-29 16:20:00'),
  (2, 104, 66.50, 1, '2026-10-29 16:20:00'),
  (2, 105, 92.00, 1, '2026-10-29 16:20:00'),

  (3, 201, NULL, NULL, '2026-09-09 10:15:00'),
  (3, 202, NULL, NULL, '2026-09-09 10:15:00');


-- ----------------------------------------------------------------------------
-- 8. 变更历史（单 2 的完整生命周期，对齐 BR17 / S31 / S32）
-- ----------------------------------------------------------------------------
-- 批次 1：首次暂存 5 条分数
-- 批次 2：最终确认
-- 批次 3：解锁，理由记录在 reason
-- 批次 4：更正林思远分数
-- 批次 5：再次确认
INSERT INTO change_log (course_id, class_id, sheet_id, batch_id, operator_id, action, target_student_id, old_value, new_value, reason, created_at) VALUES
  (2, 1, 2, 'seed0001-0000-4000-8000-000000000001', 1, 'stage', 101, NULL,    '90.00', NULL, '2026-10-28 09:12:00'),
  (2, 1, 2, 'seed0001-0000-4000-8000-000000000001', 1, 'stage', 102, NULL,    '58.50', NULL, '2026-10-28 09:12:00'),
  (2, 1, 2, 'seed0001-0000-4000-8000-000000000001', 1, 'stage', 103, NULL,    '78.00', NULL, '2026-10-28 09:12:00'),
  (2, 1, 2, 'seed0001-0000-4000-8000-000000000001', 1, 'stage', 104, NULL,    '66.50', NULL, '2026-10-28 09:12:00'),
  (2, 1, 2, 'seed0001-0000-4000-8000-000000000001', 1, 'stage', 105, NULL,    '92.00', NULL, '2026-10-28 09:12:00'),

  (2, 1, 2, 'seed0002-0000-4000-8000-000000000002', 1, 'confirm', NULL, 'draft', 'confirmed', NULL, '2026-10-28 09:30:00');

INSERT INTO change_log (course_id, class_id, sheet_id, batch_id, operator_id, action, target_student_id, old_value, new_value, reason, created_at) VALUES
  (2, 1, 2, 'seed0003-0000-4000-8000-000000000003', 1, 'unlock', NULL, 'confirmed', 'draft', '录入时把林思远的 85.5 误填为 58.5，需更正', '2026-10-29 15:40:00'),

  (2, 1, 2, 'seed0004-0000-4000-8000-000000000004', 1, 'update', 102, '58.50', '85.50', NULL, '2026-10-29 15:52:00'),

  (2, 1, 2, 'seed0005-0000-4000-8000-000000000005', 1, 'confirm', NULL, 'draft', 'confirmed', '2026-10-29 16:20:00', '2026-10-29 16:20:00');


-- ============================================================================
-- 灌数结果速查
--   班级 4 个：软工2501(7) / 软工2502(6) / 软工2503(2) / 软工2404(0)
--   账号 17 个：教师 2 + 学生 15
--   课程 4 门：JAVA-WEB(4人) / DB-PRIN(5人) / DATA-STR(2人) / NET-SEC(0人)
--   成绩单 3 张：2 草稿 + 1 已确认
--   成绩 11 条：其中 4 条为空值（未录入）
--   变更历史 9 条：覆盖暂存、确认、解锁、改分、再确认五种动作
-- ============================================================================
