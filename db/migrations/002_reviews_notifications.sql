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
