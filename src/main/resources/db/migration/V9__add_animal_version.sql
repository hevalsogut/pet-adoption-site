-- PET-46. Existing and new animals start at version zero. JPA advances it on update.
ALTER TABLE pet ADD COLUMN version BIGINT DEFAULT 0 NOT NULL;
