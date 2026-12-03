-- Social module, schema "social": friend requests and their answers (FR-19). One person asks, the other accepts or
-- rejects; answered requests are kept, so two people may try again after a "no" and the history stays.

CREATE TABLE friendship (
    id           UUID        PRIMARY KEY,
    requester_id UUID        NOT NULL,             -- Identity's user ids; no foreign keys across modules
    addressee_id UUID        NOT NULL,
    status       VARCHAR(10) NOT NULL,
    requested_at TIMESTAMPTZ NOT NULL,
    responded_at TIMESTAMPTZ,                      -- when the addressee answered

    CONSTRAINT ck_friendship_status CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    CONSTRAINT ck_friendship_answer CHECK ((status = 'PENDING') = (responded_at IS NULL)),
    CONSTRAINT ck_friendship_two_people CHECK (requester_id <> addressee_id)
);

-- At most one waiting or accepted friendship between two people, whoever asked: the pair is stored in a fixed order
-- (smaller id first), so Ana → Dan and Dan → Ana land on the same index entry.
CREATE UNIQUE INDEX uq_friendship_live_pair ON friendship (LEAST(requester_id, addressee_id),
                                                           GREATEST(requester_id, addressee_id))
    WHERE status IN ('PENDING', 'ACCEPTED');
CREATE INDEX ix_friendship_requester ON friendship (requester_id);
CREATE INDEX ix_friendship_addressee ON friendship (addressee_id);
