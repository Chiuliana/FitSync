-- Notification module: preferences per type and channel (FR-25; Phase 2 item 4).
-- Everything is on by default: a row means "this type is OFF on this channel" for the user.

CREATE TABLE notification_preference (
    user_id UUID        NOT NULL,                           -- an Identity user (no foreign key across modules)
    type    VARCHAR(30) NOT NULL,
    channel VARCHAR(10) NOT NULL,

    CONSTRAINT pk_notification_preference PRIMARY KEY (user_id, type, channel),
    CONSTRAINT ck_notification_preference_type CHECK (type IN ('NEW_PLAN', 'PERSONAL_RECORD',
        'PROGRESSION_SUGGESTION', 'CHALLENGE_INVITATION', 'CHALLENGE_FINISHED')),
    CONSTRAINT ck_notification_preference_channel CHECK (channel IN ('IN_APP', 'EMAIL'))
);
