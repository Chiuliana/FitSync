-- Social module: one client blocking another (FR-19; Phase 2 item 6).

CREATE TABLE user_block (
    blocker_id UUID        NOT NULL,         -- Identity users (no foreign keys across modules)
    blocked_id UUID        NOT NULL,
    blocked_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT pk_user_block PRIMARY KEY (blocker_id, blocked_id),
    CONSTRAINT ck_user_block_not_self CHECK (blocker_id <> blocked_id)
);

CREATE INDEX ix_user_block_blocked ON user_block (blocked_id);
