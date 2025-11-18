-- V4__add_online_status_and_proficiencies.sql

ALTER TABLE users ADD COLUMN IF NOT EXISTS last_seen TIMESTAMP;
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_online BOOLEAN DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS user_known_language_proficiencies (
    user_id     BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    language    VARCHAR(32) NOT NULL,
    proficiency VARCHAR(32) NOT NULL,
    PRIMARY KEY (user_id, language)
);

CREATE INDEX IF NOT EXISTS idx_user_proficiencies_user ON user_known_language_proficiencies(user_id);
CREATE INDEX IF NOT EXISTS idx_user_proficiencies_language ON user_known_language_proficiencies(language);

