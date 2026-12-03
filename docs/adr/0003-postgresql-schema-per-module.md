# ADR-0003: PostgreSQL with one schema per module

- **Status:** Accepted
- **Date:** 2026-12-03 (decided in week 1, November 2026; recorded later)

## Context
The data is relational and needs integrity: workouts contain exercises that contain sets in a fixed order; recipes
contain foods and sub-recipes; weights must be exact (0.01 kg, never floating point). Use cases need transactions
(completing a workout saves the workout, records and suggestions together). Modules must stay separable
([ADR 0001](0001-modular-monolith.md)), so their tables must not become one shared, tangled model.

## Decision
One PostgreSQL 17 database with **one schema per module** (`identity`, `training`, `nutrition`, ...).
Each module has its own Flyway migrations in `db/migration/<module>/` and its own history table, run by
`ModuleSchemaMigrations`, so version numbers are independent per module. Foreign keys exist only inside a schema;
between modules there are only ids (e.g. `training.workout_session.client_id` holds the user's id, with no foreign
key to `identity`), and no query joins across schemas. Hibernate only validates the schema; Flyway owns it.

## Alternatives considered
| Option | Pros | Cons | Why rejected |
|---|---|---|---|
| One shared schema for all modules | Simplest; joins anywhere | Any module can read or join any table; boundaries disappear in the database | Undoes the module boundaries |
| One database (or server) per module | Strongest isolation | Several databases to run, back up and migrate; no local transaction across modules | Microservice cost without microservices |
| MongoDB (document store) | Flexible documents; a workout fits one document | Weak relational integrity and joins for catalogues, recipes and reports; multi-document transactions are more limited | Data is mostly relational and needs constraints |
| MySQL | Widely used | No partial (filtered) unique indexes, which FitSync uses for "one PROPOSED suggestion per exercise" | PostgreSQL fits the constraints better |
| PostgreSQL, schema per module (chosen) | Integrity (`CHECK`, foreign keys, partial unique indexes), exact `NUMERIC`, transactions, Testcontainers support; boundaries visible in the database | Cross-module data must be copied through events or asked through `contracts`, never joined | — |

## Consequences
- `ModuleSchemaMigrationsTest` checks that each module gets its own schema and independent version history.
- Constraints protect the data even if code has a bug, e.g. the partial unique index that allows only one
  PROPOSED progression suggestion per client and exercise (migration `training/V6`).
- Reporting (week 7) cannot join across schemas; it reads each module through its `contracts` (the Facade pattern).
- A module can be extracted together with its schema and migrations.
