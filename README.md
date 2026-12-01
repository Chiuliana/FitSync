# FitSync

[![CI](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml/badge.svg)](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml)

Workout and nutrition tracking system for clients, coaches and administrators.
Clients log workouts, meals, water and body weight; coaches assign plans and review progress;
the system suggests weight increases automatically when the user progresses.

Master's project — modular monolith with hexagonal modules and 15 GoF design patterns.

## Status
Phase 1, week 2 — backend skeleton: module boundaries verified by tests, shared kernel with the command
and event dispatcher (Observer), PostgreSQL with one schema per module, Docker Compose and CI.
Next: the Identity module (registration, JWT login, roles).

## Run it
```bash
docker compose up --build                  # API on http://localhost:8080, mail inbox on http://localhost:8025
curl http://localhost:8080/actuator/health  # {"status":"UP", ...}
```

## Test
```bash
cd backend
./mvnw verify   # all tests (needs Docker for PostgreSQL) + coverage check; report in target/site/jacoco/index.html
```

## Planned stack
- **Backend:** Java 25, Spring Boot 4.1, Spring Modulith, Spring Data JPA, PostgreSQL, Flyway
- **Frontend:** React, TypeScript, PWA
- **Testing:** JUnit 5, Testcontainers, ArchUnit
- **DevOps:** Docker Compose, GitHub Actions

## Repository layout
| Folder | Content |
|---|---|
| `backend/` | Spring Boot application (from week 2) |
| `web/` | React + TypeScript PWA |
| `docs/adr/` | [Architecture Decision Records](docs/adr/README.md) |
| `docs/diagrams/` | [PlantUML sources and exported PNGs](docs/diagrams/README.md) |
