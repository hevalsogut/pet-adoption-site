-- PET-72 / CHG-1: the latest home check on an application. Existing rows have no recorded result.
ALTER TABLE adoption_application ADD COLUMN home_check_result VARCHAR(10);
ALTER TABLE adoption_application ADD COLUMN home_check_note VARCHAR(500);
ALTER TABLE adoption_application ADD COLUMN home_check_recorded_by BIGINT REFERENCES app_user (id);
ALTER TABLE adoption_application ADD COLUMN home_check_recorded_at TIMESTAMP;

ALTER TABLE adoption_application ADD CONSTRAINT adoption_application_home_check_complete CHECK (
    (home_check_result IS NULL AND home_check_note IS NULL AND home_check_recorded_by IS NULL
        AND home_check_recorded_at IS NULL)
    OR (home_check_result IS NOT NULL AND home_check_result IN ('PASSED', 'FAILED')
        AND home_check_note IS NOT NULL AND home_check_recorded_by IS NOT NULL
        AND home_check_recorded_at IS NOT NULL)
);
