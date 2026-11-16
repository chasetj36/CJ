-- Add four requested subjects for the screenshot student, without replacing existing data.
-- New subjects have no grades or publications. Run against the existing grade_keeper database.
START TRANSACTION;
INSERT INTO course (code,name,teacher_id,max_score,decimal_places,pass_score)
SELECT n.code,n.name,1,100,1,60 FROM (
 SELECT 'HTML5' code,'HTML5' name UNION ALL
 SELECT 'PYTHON','Python' UNION ALL
 SELECT 'SITUATION-POLICY','形势与政策' UNION ALL
 SELECT 'INNOVATION-APP','创新与应用'
) n WHERE NOT EXISTS (SELECT 1 FROM course c WHERE c.code=n.code);
INSERT INTO course_member (course_id,student_id,class_snapshot_id)
SELECT c.id,s.account_id,s.class_id FROM course c JOIN student s ON s.account_id=101
WHERE c.teacher_id=1 AND c.code IN ('HTML5','PYTHON','SITUATION-POLICY','INNOVATION-APP')
AND NOT EXISTS (SELECT 1 FROM course_member cm WHERE cm.course_id=c.id AND cm.student_id=s.account_id);
COMMIT;
