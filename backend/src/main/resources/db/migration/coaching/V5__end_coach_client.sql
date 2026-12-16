-- Coaching module: a coach–client link can be ended, by either of them (FR-17). The row stays as history; the partial
-- unique indexes of V2 count only PENDING and ACTIVE links, so after an end the client is free to take another coach.

ALTER TABLE coach_client ADD COLUMN ended_at TIMESTAMPTZ;

ALTER TABLE coach_client DROP CONSTRAINT ck_coach_client_status;
ALTER TABLE coach_client ADD CONSTRAINT ck_coach_client_status
    CHECK (status IN ('PENDING', 'ACTIVE', 'DECLINED', 'ENDED'));
ALTER TABLE coach_client ADD CONSTRAINT ck_coach_client_end CHECK ((status = 'ENDED') = (ended_at IS NOT NULL));
