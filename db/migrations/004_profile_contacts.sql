-- One-time additive upgrade. Do not execute schema.sql or seed.sql against existing data.
USE grade_keeper;
ALTER TABLE student
 ADD COLUMN gender VARCHAR(10) NOT NULL DEFAULT '',
 ADD COLUMN phone VARCHAR(20) NOT NULL DEFAULT '',
 ADD COLUMN email VARCHAR(254) NOT NULL DEFAULT '',
 ADD COLUMN contact_updated_at DATETIME NULL,
 ADD COLUMN contact_version INT NOT NULL DEFAULT 0;
ALTER TABLE profile_request DROP CHECK ck_profile_field,
 ADD CONSTRAINT ck_profile_field CHECK (field_key IN ('studentNo','name','classId','gender'));
