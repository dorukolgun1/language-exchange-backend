-- V3__add_user_profile_fields.sql

ALTER TABLE users ADD COLUMN IF NOT EXISTS age INTEGER;
ALTER TABLE users ADD COLUMN IF NOT EXISTS nationality VARCHAR(32);
ALTER TABLE users ADD COLUMN IF NOT EXISTS profile_photo_url TEXT;
