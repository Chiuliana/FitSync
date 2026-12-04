# FitSync – Project Instructions for Claude Code

Master's project: FitSync – a workout and nutrition tracking system (roles: client, coach, admin).

## Source of truth
- The full specification is in `docs/specification.md` (exported from the claude.ai project "FitSync – Final Specification").
- Requirements (FR/NFR), their phase, the patterns they host and the traceability matrix are in `docs/requirements.md`. Keep it consistent with the specification and fill in the traceability table as requirements are implemented.
- UI design notes are in `docs/ui-design.md`. It predates the scope reduction. Decision of 4 Dec 2026: every backend feature gets its screen, following the design canvas, before the reports and video; Media (photos) and PDF export stay future work, shown as a placeholder.
- Use the requirement IDs (FR-xx, NFR-xx) in commit messages, e.g. `feat(training): FR-09 progression engine`.
- Follow the specification. Flag any request that contradicts it before acting.
## Stack
Java 25, Spring Boot 4.1, Spring Modulith, Spring Data JPA + PostgreSQL, Flyway,
React + TypeScript (PWA), TanStack Query (server state), JUnit 5, Testcontainers, Docker.

## Architecture
- Modular monolith; hexagonal inside each module.
- Packages per module: `domain`, `application`, `infrastructure`, `web`, `contracts`.
- Modules communicate only through the `contracts` package and domain events.
- The `domain` layer must not depend on Spring or JPA.
- Module boundaries are enforced in CI with Spring Modulith and ArchUnit.
- No mediator framework: a custom command and event dispatcher lives in `sharedkernel`.
## Design patterns
- The 15 patterns listed in the specification, excluding Singleton.
- Each pattern must solve a real problem in the code and come with a class diagram and a test.
## Conventions
- Everything in English: code, names, comments, documentation.
- Standard Java conventions; no `I` prefix on interfaces.
## Scope (two phases)
- Phase 1 (mandatory): the 15 patterns, the verified architecture, and the demo flow.
- Phase 2 (Future Work) starts only after the Phase 1 checkpoint.
- Flag any request that pulls Phase 2 work ahead of the checkpoint.
## How to work with me
Act as a mentor: explain what you are doing and why (course format), not just the code. Explain everything step by step in simple, beginner-friendly language, as if teaching a 5-year-old. Always explain what we're doing, why, and how it works—not just provide code or answers.