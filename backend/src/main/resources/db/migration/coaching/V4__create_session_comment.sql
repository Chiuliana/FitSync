-- Coaching module: a coach's comments on a client's completed workouts (FR-18; Phase 2 item 6).

CREATE TABLE session_comment (
    id         UUID         PRIMARY KEY,
    coach_id   UUID         NOT NULL,            -- Identity users and a Training workout: no foreign keys across modules
    client_id  UUID         NOT NULL,
    workout_id UUID         NOT NULL,
    text       VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,

    CONSTRAINT ck_session_comment_text CHECK (length(btrim(text)) BETWEEN 1 AND 500)
);

CREATE INDEX ix_session_comment_client ON session_comment (client_id, created_at DESC);
