-- Existing course IDs, members and grades are preserved. Existing offerings start unassigned.
ALTER TABLE course
  ADD COLUMN term_code VARCHAR(11) NOT NULL DEFAULT '' COMMENT '学期，例如 2026-2027-1，空串表示未归学期',
  DROP INDEX uk_course_code,
  ADD UNIQUE INDEX uk_course_code_term (code, term_code),
  ALGORITHM = INPLACE,
  LOCK = NONE;
