-- Training module, schema "training": the undo/redo history of each workout session (FR-07, Command pattern).
-- One row is one LogCommand. Each HTTP request loads the session again, so the history must be saved with it,
-- or there would be nothing to undo on the next request.
--
-- The rows of a session are one ordered list (position): first the actions in effect (stack = 'DONE', the latest
-- first), then the undone ones (stack = 'UNDONE', the latest undone first).
-- The set columns hold the set that was added or removed, or the new version of an edited set; the before_*
-- columns hold the old version of an edited set; set_position is where a removed set was.
-- There is no foreign key to set_entry or session_exercise: a removed set is in the history but no longer in
-- set_entry, and that is exactly what undo needs to put it back.

CREATE TABLE log_command (
    session_id          UUID         NOT NULL,
    position            INTEGER      NOT NULL,              -- order in the session's list, from 0 (JPA @OrderColumn is an int)
    stack               VARCHAR(6)   NOT NULL,
    kind                VARCHAR(10)  NOT NULL,
    session_exercise_id UUID         NOT NULL,
    set_id              UUID         NOT NULL,
    reps                SMALLINT     NOT NULL,
    weight_kg           NUMERIC(6,2) NOT NULL,
    rpe                 NUMERIC(3,1),                       -- NULL exactly for warm-up sets
    warmup              BOOLEAN      NOT NULL,
    before_reps         SMALLINT,                           -- the before_* columns: EDIT_SET only
    before_weight_kg    NUMERIC(6,2),
    before_rpe          NUMERIC(3,1),
    before_warmup       BOOLEAN,
    set_position        SMALLINT,                           -- REMOVE_SET only

    CONSTRAINT pk_log_command PRIMARY KEY (session_id, position),
    CONSTRAINT fk_log_command_session FOREIGN KEY (session_id) REFERENCES workout_session (id) ON DELETE CASCADE,
    CONSTRAINT ck_log_command_position CHECK (position >= 0),
    CONSTRAINT ck_log_command_stack CHECK (stack IN ('DONE', 'UNDONE')),
    CONSTRAINT ck_log_command_kind CHECK (kind IN ('ADD_SET', 'EDIT_SET', 'REMOVE_SET')),
    CONSTRAINT ck_log_command_rpe_only_on_working_sets CHECK (warmup = (rpe IS NULL)),
    CONSTRAINT ck_log_command_before_only_on_edit CHECK (
        (kind = 'EDIT_SET') = (before_reps IS NOT NULL AND before_weight_kg IS NOT NULL AND before_warmup IS NOT NULL)
        AND (before_warmup IS NULL OR before_warmup = (before_rpe IS NULL))),
    CONSTRAINT ck_log_command_set_position_only_on_remove CHECK (
        (kind = 'REMOVE_SET') = (set_position IS NOT NULL) AND (set_position IS NULL OR set_position >= 0))
);
