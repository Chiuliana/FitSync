-- Social module: an account deletion (FR-30) used to leave a gap in challenge_participant.position, which JPA's
-- @OrderColumn reads as a missing participant. Deletions now go through the Challenge aggregate; this closes the
-- gaps that already exist.

ALTER TABLE challenge_participant DROP CONSTRAINT pk_challenge_participant;

UPDATE challenge_participant p
SET position = numbered.place
FROM (SELECT challenge_id, user_id,
             row_number() OVER (PARTITION BY challenge_id ORDER BY position) - 1 AS place
      FROM challenge_participant) numbered
WHERE p.challenge_id = numbered.challenge_id
  AND p.user_id = numbered.user_id
  AND p.position <> numbered.place;

ALTER TABLE challenge_participant ADD CONSTRAINT pk_challenge_participant PRIMARY KEY (challenge_id, position);

-- When somebody leaves, Hibernate moves the people after them up one row at a time, so for a moment the same person
-- is on two rows. The rule is therefore checked at the commit.
ALTER TABLE challenge_participant DROP CONSTRAINT uq_challenge_participant_user;
ALTER TABLE challenge_participant ADD CONSTRAINT uq_challenge_participant_user UNIQUE (challenge_id, user_id)
    DEFERRABLE INITIALLY DEFERRED;
