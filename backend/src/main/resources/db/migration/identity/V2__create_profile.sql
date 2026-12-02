-- Identity module, schema "identity": the user's profile (FR-03).
-- One profile per user, so the user's id is also the profile's primary key.
-- The age is not stored: it is calculated from birth_date whenever it is needed.

CREATE TABLE profile (
    user_id        UUID        PRIMARY KEY,
    birth_date     DATE        NOT NULL,
    sex            VARCHAR(6)  NOT NULL,
    height_cm      SMALLINT    NOT NULL,
    activity_level VARCHAR(11) NOT NULL,
    goal           VARCHAR(8)  NOT NULL,

    CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES user_account (id) ON DELETE CASCADE,
    CONSTRAINT ck_profile_sex CHECK (sex IN ('MALE', 'FEMALE')),
    CONSTRAINT ck_profile_height CHECK (height_cm BETWEEN 100 AND 250),
    CONSTRAINT ck_profile_activity_level
        CHECK (activity_level IN ('SEDENTARY', 'LIGHT', 'MODERATE', 'ACTIVE', 'VERY_ACTIVE')),
    CONSTRAINT ck_profile_goal CHECK (goal IN ('CUT', 'BULK', 'MAINTAIN'))
);
