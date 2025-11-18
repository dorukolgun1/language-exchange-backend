-- V7__add_bio_to_users.sql

ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT;
