CREATE TRIGGER qa_fail_final_approval
BEFORE UPDATE ON grade_correction
FOR EACH ROW
BEGIN
  IF OLD.id = 1 AND OLD.status = 'pending' AND NEW.status = 'approved' THEN
    IF EXISTS (
        SELECT 1 FROM grade_sheet
        WHERE id = 21 AND status = 'confirmed' AND version = 3 AND confirmed_by = 2
      ) AND EXISTS (
        SELECT 1 FROM grade
        WHERE sheet_id = 21 AND student_id = 101 AND score = 88.50 AND published_score = 88.50
      ) AND EXISTS (
        SELECT 1
        FROM grade_publication p
        JOIN notification n ON n.recipient_id = p.student_id AND n.destination = CONCAT('publication:', p.id)
        WHERE p.sheet_id = 21 AND p.student_id = 101 AND p.sheet_version = 3 AND p.score = 88.50
          AND n.title = '成绩更正已公布'
      ) AND EXISTS (
        SELECT 1 FROM change_log
        WHERE sheet_id = 21 AND action = 'confirm' AND operator_id = 2
      ) THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'QA_FINAL_APPROVAL_UPDATE_BLOCKED_AFTER_PUBLICATION';
    ELSE
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'QA_FINAL_APPROVAL_UNEXPECTED_PRECONDITIONS';
    END IF;
  END IF;
END
