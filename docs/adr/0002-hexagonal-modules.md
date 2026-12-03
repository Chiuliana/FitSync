# ADR-0002: Hexagonal architecture (ports and adapters) inside each module

- **Status:** Accepted
- **Date:** 2026-12-03 (decided in week 1, November 2026; recorded later)

## Context
The heart of FitSync is business logic: set validation, undo/redo, personal records and the progression engine
(specification, section 7), later calorie formulas and challenge states. This logic must be testable with
hand-built data and no database (the specification asks for unit tests of every rule and strategy), and the 15
design patterns must be visible in plain code. The modules also depend on things that change: PostgreSQL, the
Open Food Facts API, email, photo storage.

## Decision
Inside each module, the domain is the centre and knows nothing about frameworks. The packages are:

| Package | Contains | May depend on |
|---|---|---|
| `domain` | aggregates, value objects, rules, domain events, **ports** (repository interfaces) | JDK, `sharedkernel` |
| `application` | use cases (commands, queries, handlers), views | `domain`, `sharedkernel`, Jakarta Validation |
| `infrastructure` | **adapters**: JPA entities, repositories, external clients; Spring wiring | everything in the module |
| `web` | REST controllers (driving adapters) | `application` |

Aggregates are rebuilt from the database by hand-written mappers that call their `reconstitute` factories, so the
domain has no JPA annotations, setters or no-argument constructors. `LayerRulesTests` (ArchUnit) enforces the
table above.

## Alternatives considered
| Option | Pros | Cons | Why rejected |
|---|---|---|---|
| JPA entities as the domain model (annotations on the domain classes) | Less code: no mappers, no separate JPA classes | Spring/JPA inside the domain; no-argument constructors and setters break invariants; tests need a database | Violates the testability goal and hides the patterns behind persistence concerns |
| Layered architecture (web → service → repository) | Familiar | The domain depends on the persistence layer, not the other way round | External dependencies could not be swapped or faked |
| Clean architecture with one Maven module per layer | The compiler enforces the layers | Four Maven modules per functional module (≈ 36), slow builds, heavy for one developer | Same rules are enforced by ArchUnit tests at a fraction of the cost |
| Hexagonal packages + ArchUnit (chosen) | Pure Java domain, fast unit tests, replaceable adapters | Mappers and duplicate JPA classes to write; rules enforced by tests, not the compiler | — |

## Consequences
- Domain and application tests run in milliseconds with in-memory fakes (e.g. `TrainingFakes`); integration tests
  with Testcontainers cover the adapters.
- Each persisted aggregate needs a JPA entity and a mapper in `infrastructure`.
- Handlers carry no Spring annotations; each module declares them as beans in its `infrastructure` configuration.
- External services (food API in week 4, email in week 7) enter as adapters behind a port: the Adapter pattern
  (specification, section 8, pattern 7) follows naturally.
