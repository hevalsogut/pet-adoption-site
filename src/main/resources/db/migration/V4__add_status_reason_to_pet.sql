-- PET-34: why the animal has its current status, for example a veterinarian's request (FR-02).
-- Null until the first status change. PET-47 adds the full status history.
ALTER TABLE pet ADD COLUMN status_reason VARCHAR(500);
