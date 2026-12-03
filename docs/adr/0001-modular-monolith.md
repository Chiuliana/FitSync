# ADR-0001: Modular monolith instead of microservices

- **Status:** Accepted
- **Date:** 2026-12-03 (decided in week 1, November 2026; recorded later)

## Context
FitSync has nine functional areas (Identity, Training, Nutrition, Body Metrics, Coaching, Social, Media,
Notification, Reporting) with clear responsibilities, and they react to each other: a completed workout updates
records, progression suggestions, challenges and notifications (specification, section 4). It is built by one
developer in ten weeks, runs on a laptop and a small server, and is demonstrated end to end in a short video.
The project must still show a real architecture with boundaries that are checked, not just described.

## Decision
One deployable Spring Boot application, split into modules: one top-level package per module, each with its own
`domain`, `application`, `infrastructure`, `web` and `contracts` packages. Modules talk only through their
`contracts` package and domain events. Spring Modulith (`ApplicationModules.verify()`) and ArchUnit check these
boundaries on every build.

## Alternatives considered
| Option | Pros | Cons | Why rejected |
|---|---|---|---|
| Microservices (one service per module) | Independent deployment and scaling; strong boundaries | Networking, service discovery, nine deployments, distributed transactions and eventual consistency, much harder local setup and testing | All the cost and none of the benefit at this scale, for one developer |
| Classic layered monolith (controllers / services / repositories for the whole app) | Simplest to start | No module boundaries: any service can call any repository; coupling grows silently | The boundaries could not be verified, and modules could not be extracted later |
| Modular monolith (chosen) | One build, one deployment, one database transaction where needed; boundaries checked by tests; a module can later become a service | Boundaries are enforced by tests, not by the compiler; discipline is needed in `contracts` | — |

## Consequences
- `docker compose up` starts the whole system (NFR-09), and a use case that touches several aggregates can be one
  database transaction (e.g. completing a workout saves records and suggestions together).
- `ModularityTests` fails the build when a module uses another module's internal package (NFR-07).
- Cross-module reactions go through events (see [ADR 0004](0004-custom-dispatcher.md)), so a module could later be
  extracted by replacing the in-process event transport with a message broker.
- Each module keeps its own database schema ([ADR 0003](0003-postgresql-schema-per-module.md)), so no shared tables
  tie modules together.
