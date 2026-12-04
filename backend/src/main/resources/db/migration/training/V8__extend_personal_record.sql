-- Training module: the estimated 1RM and volume records (FR-08; Phase 2 item 7).
-- A volume (the sum of weight × reps of one workout) passes 1000 kg easily, so the value gets more room.

ALTER TABLE personal_record DROP CONSTRAINT ck_personal_record_kind;
ALTER TABLE personal_record DROP CONSTRAINT ck_personal_record_value;
ALTER TABLE personal_record ALTER COLUMN value_kg TYPE NUMERIC(9,2);

ALTER TABLE personal_record ADD CONSTRAINT ck_personal_record_kind
    CHECK (kind IN ('MAX_WEIGHT', 'ESTIMATED_1RM', 'VOLUME'));
ALTER TABLE personal_record ADD CONSTRAINT ck_personal_record_value
    CHECK (value_kg BETWEEN 0 AND 1000000);

COMMENT ON COLUMN personal_record.value_kg IS
    'MAX_WEIGHT and ESTIMATED_1RM: a weight in kg; VOLUME: the sum of weight x reps of one workout, in kg';
