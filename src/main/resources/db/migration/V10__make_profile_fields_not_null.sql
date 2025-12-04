-- V10__make_profile_fields_not_null.sql

-- Set default values for existing null records before adding NOT NULL constraint
UPDATE users SET age = 18 WHERE age IS NULL;
UPDATE users SET nationality = 'OTHER' WHERE nationality IS NULL;
UPDATE users SET profile_photo_url = '' WHERE profile_photo_url IS NULL;

-- Add NOT NULL constraints
ALTER TABLE users ALTER COLUMN age SET NOT NULL;
ALTER TABLE users ALTER COLUMN nationality SET NOT NULL;
ALTER TABLE users ALTER COLUMN profile_photo_url SET NOT NULL;

