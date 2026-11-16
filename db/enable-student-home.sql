-- Student login policy: direct course/grade home; no account or password reset.
UPDATE account SET must_change_pwd=0 WHERE role='student' AND must_change_pwd<>0;
