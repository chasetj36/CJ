-- Run after 009. Preserve legacy review notes and all existing publications.
SET @student_note_sql = IF(EXISTS (
  SELECT 1 FROM information_schema.columns
  WHERE table_schema=DATABASE() AND table_name='grade_correction' AND column_name='student_note'
), 'SELECT 1', 'ALTER TABLE grade_correction ADD COLUMN student_note VARCHAR(500) NULL AFTER review_note');
PREPARE add_student_note FROM @student_note_sql;
EXECUTE add_student_note;
DEALLOCATE PREPARE add_student_note;
