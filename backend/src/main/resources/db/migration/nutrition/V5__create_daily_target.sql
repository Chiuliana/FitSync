-- Nutrition module, schema "nutrition": each client's daily targets (FR-12, FR-13; specification, section 9:
-- DailyTarget). One row per client; setting the target again replaces it. The numbers are stored with what they were
-- worked out from (formula, body fat, goal, weight, BMR, TDEE), so the client can see why the target is what it is.

CREATE TABLE daily_target (
    owner_id         UUID         PRIMARY KEY,          -- the client (Identity's user id; no cross-module FK)
    formula          VARCHAR(20)  NOT NULL,
    body_fat_percent NUMERIC(3,1),                      -- given by the client; needed only by Katch-McArdle
    goal             VARCHAR(10)  NOT NULL,
    weight_kg        NUMERIC(5,2) NOT NULL,             -- the 7-day average weight used
    bmr_kcal         INTEGER      NOT NULL,
    tdee_kcal        INTEGER      NOT NULL,
    kcal             INTEGER      NOT NULL,
    protein_g        INTEGER      NOT NULL,
    carbs_g          INTEGER      NOT NULL,
    fat_g            INTEGER      NOT NULL,
    water_ml         INTEGER      NOT NULL,
    calculated_at    TIMESTAMPTZ  NOT NULL,

    CONSTRAINT ck_daily_target_formula CHECK (formula IN ('MIFFLIN_ST_JEOR', 'HARRIS_BENEDICT', 'KATCH_MCARDLE')),
    CONSTRAINT ck_daily_target_katch_body_fat CHECK (formula <> 'KATCH_MCARDLE' OR body_fat_percent IS NOT NULL),
    CONSTRAINT ck_daily_target_body_fat CHECK (body_fat_percent IS NULL OR body_fat_percent BETWEEN 3 AND 70),
    CONSTRAINT ck_daily_target_goal CHECK (goal IN ('CUT', 'BULK', 'MAINTAIN')),
    CONSTRAINT ck_daily_target_energy CHECK (bmr_kcal > 0 AND tdee_kcal >= bmr_kcal AND kcal >= bmr_kcal),
    CONSTRAINT ck_daily_target_macros CHECK (protein_g > 0 AND carbs_g >= 0 AND fat_g > 0),
    CONSTRAINT ck_daily_target_water CHECK (water_ml BETWEEN 1500 AND 4000)
);
