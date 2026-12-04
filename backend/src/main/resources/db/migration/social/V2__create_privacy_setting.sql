-- Social module, schema "social": who may see each kind of a client's data (FR-20). One row per client and kind of
-- data. No row means the default, PRIVATE: nothing is written when an account is created, and a new client shares
-- nothing until they choose to (NFR-02).

CREATE TABLE privacy_setting (
    user_id    UUID        NOT NULL,               -- Identity's user id; no foreign keys across modules
    data_type  VARCHAR(10) NOT NULL,
    visibility VARCHAR(10) NOT NULL,

    CONSTRAINT pk_privacy_setting PRIMARY KEY (user_id, data_type),
    CONSTRAINT ck_privacy_setting_data_type CHECK (data_type IN ('WEIGHT', 'PHOTOS', 'WORKOUTS', 'NUTRITION')),
    CONSTRAINT ck_privacy_setting_visibility CHECK (visibility IN ('PRIVATE', 'COACH', 'FRIENDS', 'PUBLIC'))
);
