-- PET-31: the Animal record (FR-01). The table keeps the name pet (decided 3 December).
-- Optional details are nullable; request validation belongs to the animal API (PET-32).
ALTER TABLE pet ADD COLUMN breed VARCHAR(100);
ALTER TABLE pet ADD COLUMN age INTEGER;
ALTER TABLE pet ADD COLUMN description VARCHAR(2000);

ALTER TABLE pet ADD CONSTRAINT pet_age_not_negative CHECK (age >= 0);

-- Matches the AnimalStatus enum. Transition rules are enforced in the service layer (PET-34).
ALTER TABLE pet ADD CONSTRAINT pet_status_valid
    CHECK (status IN ('AVAILABLE', 'ON_HOLD', 'ADOPTED', 'UNAVAILABLE'));
