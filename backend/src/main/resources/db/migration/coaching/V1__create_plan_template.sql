-- Coaching module, schema "coaching": coaches' plan templates (FR-16; specification, section 9:
-- PlanTemplate → PlanWeek → PlanDay → PlanExercise). Every level has its own id, so one part of a client's copy can be
-- personalised later (FR-17). "position" keeps the order the coach gave; deleting a template deletes its tree.

CREATE TABLE plan_template (
    id         UUID         PRIMARY KEY,
    owner_id   UUID         NOT NULL,              -- the coach (Identity's user id; no foreign key across modules)
    name       VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,

    CONSTRAINT ck_plan_template_name CHECK (length(trim(name)) > 0)
);

CREATE INDEX ix_plan_template_owner ON plan_template (owner_id);

CREATE TABLE plan_week (
    id          UUID    PRIMARY KEY,
    template_id UUID    NOT NULL REFERENCES plan_template (id) ON DELETE CASCADE,
    position    INTEGER NOT NULL,                  -- week 1 is position 0

    CONSTRAINT uq_plan_week_position UNIQUE (template_id, position),
    CONSTRAINT ck_plan_week_position CHECK (position BETWEEN 0 AND 11)
);

CREATE TABLE plan_day (
    id       UUID        PRIMARY KEY,
    week_id  UUID        NOT NULL REFERENCES plan_week (id) ON DELETE CASCADE,
    position INTEGER     NOT NULL,
    name     VARCHAR(50) NOT NULL,

    CONSTRAINT uq_plan_day_position UNIQUE (week_id, position),
    CONSTRAINT ck_plan_day_position CHECK (position BETWEEN 0 AND 6),
    CONSTRAINT ck_plan_day_name CHECK (length(trim(name)) > 0)
);

CREATE TABLE plan_exercise (
    id          UUID     PRIMARY KEY,
    day_id      UUID     NOT NULL REFERENCES plan_day (id) ON DELETE CASCADE,
    position    INTEGER  NOT NULL,
    exercise_id UUID     NOT NULL,                 -- Training's catalogue (checked through training.contracts)
    sets        SMALLINT NOT NULL,
    min_reps    SMALLINT NOT NULL,
    max_reps    SMALLINT NOT NULL,

    CONSTRAINT uq_plan_exercise_position UNIQUE (day_id, position),
    CONSTRAINT ck_plan_exercise_position CHECK (position BETWEEN 0 AND 14),
    CONSTRAINT ck_plan_exercise_prescription CHECK (sets BETWEEN 1 AND 10 AND min_reps >= 1
        AND max_reps <= 50 AND min_reps <= max_reps)
);
