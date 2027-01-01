-- ============================================================================
-- 绩枢 · 成绩管理平台   数据库结构脚本
-- ----------------------------------------------------------------------------
-- 版本   1.0
-- 日期   2026-11-02
-- 目标   MySQL 8.4.9 / InnoDB / utf8mb4 / utf8mb4_0900_ai_ci
-- 用法   mysql -u root < db/schema.sql
-- 说明   本脚本会先删除同名表再重建，仅供开发期使用，不要用于生产环境
-- ----------------------------------------------------------------------------
-- 与需求文档的对应关系：
--   九项领域概念 → clazz / student / course / course_member / grade_sheet /
--                  grade / change_log，外加 account 与录分口径（并入 course）
--   BR03 唯一性      → 各表 UNIQUE 约束
--   BR05 历史分组稳定 → course_member.class_snapshot_id
--   BR08 空值不等于 0 → grade.score 允许 NULL
--   BR12 并发保护     → grade_sheet.version（乐观锁）
--   BR17 变更留痕     → change_log 只增不改不删
--   BR20 录分口径     → course.max_score / decimal_places / pass_score
--   BR13 统计口径     → grade_summary（缓存表，由存储过程从明细重算，随时可重建）
-- ============================================================================

CREATE DATABASE IF NOT EXISTS grade_keeper
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE grade_keeper;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 按依赖倒序删除，便于反复执行
DROP PROCEDURE IF EXISTS sp_refresh_grade_summary;
DROP PROCEDURE IF EXISTS sp_refresh_all_grade_summary;
DROP TABLE IF EXISTS profile_request;
DROP TABLE IF EXISTS grade_publication;
DROP TABLE IF EXISTS grade_correction;
DROP VIEW IF EXISTS grade_effective;
DROP TABLE IF EXISTS grade_exam_decision;
DROP TABLE IF EXISTS grade_exam_attempt;
DROP TABLE IF EXISTS grade_review;
DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS change_log;
DROP TABLE IF EXISTS grade_summary;
DROP TABLE IF EXISTS grade;
DROP TABLE IF EXISTS grade_sheet;
DROP TABLE IF EXISTS course_member;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS student;
DROP TABLE IF EXISTS account;
DROP TABLE IF EXISTS clazz;

SET FOREIGN_KEY_CHECKS = 1;


-- ----------------------------------------------------------------------------
-- 1. clazz 班级
-- ----------------------------------------------------------------------------
-- 业务规则：班级名称全局唯一（BR03）；改名不影响已有课程分组与成绩（BR05）。
-- 不同学校的班级命名规则不同，因此专业、年级、班号三项均可空：
-- 有编码体系的学校填满，没有的学校只填 name，name 始终是唯一标识与默认显示值。
CREATE TABLE clazz (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  name        VARCHAR(50)     NOT NULL                COMMENT '班级显示名，如「软工2501」，全局唯一',
  major       VARCHAR(50)     NULL                    COMMENT '专业名称，可空；无编码体系的学校留空',
  grade_year  SMALLINT        NULL                    COMMENT '年级，如 2025，可空',
  class_no    VARCHAR(20)     NULL                    COMMENT '班号，如 01，可空',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_clazz_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '班级';


-- ----------------------------------------------------------------------------
-- 2. account 账号（教师与学生共用，靠 role 区分）
-- ----------------------------------------------------------------------------
-- 教师登录名＝姓名全拼，学生登录名＝学号；两者全局唯一且创建后不再改变（BR03）。
-- 只存哈希不存明文。哈希格式：pbkdf2_sha256$迭代次数$盐(base64)$派生值(base64)
-- 使用 JDK 自带的 PBKDF2WithHmacSHA256，无第三方依赖。
CREATE TABLE account (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  login_name      VARCHAR(50)     NOT NULL                COMMENT '登录名：教师=姓名全拼，学生=学号；创建后不可改',
  password_hash   VARCHAR(200)    NOT NULL                COMMENT 'PBKDF2 哈希串，格式 pbkdf2_sha256$iter$salt$hash',
  role            VARCHAR(10)     NOT NULL                COMMENT '角色：teacher / student',
  display_name    VARCHAR(50)     NOT NULL                COMMENT '姓名',
  must_change_pwd TINYINT(1)      NOT NULL DEFAULT 1      COMMENT '1=仍需修改初始口令，0=已完成（BR16）',
  created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_account_login (login_name),
  KEY idx_account_role (role),
  CONSTRAINT ck_account_role CHECK (role IN ('teacher', 'student', 'registrar'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '账号，教师与学生共用';


-- ----------------------------------------------------------------------------
-- 3. student 学生档案（与 account 一对一）
-- ----------------------------------------------------------------------------
-- student_no 与 account.login_name 是两个独立字段：
-- 学号允许修改，登录名创建后永不改变，仅创建时取值相同（需求 4.3）。
-- 档案新增性别，以及学生本人可维护的电话与邮箱。
CREATE TABLE student (
  account_id  BIGINT UNSIGNED NOT NULL                COMMENT '主键兼外键，指向 account.id',
  student_no  VARCHAR(20)     NOT NULL                COMMENT '学号，全局唯一，可修改',
  class_id    BIGINT UNSIGNED NOT NULL                COMMENT '当前所在班级；转班只改这里，不动历史分组',
  gender VARCHAR(10) NOT NULL DEFAULT '' COMMENT '性别，空表示未填写',
  phone VARCHAR(20) NOT NULL DEFAULT '' COMMENT '学生本人维护的联系电话',
  email VARCHAR(254) NOT NULL DEFAULT '' COMMENT '学生本人维护的电子邮箱',
  contact_updated_at DATETIME NULL COMMENT '最近联系方式变更时间',
  contact_version INT NOT NULL DEFAULT 0 COMMENT '联系方式并发版本',
  created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (account_id),
  UNIQUE KEY uk_student_no (student_no),
  KEY idx_student_class (class_id),
  CONSTRAINT fk_student_account FOREIGN KEY (account_id) REFERENCES account (id) ON DELETE CASCADE,
  CONSTRAINT fk_student_class   FOREIGN KEY (class_id)   REFERENCES clazz (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '学生档案，一对一挂在账号上';


-- ----------------------------------------------------------------------------
-- 4. course 课程（含录分口径，故不单设设置表）
-- ----------------------------------------------------------------------------
-- 口径三项与课程一对一，拆表只会多一次 join，直接作为课程列（BR20）。
-- 修改口径只影响新录入的校验，不回写已有分数。
CREATE TABLE course (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  code           VARCHAR(20)     NOT NULL                COMMENT '课程代码，2-20 位大写字母/数字/连字符，同一学期内唯一，可改',
  name           VARCHAR(100)    NOT NULL                COMMENT '课程名称，1-100 字符，可改',
  teacher_id     BIGINT UNSIGNED NOT NULL                COMMENT '归属教师，创建后不可改',
  max_score      DECIMAL(6,2)    NOT NULL DEFAULT 100.00 COMMENT '分数上限，正数，且不低于已保存分数的最大值',
  decimal_places TINYINT         NOT NULL DEFAULT 1      COMMENT '小数位数，0-2；只影响新录入校验',
  pass_score     DECIMAL(6,2)    NOT NULL DEFAULT 60.00  COMMENT '及格线，0 到分数上限之间；仅用于教师端统计',
  created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  usual_weight   TINYINT UNSIGNED NOT NULL DEFAULT 40 COMMENT '分项成绩的默认平时权重',
  component_scheme JSON NULL COMMENT '自定义分项方案，空值沿用平时与期末',
  registrar_id BIGINT UNSIGNED NULL,
  entry_deadline DATETIME NULL,
  archived_at DATETIME NULL,
  term_code      VARCHAR(11)     NOT NULL DEFAULT ''     COMMENT '学期，例如 2026-2027-1，空串表示未归学期',
  PRIMARY KEY (id),
  UNIQUE KEY uk_course_code_term (code, term_code),
  KEY idx_course_teacher (teacher_id),
  CONSTRAINT fk_course_teacher FOREIGN KEY (teacher_id) REFERENCES account (id),
  CONSTRAINT ck_course_max     CHECK (max_score > 0),
  CONSTRAINT ck_course_decimal CHECK (decimal_places BETWEEN 0 AND 2),
  CONSTRAINT ck_course_pass    CHECK (pass_score >= 0 AND pass_score <= max_score)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '课程，含录分口径';


-- ----------------------------------------------------------------------------
-- 5. course_member 课程成员
-- ----------------------------------------------------------------------------
-- class_snapshot_id 是全库最关键的一列（BR05）：
-- 记录「加入那一刻」的班级，学生此后转班，已加入课程的分组与成绩都不跟着变。
-- 若改存 student.class_id 的实时值，转一次班整张成绩单就对不上了。
CREATE TABLE course_member (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  course_id         BIGINT UNSIGNED NOT NULL                COMMENT '所属课程',
  student_id        BIGINT UNSIGNED NOT NULL                COMMENT '学生账号 id',
  class_snapshot_id BIGINT UNSIGNED NOT NULL                COMMENT '加入时的班级快照，此后不随手转班变化',
  joined_at         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_member (course_id, student_id),
  KEY idx_member_course_class (course_id, class_snapshot_id),
  KEY idx_member_student (student_id),
  CONSTRAINT fk_member_course  FOREIGN KEY (course_id)         REFERENCES course (id) ON DELETE CASCADE,
  CONSTRAINT fk_member_student FOREIGN KEY (student_id)        REFERENCES account (id),
  CONSTRAINT fk_member_class   FOREIGN KEY (class_snapshot_id) REFERENCES clazz (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '课程成员，按加入时的班级分组';


-- ----------------------------------------------------------------------------
-- 6. grade_sheet 成绩单（课程 × 加入时班级）
-- ----------------------------------------------------------------------------
-- 一个课程的一个班只有一张单（BR03）。status 只有草稿与已确认两态。
-- version 是乐观锁：保存时 UPDATE ... WHERE id=? AND version=?，
-- 影响行数为 0 即版本过期，按 BR12 拒绝并保留教师刚填的内容。
-- 解锁（BR19）只把 status 改回 draft，confirmed_by / confirmed_at 保留：
-- 于是"草稿"有两种，靠这两个字段区分——都为空是从未确认过；
-- 有值则是确认过又被解锁，学生端在重新确认前继续显示那次公布的分数。
CREATE TABLE grade_sheet (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  course_id    BIGINT UNSIGNED NOT NULL                COMMENT '所属课程',
  class_id     BIGINT UNSIGNED NOT NULL                COMMENT '快照班级，与 course_member.class_snapshot_id 同源',
  status       VARCHAR(10)     NOT NULL DEFAULT 'draft' COMMENT '状态：draft 草稿 / confirmed 已确认',
  version      INT             NOT NULL DEFAULT 0       COMMENT '乐观锁版本号，每次成功保存或确认加一',
  confirmed_by BIGINT UNSIGNED NULL                     COMMENT '最近一次确认的确认人；解锁后保留不清空',
  confirmed_at DATETIME        NULL                     COMMENT '最近一次确认的时间；解锁后保留不清空',
  leaderboard_visible BOOLEAN  NOT NULL DEFAULT FALSE   COMMENT '同课程同班学生可查看已公布的实名成绩榜',
  created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sheet (course_id, class_id),
  KEY idx_sheet_class (class_id),
  CONSTRAINT fk_sheet_course    FOREIGN KEY (course_id)    REFERENCES course (id) ON DELETE CASCADE,
  CONSTRAINT fk_sheet_class     FOREIGN KEY (class_id)     REFERENCES clazz (id),
  CONSTRAINT fk_sheet_confirmer FOREIGN KEY (confirmed_by) REFERENCES account (id),
  CONSTRAINT ck_sheet_status    CHECK (status IN ('draft', 'confirmed')),
  CONSTRAINT ck_sheet_version   CHECK (version >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '成绩单，课程与班级的组合';


-- ----------------------------------------------------------------------------
-- 7. grade 成绩行
-- ----------------------------------------------------------------------------
-- score 允许 NULL 且 NULL 表示未录入，不是 0 分（BR08）。
-- 成员加入时预插一行 score=NULL，统计未录入人数直接数 NULL，无需 LEFT JOIN。
-- 分数上限按课程口径各自不同，故不在库层卡上限，由应用层按 course 口径校验。
--
-- published_score 是"已公布的分数"，与 score 分开存（BR19）：
-- 教师确认时把 score 冻结进来，解锁改分只动 score、published_score 保持上一次的值。
-- 学生端只读 published_score，于是"解锁后到重新确认前"这段时间里，
-- 学生看到的仍是上次公布的成绩，教师改的新值不会提前泄露。
-- 若只存 score，库里只有一个当前值，学生端要么提前看到新值，要么成绩突然消失，两种都不对。
CREATE TABLE grade (
  id                 BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  sheet_id           BIGINT UNSIGNED NOT NULL                COMMENT '所属成绩单',
  student_id         BIGINT UNSIGNED NOT NULL                COMMENT '学生账号 id',
  score              DECIMAL(6,2)    NULL                    COMMENT '分数；NULL=未录入，不等于 0 分',
  usual_score        DECIMAL(6,2)    NULL,
  exam_score         DECIMAL(6,2)    NULL,
  component_detail   JSON            NULL,
  usual_weight       TINYINT UNSIGNED NULL,
  published_score    DECIMAL(6,2)    NULL                    COMMENT '已公布分数，确认时从 score 冻结；NULL=从未公布',
  updated_by         BIGINT UNSIGNED NULL                    COMMENT '最近一次录入人',
  updated_at         DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最近更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_grade (sheet_id, student_id),
  KEY idx_grade_student (student_id),
  CONSTRAINT fk_grade_sheet   FOREIGN KEY (sheet_id)   REFERENCES grade_sheet (id) ON DELETE CASCADE,
  CONSTRAINT fk_grade_student FOREIGN KEY (student_id) REFERENCES account (id),
  CONSTRAINT ck_grade_score   CHECK (score IS NULL OR score >= 0),
  CONSTRAINT ck_grade_published CHECK (published_score IS NULL OR published_score >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '成绩行，空值表示未录入';


-- ----------------------------------------------------------------------------
-- 8. grade_summary 成绩汇总（缓存表，非事实表）
-- ----------------------------------------------------------------------------
-- 定位：这是从 grade 明细派生的缓存，不是独立事实。任何时刻都可以不丢数据地重建，
--       重建入口是 sp_refresh_all_grade_summary()。
-- 写入纪律：只能由后端在同一事务内调用 sp_refresh_grade_summary(成绩单 id) 刷新，
--           前端与 DAO 的普通 SQL 一律不得直接写本表。
-- 刷新时机：暂存成功、最终确认、解锁退回草稿、成员增删、录分口径变更。
-- 安全边界：含及格人数与及格线相关口径，仅教师端可见，不得下发到学生端接口（需求 4.3）。
-- 一致性：三项校验在库层强制，一旦算错会直接插入失败，不会静默写坏。
CREATE TABLE grade_summary (
  sheet_id      BIGINT UNSIGNED NOT NULL                COMMENT '成绩单 id，主键兼外键',
  member_count  INT             NOT NULL DEFAULT 0      COMMENT '成员总数',
  entered_count INT             NOT NULL DEFAULT 0      COMMENT '已录入人数（score 非空）',
  missing_count INT             NOT NULL DEFAULT 0      COMMENT '未录入人数（score 为空）',
  pass_count    INT             NOT NULL DEFAULT 0      COMMENT '及格人数，按课程及格线判定',
  fail_count    INT             NOT NULL DEFAULT 0      COMMENT '不及格人数，仅统计已录入',
  average_score DECIMAL(6,2)    NULL                    COMMENT '平均分，仅对已录入分数求均值；全空时为空',
  highest_score DECIMAL(6,2)    NULL                    COMMENT '最高分，全空时为空',
  lowest_score  DECIMAL(6,2)    NULL                    COMMENT '最低分，全空时为空',
  refreshed_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最近一次重算时间',
  PRIMARY KEY (sheet_id),
  CONSTRAINT fk_summary_sheet FOREIGN KEY (sheet_id) REFERENCES grade_sheet (id) ON DELETE CASCADE,
  CONSTRAINT ck_summary_count CHECK (member_count >= 0 AND entered_count >= 0
                                     AND missing_count >= 0 AND pass_count >= 0 AND fail_count >= 0),
  CONSTRAINT ck_summary_total CHECK (entered_count + missing_count = member_count),
  CONSTRAINT ck_summary_pass  CHECK (pass_count + fail_count = entered_count)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '成绩汇总缓存，从明细重算，不得直接写';


-- ----------------------------------------------------------------------------
-- 9. change_log 变更历史（只增不改不删）
-- ----------------------------------------------------------------------------
-- batch_id 把一次操作产生的多条记录归组，例如一次暂存 30 名学生共用一个值。
-- operator_id 与 target_student_id 故意不加外键约束：
-- BR17 要求记录不可修改不可删除，一旦挂上外键，删除学生或账号就会被历史记录阻塞。
-- 审计类表只保留逻辑关联、不设外键约束是通行做法。
CREATE TABLE change_log (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  course_id         BIGINT UNSIGNED NOT NULL                COMMENT '所属课程',
  class_id          BIGINT UNSIGNED NOT NULL                COMMENT '所属班级（快照口径）',
  sheet_id          BIGINT UNSIGNED NULL                    COMMENT '所属成绩单，口径调整类记录可为空',
  batch_id          CHAR(36)        NOT NULL                COMMENT '批次号，一次操作一个 UUID',
  operator_id       BIGINT UNSIGNED NOT NULL                COMMENT '操作人账号 id',
  action            VARCHAR(20)     NOT NULL                COMMENT '动作：stage/update/clear/confirm/unlock/setting',
  target_student_id BIGINT UNSIGNED NULL                    COMMENT '涉及的学生；确认、解锁、改口径等非学生级操作为空',
  old_value         VARCHAR(50)     NULL                    COMMENT '变更前的值',
  new_value         VARCHAR(50)     NULL                    COMMENT '变更后的值',
  reason            VARCHAR(200)    NULL                    COMMENT '解锁理由等附加说明',
  created_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (id),
  KEY idx_log_course_class_time (course_id, class_id, created_at),
  KEY idx_log_batch (batch_id),
  KEY idx_log_operator (operator_id),
  CONSTRAINT ck_log_action CHECK (action IN ('stage', 'update', 'clear', 'confirm', 'unlock', 'setting'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '变更历史，只增不改不删';


-- Additive migration: existing courses, grades and accounts are preserved.
USE grade_keeper;
CREATE TABLE IF NOT EXISTS grade_review (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
 course_id BIGINT UNSIGNED NOT NULL,
 student_id BIGINT UNSIGNED NOT NULL,
 teacher_id BIGINT UNSIGNED NOT NULL,
 course_label VARCHAR(160) NOT NULL,
 student_name VARCHAR(100) NOT NULL,
 published_score DECIMAL(6,2) NOT NULL,
 message VARCHAR(1000) NOT NULL,
 reply VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'pending',
 pending_student BIGINT UNSIGNED GENERATED ALWAYS AS (CASE WHEN status='pending' THEN student_id ELSE NULL END) STORED,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 replied_at DATETIME NULL,
 UNIQUE KEY uk_pending_review (course_id, pending_student),
 KEY idx_review_student (student_id, id),
 KEY idx_review_teacher (teacher_id, id),
 CONSTRAINT ck_review_status CHECK (status IN ('pending','replied'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS notification (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
 recipient_id BIGINT UNSIGNED NOT NULL,
 title VARCHAR(160) NOT NULL,
 message VARCHAR(1000) NOT NULL,
 destination VARCHAR(40) NOT NULL,
 read_at DATETIME NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 KEY idx_notification_recipient (recipient_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Additive upgrade: no existing course, grade or account is removed.
USE grade_keeper;
CREATE TABLE IF NOT EXISTS profile_request (
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
 student_id BIGINT UNSIGNED NOT NULL,
 teacher_id BIGINT UNSIGNED NOT NULL,
 field_key VARCHAR(20) NOT NULL,
 before_value VARCHAR(100) NOT NULL,
 before_label VARCHAR(100) NOT NULL,
 requested_value VARCHAR(100) NOT NULL,
 requested_label VARCHAR(100) NOT NULL,
 reason VARCHAR(1000) NOT NULL,
 reply VARCHAR(1000) NULL,
 status VARCHAR(16) NOT NULL DEFAULT 'pending',
 pending_student BIGINT UNSIGNED GENERATED ALWAYS AS (CASE WHEN status='pending' THEN student_id ELSE NULL END) STORED,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 processed_at DATETIME NULL,
 UNIQUE KEY uk_profile_pending (pending_student,field_key),
 KEY idx_profile_teacher (teacher_id,id),
 KEY idx_profile_student (student_id,id),
 CONSTRAINT ck_profile_field CHECK (field_key IN ('studentNo','name','classId','gender')),
 CONSTRAINT ck_profile_status CHECK (status IN ('pending','approved','rejected'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS grade_publication (
 usual_score DECIMAL(6,2) NULL,
 exam_score DECIMAL(6,2) NULL,
 component_detail JSON NULL,
 usual_weight TINYINT UNSIGNED NULL,
 id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
 sheet_id BIGINT UNSIGNED NOT NULL,
 course_id BIGINT UNSIGNED NOT NULL,
 student_id BIGINT UNSIGNED NOT NULL,
 sheet_version INT NULL,
 course_label VARCHAR(160) NOT NULL,
 teacher_name VARCHAR(100) NOT NULL,
 score DECIMAL(6,2) NOT NULL,
 decimal_places INT NOT NULL,
 note VARCHAR(500) NOT NULL DEFAULT '',
 source VARCHAR(16) NOT NULL DEFAULT 'confirmed',
 published_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE KEY uk_publication_version (sheet_id,student_id,sheet_version),
 KEY idx_publication_student (student_id,course_id,id),
 CONSTRAINT ck_publication_source CHECK (source IN ('baseline','confirmed'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS grade_correction (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    course_id BIGINT UNSIGNED NOT NULL,
    sheet_id BIGINT UNSIGNED NOT NULL,
    teacher_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'pending',
    reason VARCHAR(500) NOT NULL,
    request_body JSON NOT NULL,
    changes JSON NOT NULL,
    submitted_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewer_id BIGINT UNSIGNED NULL,
    review_note VARCHAR(500) NULL,
    student_note VARCHAR(500) NULL,
    reviewed_at DATETIME NULL,
    pending_sheet_id BIGINT UNSIGNED GENERATED ALWAYS AS (CASE WHEN status = 'pending' THEN sheet_id END) STORED,
    UNIQUE KEY uk_correction_pending (pending_sheet_id),
    KEY idx_correction_course (course_id, status, id),
    KEY idx_correction_sheet (sheet_id, id),
    CONSTRAINT ck_correction_status CHECK (status IN ('pending','approved','rejected'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS grade_exam_attempt (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sheet_id BIGINT UNSIGNED NOT NULL,
    student_id BIGINT UNSIGNED NOT NULL,
    kind VARCHAR(20) NOT NULL,
    score DECIMAL(6,2) NULL,
    note VARCHAR(500) NOT NULL DEFAULT '',
    recorded_by BIGINT UNSIGNED NOT NULL,
    recorded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_exam_attempt (sheet_id, student_id, id),
    CONSTRAINT fk_attempt_sheet FOREIGN KEY (sheet_id) REFERENCES grade_sheet(id),
    CONSTRAINT ck_exam_attempt CHECK (
      (kind IN ('absent','deferred') AND score IS NULL) OR
      (kind IN ('makeup','retake','deferred_exam') AND score IS NOT NULL AND score >= 0)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS grade_exam_decision (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sheet_id BIGINT UNSIGNED NOT NULL,
    student_id BIGINT UNSIGNED NOT NULL,
    attempt_id BIGINT UNSIGNED NOT NULL,
    final_score DECIMAL(6,2) NULL,
    decimal_places TINYINT UNSIGNED NOT NULL,
    note VARCHAR(500) NOT NULL DEFAULT '',
    approved_by BIGINT UNSIGNED NOT NULL,
    published_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_exam_decision (sheet_id, student_id, id),
    CONSTRAINT fk_exam_decision_attempt FOREIGN KEY (attempt_id) REFERENCES grade_exam_attempt(id),
    CONSTRAINT ck_exam_decision_score CHECK (final_score IS NULL OR final_score >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE OR REPLACE VIEW grade_effective AS
SELECT g.sheet_id, g.student_id, d.id AS decision_id, a.kind AS exam_source,
       d.published_at AS exam_published_at, d.decimal_places AS exam_decimals,
       CASE WHEN d.id IS NULL THEN g.published_score ELSE d.final_score END AS score
FROM grade g
LEFT JOIN grade_exam_decision d ON d.id=(
    SELECT MAX(e.id) FROM grade_exam_decision e WHERE e.sheet_id=g.sheet_id AND e.student_id=g.student_id
)
LEFT JOIN grade_exam_attempt a ON a.id=d.attempt_id;

-- Existing data becomes a single explicitly labelled baseline, never invented historical versions.
INSERT INTO grade_publication(sheet_id,course_id,student_id,sheet_version,course_label,teacher_name,
 score,decimal_places,note,source,published_at)
SELECT gs.id,c.id,g.student_id,NULL,CONCAT(c.code,' · ',c.name),a.display_name,g.published_score,
 GREATEST(c.decimal_places,CASE WHEN MOD(g.published_score,1)=0 THEN 0 WHEN MOD(g.published_score*10,1)=0 THEN 1 ELSE 2 END),
 '功能启用时保留的已公布结果；更早的公布版本未留存','baseline',gs.confirmed_at
FROM grade g JOIN grade_sheet gs ON gs.id=g.sheet_id JOIN course c ON c.id=gs.course_id
JOIN account a ON a.id=c.teacher_id
WHERE g.published_score IS NOT NULL AND gs.confirmed_at IS NOT NULL
AND NOT EXISTS (SELECT 1 FROM grade_publication p WHERE p.sheet_id=gs.id AND p.student_id=g.student_id);

-- ============================================================================
-- 存储过程：成绩汇总的重算入口
-- ----------------------------------------------------------------------------
-- 用存储过程而不是触发器，是刻意的选择：
--   触发器会在任何一次 UPDATE grade 时隐式触发，调试时难以定位，也容易掩盖业务错误；
--   存储过程是显式调用，后端在事务里主动调一次，逻辑可见、可单测、可重放。
-- ----------------------------------------------------------------------------

DELIMITER $$

-- 重算单张成绩单的汇总。后端在暂存、确认、解锁、成员变更、口径变更后调用。
DROP PROCEDURE IF EXISTS sp_refresh_grade_summary$$
CREATE PROCEDURE sp_refresh_grade_summary(IN p_sheet_id BIGINT UNSIGNED)
BEGIN
  -- 先删后插，避免依赖 ON DUPLICATE KEY UPDATE 的旧写法
  DELETE FROM grade_summary WHERE sheet_id = p_sheet_id;

  INSERT INTO grade_summary
    (sheet_id, member_count, entered_count, missing_count,
     pass_count, fail_count, average_score, highest_score, lowest_score, refreshed_at)
  SELECT
    gs.id,
    COUNT(g.id),
    SUM(CASE WHEN g.score IS NOT NULL THEN 1 ELSE 0 END),
    SUM(CASE WHEN g.id IS NOT NULL AND g.score IS NULL THEN 1 ELSE 0 END),
    SUM(CASE WHEN g.score IS NOT NULL AND g.score >= c.pass_score THEN 1 ELSE 0 END),
    SUM(CASE WHEN g.score IS NOT NULL AND g.score <  c.pass_score THEN 1 ELSE 0 END),
    ROUND(AVG(g.score), 2),
    MAX(g.score),
    MIN(g.score),
    NOW()
  FROM grade_sheet gs
  JOIN course c      ON c.id = gs.course_id
  LEFT JOIN grade g  ON g.sheet_id = gs.id
  WHERE gs.id = p_sheet_id
  GROUP BY gs.id, c.pass_score;
END$$

-- 全量重建。初始化、灌数、手工修数据之后用它一次性对齐全部汇总。
DROP PROCEDURE IF EXISTS sp_refresh_all_grade_summary$$
CREATE PROCEDURE sp_refresh_all_grade_summary()
BEGIN
  DELETE FROM grade_summary;

  INSERT INTO grade_summary
    (sheet_id, member_count, entered_count, missing_count,
     pass_count, fail_count, average_score, highest_score, lowest_score, refreshed_at)
  SELECT
    gs.id,
    COUNT(g.id),
    SUM(CASE WHEN g.score IS NOT NULL THEN 1 ELSE 0 END),
    SUM(CASE WHEN g.id IS NOT NULL AND g.score IS NULL THEN 1 ELSE 0 END),
    SUM(CASE WHEN g.score IS NOT NULL AND g.score >= c.pass_score THEN 1 ELSE 0 END),
    SUM(CASE WHEN g.score IS NOT NULL AND g.score <  c.pass_score THEN 1 ELSE 0 END),
    ROUND(AVG(g.score), 2),
    MAX(g.score),
    MIN(g.score),
    NOW()
  FROM grade_sheet gs
  JOIN course c      ON c.id = gs.course_id
  LEFT JOIN grade g  ON g.sheet_id = gs.id
  GROUP BY gs.id, c.pass_score;
END$$

DELIMITER ;


-- ============================================================================
-- 结构清单速查
--   clazz          班级
--   account        账号（教师 + 学生）
--   student        学生档案
--   course         课程（含录分口径）
--   course_member  课程成员（含班级快照）
--   grade_sheet    成绩单（含乐观锁）
--   grade          成绩行（空值=未录入）
--   grade_summary  成绩汇总缓存（派生表，由存储过程重算）
--   change_log     变更历史（审计，无外键）
--
-- 存储过程速查
--   CALL sp_refresh_grade_summary(成绩单 id);   -- 单张重算，写入路径必须调
--   CALL sp_refresh_all_grade_summary();        -- 全量重建，初始化与修数后用
-- ============================================================================
