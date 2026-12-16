-- Preserve legacy totals and two-part grades while adding configurable grade components.
ALTER TABLE course ADD COLUMN component_scheme JSON NULL, ALGORITHM = INSTANT;
ALTER TABLE grade ADD COLUMN component_detail JSON NULL, ALGORITHM = INSTANT;
ALTER TABLE grade_publication ADD COLUMN component_detail JSON NULL, ALGORITHM = INSTANT;
