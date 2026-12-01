-- Test module "alpha": unqualified name, so it must land in schema "alpha".
CREATE TABLE note (id BIGINT PRIMARY KEY, text VARCHAR(100) NOT NULL);
