-- PET-55: a second synthetic Applicant for the final demo (decision D10, 21 December client meeting).
-- Demo data only, so it is not a Flyway migration. Run it after the app has started, because Flyway
-- creates app_user. It copies the password hash of "applicant", so the password is also "applicant".
-- Safe to run twice.
INSERT INTO app_user (username, password_hash, role)
SELECT 'applicant-b', password_hash, role FROM app_user WHERE username = 'applicant'
ON CONFLICT (username) DO NOTHING;
