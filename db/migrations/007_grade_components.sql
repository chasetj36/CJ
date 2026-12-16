-- Add defaults and nullable detail for legacy scores and publication history.
ALTER TABLE course ADD COLUMN usual_weight TINYINT UNSIGNED NOT NULL DEFAULT 40, ALGORITHM = INSTANT;
ALTER TABLE grade
  ADD COLUMN usual_score DECIMAL(6,2) NULL,
  ADD COLUMN exam_score DECIMAL(6,2) NULL,
  ADD COLUMN usual_weight TINYINT UNSIGNED NULL,
  ALGORITHM = INSTANT;
ALTER TABLE grade_publication
  ADD COLUMN usual_score DECIMAL(6,2) NULL,
  ADD COLUMN exam_score DECIMAL(6,2) NULL,
  ADD COLUMN usual_weight TINYINT UNSIGNED NULL,
  ALGORITHM = INSTANT;
