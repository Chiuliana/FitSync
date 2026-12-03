-- Training module, schema "training": progression suggestions (FR-09; specification, sections 7 and 9).
-- Each completed workout adds one suggestion per trained exercise; the previous one becomes SUPERSEDED. Week 5 adds
-- the coach's statuses (ACCEPTED, MODIFIED, BLOCKED) by extending ck_progression_suggestion_status.
-- client_id has no foreign key: modules are linked by ids only, never across schemas.

CREATE TABLE progression_suggestion (
    id          UUID         PRIMARY KEY,
    client_id   UUID         NOT NULL,
    exercise_id UUID         NOT NULL,
    weight_kg   NUMERIC(6,2) NOT NULL,
    target_reps INTEGER      NOT NULL,
    reason      VARCHAR(20)  NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    session_id  UUID         NOT NULL,                      -- the completed workout it was computed from
    created_at  TIMESTAMPTZ  NOT NULL,

    CONSTRAINT fk_progression_suggestion_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id),
    CONSTRAINT fk_progression_suggestion_session FOREIGN KEY (session_id) REFERENCES workout_session (id),
    CONSTRAINT ck_progression_suggestion_weight CHECK (weight_kg BETWEEN 0 AND 1000),
    CONSTRAINT ck_progression_suggestion_reps CHECK (target_reps BETWEEN 1 AND 100),
    CONSTRAINT ck_progression_suggestion_reason CHECK (reason IN ('DELOAD', 'TOO_HARD', 'INCREASE', 'HOLD')),
    CONSTRAINT ck_progression_suggestion_status CHECK (status IN ('PROPOSED', 'SUPERSEDED'))
);

-- The client's newest suggestion on an exercise: what GET /exercises/{id}/suggestion reads.
CREATE INDEX ix_progression_suggestion_latest ON progression_suggestion (client_id, exercise_id, created_at DESC);

-- At most one suggestion waiting per client and exercise: a bug that forgot to supersede the old one fails loudly.
CREATE UNIQUE INDEX ux_progression_suggestion_proposed ON progression_suggestion (client_id, exercise_id)
    WHERE status = 'PROPOSED';
