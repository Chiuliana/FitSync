-- Training module, schema "training": workout sessions, their exercises and their sets (FR-05).
-- Ids are created by the domain. client_id is the user's id from the Identity module: there is no foreign key to
-- identity.user_account, because modules are linked by ids only, never across schemas (specification, section 9).

CREATE TABLE workout_session (
    id           UUID          PRIMARY KEY,
    client_id    UUID          NOT NULL,
    started_at   TIMESTAMPTZ   NOT NULL,
    completed_at TIMESTAMPTZ,                               -- NULL while the session is in progress
    notes        VARCHAR(1000),

    CONSTRAINT ck_workout_session_completed CHECK (completed_at IS NULL OR completed_at >= started_at)
);

-- A client's workouts, newest first: the history screen and the progression engine read them this way.
CREATE INDEX ix_workout_session_client ON workout_session (client_id, started_at DESC);

CREATE TABLE session_exercise (
    id          UUID     PRIMARY KEY,
    session_id  UUID     NOT NULL,
    exercise_id UUID     NOT NULL,
    position    SMALLINT NOT NULL,                          -- order in the session, from 0

    CONSTRAINT fk_session_exercise_session FOREIGN KEY (session_id) REFERENCES workout_session (id) ON DELETE CASCADE,
    CONSTRAINT fk_session_exercise_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id),
    CONSTRAINT ck_session_exercise_position CHECK (position >= 0)
);

CREATE INDEX ix_session_exercise_session ON session_exercise (session_id);
CREATE INDEX ix_session_exercise_exercise ON session_exercise (exercise_id); -- the history of one exercise (FR-08)

CREATE TABLE set_entry (
    id                  UUID         PRIMARY KEY,
    session_exercise_id UUID         NOT NULL,
    position            SMALLINT     NOT NULL,              -- order within the exercise, from 0
    reps                SMALLINT     NOT NULL,
    weight_kg           NUMERIC(6,2) NOT NULL,              -- exact decimal, like the domain's BigDecimal
    rpe                 NUMERIC(3,1),                       -- NULL exactly for warm-up sets
    warmup              BOOLEAN      NOT NULL,

    CONSTRAINT fk_set_entry_session_exercise
        FOREIGN KEY (session_exercise_id) REFERENCES session_exercise (id) ON DELETE CASCADE,
    CONSTRAINT ck_set_entry_position CHECK (position >= 0),
    CONSTRAINT ck_set_entry_reps CHECK (reps BETWEEN 1 AND 100),
    CONSTRAINT ck_set_entry_weight CHECK (weight_kg BETWEEN 0 AND 1000),
    CONSTRAINT ck_set_entry_rpe CHECK (rpe BETWEEN 1 AND 10 AND rpe * 2 = trunc(rpe * 2)),
    CONSTRAINT ck_set_entry_rpe_only_on_working_sets CHECK (warmup = (rpe IS NULL))
);

CREATE INDEX ix_set_entry_session_exercise ON set_entry (session_exercise_id);
