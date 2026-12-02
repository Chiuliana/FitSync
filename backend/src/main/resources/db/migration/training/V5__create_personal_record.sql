-- Training module, schema "training": personal records (FR-08; specification, section 9).
-- A client has at most one record of each kind per exercise. Phase 1 has only MAX_WEIGHT; ESTIMATED_1RM and VOLUME
-- are Phase 2 and will extend the check constraint in a new migration.
-- client_id has no foreign key: modules are linked by ids only, never across schemas.

CREATE TABLE personal_record (
    client_id   UUID         NOT NULL,
    exercise_id UUID         NOT NULL,
    kind        VARCHAR(20)  NOT NULL,
    value_kg    NUMERIC(6,2) NOT NULL,                      -- for MAX_WEIGHT, the weight of the set
    session_id  UUID         NOT NULL,                      -- the completed workout in which it was set
    achieved_at TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_personal_record PRIMARY KEY (client_id, exercise_id, kind),
    CONSTRAINT fk_personal_record_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id),
    CONSTRAINT fk_personal_record_session FOREIGN KEY (session_id) REFERENCES workout_session (id),
    CONSTRAINT ck_personal_record_kind CHECK (kind IN ('MAX_WEIGHT')),
    CONSTRAINT ck_personal_record_value CHECK (value_kg BETWEEN 0 AND 1000)
);
