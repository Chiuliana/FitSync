-- Identity module: refresh tokens (FR-01, NFR-01; Phase 2).
-- Only the SHA-256 of the secret is stored, never the secret the client holds.
-- A "family" is every token one sign-in led to: a reused token revokes its whole family.

CREATE TABLE refresh_token (
    id          UUID        PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES user_account (id) ON DELETE CASCADE,
    family_id   UUID        NOT NULL,
    token_hash  VARCHAR(64) NOT NULL,                       -- SHA-256 as 64 hex characters
    issued_at   TIMESTAMPTZ NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,                                -- set when it was exchanged for the next one
    revoked_at  TIMESTAMPTZ,                                -- set at sign-out, or when a reuse was detected

    CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_refresh_token_dates CHECK (expires_at > issued_at)
);

CREATE INDEX ix_refresh_token_family ON refresh_token (family_id);
