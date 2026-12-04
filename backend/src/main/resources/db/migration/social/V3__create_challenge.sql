-- Social module, schema "social": challenges between friends and their participants (FR-22, State pattern).
-- status is the name of the challenge's current stage; the rules of each stage are in the domain's ChallengeState
-- classes, so the database only checks that the name is one of them. The end date is not stored: it is always
-- start_date + days - 1.

CREATE TABLE challenge (
    id              UUID        PRIMARY KEY,
    creator_id      UUID        NOT NULL,          -- Identity's user id; no foreign keys across modules
    type            VARCHAR(20) NOT NULL,
    target_workouts INTEGER     NOT NULL,
    days            INTEGER     NOT NULL,
    start_date      DATE        NOT NULL,
    status          VARCHAR(10) NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL,

    CONSTRAINT ck_challenge_type CHECK (type IN ('WORKOUT_COUNT')),
    CONSTRAINT ck_challenge_target CHECK (target_workouts BETWEEN 1 AND 100),
    CONSTRAINT ck_challenge_days CHECK (days BETWEEN 1 AND 365),
    CONSTRAINT ck_challenge_status CHECK (status IN ('DRAFT', 'INVITING', 'ACTIVE', 'FINISHED', 'CANCELLED'))
);

-- The scheduler (step 7) looks for challenges to start or finish by stage.
CREATE INDEX ix_challenge_status ON challenge (status);

-- Everybody invited or joined; position keeps the order (the creator first, then by invitation).
CREATE TABLE challenge_participant (
    challenge_id UUID        NOT NULL,
    position     INTEGER     NOT NULL,             -- order in the challenge's list, from 0 (JPA @OrderColumn)
    user_id      UUID        NOT NULL,
    status       VARCHAR(7)  NOT NULL,
    workouts     INTEGER     NOT NULL DEFAULT 0,   -- the workouts counted while the challenge was active

    CONSTRAINT pk_challenge_participant PRIMARY KEY (challenge_id, position),
    CONSTRAINT fk_challenge_participant_challenge FOREIGN KEY (challenge_id) REFERENCES challenge (id)
        ON DELETE CASCADE,
    CONSTRAINT uq_challenge_participant_user UNIQUE (challenge_id, user_id),
    CONSTRAINT ck_challenge_participant_status CHECK (status IN ('INVITED', 'JOINED')),
    CONSTRAINT ck_challenge_participant_workouts CHECK (workouts >= 0 AND (status = 'JOINED' OR workouts = 0))
);

-- "My challenges": every challenge a user is in.
CREATE INDEX ix_challenge_participant_user ON challenge_participant (user_id);
