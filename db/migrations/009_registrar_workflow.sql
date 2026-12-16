-- Add a scoped registrar role, course deadlines, archive state and correction review records.
ALTER TABLE account DROP CHECK ck_account_role,
    ADD CONSTRAINT ck_account_role CHECK (role IN ('teacher','student','registrar'));
ALTER TABLE course ADD COLUMN registrar_id BIGINT UNSIGNED NULL,
    ADD COLUMN entry_deadline DATETIME NULL,
    ADD COLUMN archived_at DATETIME NULL,
    ALGORITHM = INSTANT;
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
    reviewed_at DATETIME NULL,
    pending_sheet_id BIGINT UNSIGNED GENERATED ALWAYS AS (CASE WHEN status = 'pending' THEN sheet_id END) STORED,
    UNIQUE KEY uk_correction_pending (pending_sheet_id),
    KEY idx_correction_course (course_id, status, id),
    KEY idx_correction_sheet (sheet_id, id),
    CONSTRAINT ck_correction_status CHECK (status IN ('pending','approved','rejected'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
