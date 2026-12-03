-- Nutrition module, schema "nutrition": what clients eat (FR-10) and drink (FR-13); specification, section 9.
-- log_date is the client's own calendar day (the server runs in UTC; only the client knows its local day).

CREATE TABLE meal_entry (
    id        UUID         PRIMARY KEY,
    owner_id  UUID         NOT NULL,                       -- the client (Identity's user id; no cross-module FK)
    log_date  DATE         NOT NULL,
    meal_type VARCHAR(10)  NOT NULL,
    source    VARCHAR(6)   NOT NULL,                       -- FOOD, RECIPE or MANUAL
    food_id   UUID         REFERENCES food (id),
    recipe_id UUID         REFERENCES recipe (id),
    name      VARCHAR(150) NOT NULL,                       -- the food's or recipe's name then, or the typed name
    grams     NUMERIC(7,2),                                -- optional only for a manual entry
    -- The macros of the amount eaten, worked out once when the meal is logged: a day's history never changes, even
    -- if a recipe is edited later. 10 kg of the richest food gives at most 90 000 kcal and 10 000 g of a macro.
    kcal      NUMERIC(7,2) NOT NULL,
    protein_g NUMERIC(7,2) NOT NULL,
    carbs_g   NUMERIC(7,2) NOT NULL,
    fat_g     NUMERIC(7,2) NOT NULL,
    logged_at TIMESTAMPTZ  NOT NULL,

    CONSTRAINT ck_meal_entry_type CHECK (meal_type IN ('BREAKFAST', 'LUNCH', 'DINNER', 'SNACK')),
    -- the source matches the references: a food entry has only a food, a recipe entry only a recipe, manual neither
    CONSTRAINT ck_meal_entry_source CHECK (
        (source = 'FOOD'   AND food_id IS NOT NULL AND recipe_id IS NULL AND grams IS NOT NULL) OR
        (source = 'RECIPE' AND recipe_id IS NOT NULL AND food_id IS NULL AND grams IS NOT NULL) OR
        (source = 'MANUAL' AND food_id IS NULL AND recipe_id IS NULL)),
    CONSTRAINT ck_meal_entry_name CHECK (length(trim(name)) > 0),
    CONSTRAINT ck_meal_entry_grams CHECK (grams IS NULL OR (grams > 0 AND grams <= 10000)),
    CONSTRAINT ck_meal_entry_macros CHECK (kcal >= 0 AND protein_g >= 0 AND carbs_g >= 0 AND fat_g >= 0)
);

-- Every read is "this client's day".
CREATE INDEX ix_meal_entry_owner_date ON meal_entry (owner_id, log_date);

CREATE TABLE water_entry (
    id        UUID        PRIMARY KEY,
    owner_id  UUID        NOT NULL,
    log_date  DATE        NOT NULL,
    ml        INTEGER     NOT NULL,
    logged_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT ck_water_entry_ml CHECK (ml BETWEEN 1 AND 3000)
);

CREATE INDEX ix_water_entry_owner_date ON water_entry (owner_id, log_date);
