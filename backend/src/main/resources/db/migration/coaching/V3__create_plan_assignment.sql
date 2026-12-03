-- Coaching module, schema "coaching": plans assigned to clients (FR-17; specification, section 9: PlanAssignment).
-- A client gets a deep copy of the coach's template (Prototype pattern), stored as a template that remembers where it
-- came from; the assignment points to that copy.

ALTER TABLE plan_template ADD COLUMN copied_from UUID REFERENCES plan_template (id);

-- The coach's list shows only their own templates, not the copies.
CREATE INDEX ix_plan_template_owner_templates ON plan_template (owner_id) WHERE copied_from IS NULL;

CREATE TABLE plan_assignment (
    id               UUID        PRIMARY KEY,
    coach_id         UUID        NOT NULL,          -- Identity's user ids; no foreign keys across modules
    client_id        UUID        NOT NULL,
    template_copy_id UUID        NOT NULL UNIQUE REFERENCES plan_template (id),  -- each copy belongs to one client
    start_date       DATE        NOT NULL,
    assigned_at      TIMESTAMPTZ NOT NULL,
    status           VARCHAR(10) NOT NULL,

    CONSTRAINT ck_plan_assignment_status CHECK (status IN ('ACTIVE', 'REPLACED'))
);

-- A client follows one plan at a time.
CREATE UNIQUE INDEX uq_plan_assignment_active ON plan_assignment (client_id) WHERE status = 'ACTIVE';
