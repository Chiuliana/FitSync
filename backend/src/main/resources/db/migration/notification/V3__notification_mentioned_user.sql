-- Notification module: whose email the text contains ("maria@... assigned you a new plan"), so that deleting that
-- account removes it here too (FR-30, NFR-03). NULL when the text names nobody.

ALTER TABLE notification ADD COLUMN mentioned_user_id UUID;      -- Identity's user id; no foreign keys across modules

CREATE INDEX ix_notification_mentioned_user ON notification (mentioned_user_id) WHERE mentioned_user_id IS NOT NULL;
