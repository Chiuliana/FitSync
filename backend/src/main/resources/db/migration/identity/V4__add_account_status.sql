-- Identity module: an administrator may suspend an account (FR-29; Phase 2 item 8). Existing accounts stay active.

ALTER TABLE user_account ADD COLUMN status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE user_account ADD CONSTRAINT ck_user_account_status CHECK (status IN ('ACTIVE', 'SUSPENDED'));
