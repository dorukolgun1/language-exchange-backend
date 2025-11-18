-- V2__add_unread_message_tracking.sql

CREATE TABLE IF NOT EXISTS user_conversation_meta (
    id              BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    last_read_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(conversation_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_user_conv_meta_conv ON user_conversation_meta(conversation_id);
CREATE INDEX IF NOT EXISTS idx_user_conv_meta_user ON user_conversation_meta(user_id);

INSERT INTO user_conversation_meta (conversation_id, user_id, last_read_at)
SELECT id, user_a_id, CURRENT_TIMESTAMP FROM conversations
ON CONFLICT DO NOTHING;

INSERT INTO user_conversation_meta (conversation_id, user_id, last_read_at)
SELECT id, user_b_id, CURRENT_TIMESTAMP FROM conversations
ON CONFLICT DO NOTHING;
