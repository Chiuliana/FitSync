# FitSync

[![CI](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml/badge.svg)](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml)

Workout and nutrition tracking system for clients, coaches and administrators.
Clients log workouts, meals, water and body weight; coaches assign plans and review progress;
the system suggests weight increases automatically when the user progresses.

Master's project — modular monolith with hexagonal modules and 15 GoF design patterns.

## Status
Phase 1, end of week 7 — the whole backend of the demo flow, and the first screens:
- **Identity:** registration, JWT login, roles (client, coach, admin), profile with the client's goal
- **Training:** exercise catalogue, workout logging with undo/redo, history and max-weight records,
  and the progression engine that suggests the next weight and reps after each workout, chosen by the client's goal
- **Nutrition:** food search (local catalogue + Open Food Facts), recipes made of foods and sub-recipes,
  meal and water logging, and daily calorie, macro and water targets from the chosen BMR formula and the goal
- **Body Metrics:** body weight with a 7-day moving average
- **Coaching:** plan templates (weeks → days → exercises), a coach–client link by invitation, a personalised copy of
  a template assigned to each client, the coach's review of progression suggestions (approve, modify, block), and
  the client's progress (12 weeks of training volume, body weight, suggestions to review)
- **Social:** friend requests by email (send, accept, reject); privacy settings for each kind of data (weight,
  photos, workouts, nutrition: Private, Coach, Friends or Public, private by default), applied by a protection Proxy
  when someone views a client's progress; challenges between friends ("N workouts in D days") with invitations,
  workouts counted automatically from Training, and a scheduled job that starts and finishes them by date
- **Notification:** in-app and email notifications (Mailpit in development) for a new plan, a personal record, a
  progression suggestion, a challenge invitation and a finished challenge; emails are logged, retried, rate-limited
  (10 per hour) and sent only after the transaction commits
- **Reporting:** the client's daily dashboard (calories, macros, water, workouts, weight, goal) in one call; weekly
  and monthly reports for the client, a per-client report for the coach, and CSV export
- **Web (React + TypeScript):** sign in, and the active workout screen: the next set prefilled from the suggestion,
  undo/redo, and the new suggestions when the workout is completed
- **Patterns implemented (15 of 15):** Builder, Prototype, Factory Method, Abstract Factory, Composite, Proxy,
  Adapter, Facade, Decorator, Strategy, Observer, State, Command, Chain of Responsibility, Template Method (see
  [`docs/patterns.md`](docs/patterns.md))

Next: week 8, the frontend for the demo: the mobile-first screens of the demo flow (sign in, logging with the
prefilled suggestion, dashboard with the weight chart, coach approval, challenge) and an installable PWA.

## Run it
```bash
docker compose up --build                  # API on http://localhost:8080, mail inbox on http://localhost:8025
curl http://localhost:8080/actuator/health  # {"status":"UP", ...}
```
Web app (development): with the API running, `cd web && npm install && npm run dev`, then open
http://localhost:5173 (the dev server forwards `/api` to the API).

API documentation (Swagger UI): http://localhost:8080/swagger-ui.html. Log in with `POST /api/v1/auth/login`,
then paste the `accessToken` into **Authorize** to try the protected endpoints.

## Test
```bash
cd backend
./mvnw verify   # all tests (needs Docker for PostgreSQL) + coverage check; report in target/site/jacoco/index.html

cd ../web
npm test        # frontend tests (Vitest); `npm run typecheck` and `npm run build` also run in CI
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
