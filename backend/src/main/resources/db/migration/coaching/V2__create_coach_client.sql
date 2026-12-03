-- Coaching module, schema "coaching": coach–client links (specification, section 9: CoachClient). The coach invites,
-- the client accepts or declines (decision of week 5). Answered links are kept, so a coach may invite again after a
-- "no", and the history stays.

CREATE TABLE coach_client (
    id           UUID        PRIMARY KEY,
    coach_id     UUID        NOT NULL,             -- Identity's user ids; no foreign keys across modules
    client_id    UUID        NOT NULL,
    status       VARCHAR(10) NOT NULL,
    invited_at   TIMESTAMPTZ NOT NULL,
    responded_at TIMESTAMPTZ,                      -- when the client answered; for an active link, "since"

    CONSTRAINT ck_coach_client_status CHECK (status IN ('PENDING', 'ACTIVE', 'DECLINED')),
    CONSTRAINT ck_coach_client_answer CHECK ((status = 'PENDING') = (responded_at IS NULL)),
    CONSTRAINT ck_coach_client_two_people CHECK (coach_id <> client_id)
);

-- At most one waiting or active link between the same coach and client.
CREATE UNIQUE INDEX uq_coach_client_live ON coach_client (coach_id, client_id) WHERE status IN ('PENDING', 'ACTIVE');
-- A client has one coach at a time.
CREATE UNIQUE INDEX uq_coach_client_one_coach ON coach_client (client_id) WHERE status = 'ACTIVE';
CREATE INDEX ix_coach_client_coach ON coach_client (coach_id);
