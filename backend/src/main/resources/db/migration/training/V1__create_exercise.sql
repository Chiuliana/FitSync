-- Training module, schema "training": the exercise catalogue (FR-04).
-- Table names are unqualified: ModuleSchemaMigrations runs this file with "training" as the default schema.

CREATE TABLE exercise (
    id             UUID         PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    muscle_group   VARCHAR(10)  NOT NULL,
    equipment      VARCHAR(10)  NOT NULL,
    type           VARCHAR(9)   NOT NULL,
    weight_step_kg NUMERIC(6,2) NOT NULL,                   -- exact decimal, like the domain's BigDecimal

    CONSTRAINT uq_exercise_name UNIQUE (name),
    CONSTRAINT ck_exercise_muscle_group CHECK (muscle_group IN
        ('CHEST', 'BACK', 'SHOULDERS', 'BICEPS', 'TRICEPS', 'QUADRICEPS', 'HAMSTRINGS', 'GLUTES', 'CALVES', 'CORE')),
    CONSTRAINT ck_exercise_equipment CHECK (equipment IN ('BARBELL', 'DUMBBELL', 'MACHINE', 'CABLE', 'BODYWEIGHT')),
    CONSTRAINT ck_exercise_type CHECK (type IN ('COMPOUND', 'ISOLATION')),
    CONSTRAINT ck_exercise_weight_step CHECK (weight_step_kg > 0)
);
