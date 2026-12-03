-- Training module: the coach's review of a progression suggestion (FR-18): approve, modify (the coach's own weight
-- and reps, kept next to the engine's) or block. Only a proposed suggestion is reviewed, once.

ALTER TABLE progression_suggestion
    ADD COLUMN coach_weight_kg   NUMERIC(6,2),
    ADD COLUMN coach_target_reps INTEGER,
    ADD COLUMN reviewed_at       TIMESTAMPTZ;

ALTER TABLE progression_suggestion DROP CONSTRAINT ck_progression_suggestion_status;

ALTER TABLE progression_suggestion
    ADD CONSTRAINT ck_progression_suggestion_status
        CHECK (status IN ('PROPOSED', 'SUPERSEDED', 'APPROVED', 'MODIFIED', 'BLOCKED')),
    -- a review time exactly for the reviewed ones; the coach's target exactly for the modified ones
    ADD CONSTRAINT ck_progression_suggestion_reviewed
        CHECK ((status IN ('APPROVED', 'MODIFIED', 'BLOCKED')) = (reviewed_at IS NOT NULL)),
    ADD CONSTRAINT ck_progression_suggestion_coach_target
        CHECK ((status = 'MODIFIED') = (coach_weight_kg IS NOT NULL)
            AND (coach_weight_kg IS NULL) = (coach_target_reps IS NULL)),
    ADD CONSTRAINT ck_progression_suggestion_coach_values
        CHECK ((coach_weight_kg IS NULL OR coach_weight_kg BETWEEN 0 AND 1000)
            AND (coach_target_reps IS NULL OR coach_target_reps BETWEEN 1 AND 100));
