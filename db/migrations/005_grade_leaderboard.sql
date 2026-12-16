-- Existing databases: run once before deploying the class leaderboard version.
-- Existing grade sheets and newly created sheets have their public leaderboard disabled.
ALTER TABLE grade_sheet
  ADD COLUMN leaderboard_visible BOOLEAN NOT NULL DEFAULT FALSE COMMENT '同课程同班学生可查看已公布的实名成绩榜',
  ALGORITHM=INSTANT;
