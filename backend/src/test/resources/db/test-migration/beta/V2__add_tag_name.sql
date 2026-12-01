-- Second migration of beta only: alpha stays at V1.
ALTER TABLE tag ADD COLUMN name VARCHAR(50);
