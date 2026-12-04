-- Body Metrics module: body measurements (FR-14; Phase 2 item 6). One row per client and day; each part is optional.

CREATE TABLE body_measurement (
    owner_id    UUID         NOT NULL,      -- the client (Identity's user id; no foreign key across modules)
    measured_on DATE         NOT NULL,      -- the client's own calendar day
    waist_cm    NUMERIC(4,1),
    chest_cm    NUMERIC(4,1),
    arm_cm      NUMERIC(4,1),
    thigh_cm    NUMERIC(4,1),

    CONSTRAINT pk_body_measurement PRIMARY KEY (owner_id, measured_on),
    CONSTRAINT ck_body_measurement_some CHECK (COALESCE(waist_cm, chest_cm, arm_cm, thigh_cm) IS NOT NULL),
    CONSTRAINT ck_body_measurement_range CHECK (
        (waist_cm IS NULL OR waist_cm BETWEEN 10 AND 300) AND (chest_cm IS NULL OR chest_cm BETWEEN 10 AND 300)
        AND (arm_cm IS NULL OR arm_cm BETWEEN 10 AND 300) AND (thigh_cm IS NULL OR thigh_cm BETWEEN 10 AND 300))
);
