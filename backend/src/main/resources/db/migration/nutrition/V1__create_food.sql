-- Nutrition module, schema "nutrition": the food catalogue (FR-10; specification, section 9).
-- Values are per 100 g, the way food labels and food databases give them.
-- external_id is the product's id in Open Food Facts (step 2); NULL for a food of the local catalogue.

CREATE TABLE food (
    id                 UUID         PRIMARY KEY,
    name               VARCHAR(150) NOT NULL,
    kcal_per_100g      NUMERIC(6,2) NOT NULL,
    protein_g_per_100g NUMERIC(5,2) NOT NULL,
    carbs_g_per_100g   NUMERIC(5,2) NOT NULL,
    fat_g_per_100g     NUMERIC(5,2) NOT NULL,
    external_id        VARCHAR(50),

    CONSTRAINT uq_food_external_id UNIQUE (external_id),             -- the same product is stored only once
    CONSTRAINT ck_food_name CHECK (length(trim(name)) > 0),
    CONSTRAINT ck_food_kcal CHECK (kcal_per_100g BETWEEN 0 AND 900), -- pure fat has about 884 kcal per 100 g
    CONSTRAINT ck_food_macros CHECK (protein_g_per_100g >= 0 AND carbs_g_per_100g >= 0 AND fat_g_per_100g >= 0
        AND protein_g_per_100g + carbs_g_per_100g + fat_g_per_100g <= 100)
);

-- The search is "name contains", which a B-tree index cannot speed up. A few hundred foods are scanned in well
-- under a millisecond; a trigram index (pg_trgm) is the next step if the catalogue grows to many thousands.
