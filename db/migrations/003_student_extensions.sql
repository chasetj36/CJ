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
 CONSTRAINT ck_profile_field CHECK (field_key IN ('studentNo','name','classId')),
 CONSTRAINT ck_profile_status CHECK (status IN ('pending','approved','rejected'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS grade_publication (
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
