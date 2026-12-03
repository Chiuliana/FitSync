# FitSync

[![CI](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml/badge.svg)](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml)

Workout and nutrition tracking system for clients, coaches and administrators.
Clients log workouts, meals, water and body weight; coaches assign plans and review progress;
the system suggests weight increases automatically when the user progresses.

Master's project — modular monolith with hexagonal modules and 15 GoF design patterns.

## Status
Phase 1, end of week 4 — backend for the client's daily flow (training, nutrition, body weight):
- **Identity:** registration, JWT login, roles (client, coach, admin), profile with the client's goal
- **Training:** exercise catalogue, workout logging with undo/redo, history and max-weight records,
  and the progression engine that suggests the next weight and reps after each workout, chosen by the client's goal
- **Nutrition:** food search (local catalogue + Open Food Facts), recipes made of foods and sub-recipes,
  meal and water logging, and daily calorie, macro and water targets from the chosen BMR formula and the goal
- **Body Metrics:** body weight with a 7-day moving average
- **Patterns implemented (8 of 15):** Builder, Abstract Factory, Composite, Adapter, Strategy, Observer, Command,
  Chain of Responsibility (see [`docs/patterns.md`](docs/patterns.md))

Next: week 5, Coaching (plan templates, cloning and assignment, coach approval of suggestions) and the first screen (workout logging).

## Run it
```bash
docker compose up --build                  # API on http://localhost:8080, mail inbox on http://localhost:8025
curl http://localhost:8080/actuator/health  # {"status":"UP", ...}
```
API documentation (Swagger UI): http://localhost:8080/swagger-ui.html. Log in with `POST /api/v1/auth/login`,
then paste the `accessToken` into **Authorize** to try the protected endpoints.

## Test
```bash
cd backend
./mvnw verify   # all tests (needs Docker for PostgreSQL) + coverage check; report in target/site/jacoco/index.html
```

## Stack
- **Backend:** Java 25, Spring Boot 4.1, Spring Modulith, Spring Data JPA, PostgreSQL, Flyway, springdoc-openapi
- **Frontend:** React, TypeScript, PWA
- **Testing:** JUnit 5, Testcontainers, ArchUnit
- **DevOps:** Docker Compose, GitHub Actions

## Repository layout
| Folder | Content |
|---|---|
| `backend/` | Spring Boot application (from week 2) |
| `web/` | React + TypeScript PWA |
| `docs/patterns.md` | [Design pattern catalogue](docs/patterns.md) |
| `docs/adr/` | [Architecture Decision Records](docs/adr/README.md) |
| `docs/diagrams/` | [PlantUML sources and exported PNGs](docs/diagrams/README.md) |
