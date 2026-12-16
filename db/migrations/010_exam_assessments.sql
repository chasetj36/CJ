-- Preserve original attempts and publish a separate registrar decision.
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
