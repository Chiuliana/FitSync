-- Body Metrics module, schema "metrics": clients' weigh-ins (FR-14; specification, section 9: BodyWeight).
-- weigh_in_date is the client's own calendar day. One weigh-in per client and day: weighing again corrects it.
-- The 7-day moving average (FR-15) is computed when read, never stored, so it always matches the weigh-ins.

CREATE TABLE body_weight (
    id            UUID         PRIMARY KEY,
    owner_id      UUID         NOT NULL,      -- the client (Identity's user id; no foreign key across modules)
    weigh_in_date DATE         NOT NULL,
    kg            NUMERIC(5,2) NOT NULL,
    logged_at     TIMESTAMPTZ  NOT NULL,      -- when it was logged or last corrected

    CONSTRAINT uq_body_weight_owner_day UNIQUE (owner_id, weigh_in_date),   -- also the index for every read
    CONSTRAINT ck_body_weight_kg CHECK (kg BETWEEN 20 AND 400)
);
