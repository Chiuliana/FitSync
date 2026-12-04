-- Notification module, schema "notification": notifications shown in the app (FR-24). Emails are not stored: they are
-- handed to the mail server (Mailpit in development) and logged.

CREATE TABLE notification (
    id           UUID          PRIMARY KEY,
    recipient_id UUID          NOT NULL,           -- Identity's user id; no foreign keys across modules
    type         VARCHAR(30)   NOT NULL,
    title        VARCHAR(120)  NOT NULL,
    body         VARCHAR(1000) NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL,
    read_at      TIMESTAMPTZ,                      -- NULL while unread

    CONSTRAINT ck_notification_type CHECK (type IN ('NEW_PLAN', 'PERSONAL_RECORD', 'PROGRESSION_SUGGESTION',
                                                    'CHALLENGE_INVITATION', 'CHALLENGE_FINISHED'))
);

-- "My latest notifications", newest first.
CREATE INDEX ix_notification_recipient_created ON notification (recipient_id, created_at DESC);
