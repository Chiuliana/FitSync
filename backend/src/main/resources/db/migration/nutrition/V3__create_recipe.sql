-- Nutrition module, schema "nutrition": clients' recipes (FR-11; specification, section 9).
-- A recipe is a tree (Composite pattern): each item is an amount of a food OR an amount of another recipe.
-- Totals are not stored: they are computed from the items, so they can never disagree with them.

CREATE TABLE recipe (
    id       UUID         PRIMARY KEY,
    owner_id UUID         NOT NULL,           -- the client (Identity's user id; no foreign key across modules)
    name     VARCHAR(100) NOT NULL,

    CONSTRAINT ck_recipe_name CHECK (length(trim(name)) > 0)
);

CREATE INDEX ix_recipe_owner ON recipe (owner_id);

CREATE TABLE recipe_item (
    recipe_id     UUID         NOT NULL REFERENCES recipe (id) ON DELETE CASCADE,
    line_no       INTEGER      NOT NULL,      -- the order in which the client listed the ingredients
    food_id       UUID         REFERENCES food (id),
    sub_recipe_id UUID         REFERENCES recipe (id),
    grams         NUMERIC(7,2) NOT NULL,

    PRIMARY KEY (recipe_id, line_no),
    -- exactly one of the two: a food or a sub-recipe, never both, never neither
    CONSTRAINT ck_recipe_item_one_kind CHECK ((food_id IS NULL) <> (sub_recipe_id IS NULL)),
    CONSTRAINT ck_recipe_item_grams CHECK (grams > 0 AND grams <= 10000),
    -- the direct cycle; longer cycles are refused by the domain (Recipe.add), which sees the whole tree
    CONSTRAINT ck_recipe_item_not_itself CHECK (sub_recipe_id IS NULL OR sub_recipe_id <> recipe_id)
);

-- "Which recipes use this one?" stays fast when recipes can be deleted (Phase 2) and the reference is checked.
CREATE INDEX ix_recipe_item_sub_recipe ON recipe_item (sub_recipe_id) WHERE sub_recipe_id IS NOT NULL;
