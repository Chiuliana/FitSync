-- Identity module, schema "identity" (FR-01, FR-02).
-- Table names are unqualified: ModuleSchemaMigrations runs this file with "identity" as the default schema.
-- "user" is a reserved word in PostgreSQL, hence "user_account".

CREATE TABLE user_account (
    id            UUID         PRIMARY KEY,                 -- created by the domain (UserId), not by the database
    email         VARCHAR(254) NOT NULL,                    -- stored lowercase by the domain (Email)
    password_hash VARCHAR(100) NOT NULL,                    -- BCrypt hash, never the password itself
    role          VARCHAR(10)  NOT NULL,
    registered_at TIMESTAMPTZ  NOT NULL,

    CONSTRAINT uq_user_account_email UNIQUE (email),        -- last line of defence if two sign-ups race
    CONSTRAINT ck_user_account_role CHECK (role IN ('CLIENT', 'COACH', 'ADMIN'))
);
