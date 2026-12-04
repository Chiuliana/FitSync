# FitSync

[![CI](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml/badge.svg)](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml)

Workout and nutrition tracking system for clients, coaches and administrators.
Clients log workouts, meals, water and body weight; coaches assign plans and review progress;
the system suggests weight increases automatically when the user progresses.

Master's project — modular monolith with hexagonal modules and 15 GoF design patterns.

## Status
Phase 1, week 9 — the whole backend, the web app of the demo flow and its demo data:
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
- **Web (React + TypeScript, installable PWA):** mobile-first client screens: Today (plan day, calories and macros,
  water, weight), body metrics with the 30-day weight chart and weight logging, the active workout with the next set
  prefilled from the suggestion and undo/redo, Social (friends, the comparison through the privacy Proxy) and
  challenges (create, invite, join, the life-cycle stepper, the leaderboard); the coach's desktop screen: invite
  clients, review suggestions (approve, modify, block), the clients' progress. Served by nginx in its own container
- **Patterns implemented (15 of 15):** Builder, Prototype, Factory Method, Abstract Factory, Composite, Proxy,
  Adapter, Facade, Decorator, Strategy, Observer, State, Command, Chain of Responsibility, Template Method (see
  [`docs/patterns.md`](docs/patterns.md))

Week 9: demo data loaded by `docker compose up` (see the walk-through below).

Next: the web screens for the rest of the backend (account, training, nutrition, reports, coach plans), then the
reports, presentations and video.

## Run it
```bash
docker compose up --build                  # web app http://localhost:3000, API :8080, mail inbox :8025
curl http://localhost:8080/actuator/health  # {"status":"UP", ...}
```
The `web` container (nginx) serves the built app and forwards `/api` to the backend. On a phone in the same network,
open `http://<your-computer's-IP>:3000`; browsers offer "Install" / "Add to Home Screen" only over HTTPS or on
`localhost`. The service worker caches nothing yet: offline logging (NFR-06) is Phase 2.

Web app while developing: with the API running, `cd web && npm install && npm run dev`, then open
http://localhost:5173 (the dev server forwards `/api` to the API and reloads on every change).

## Demo walk-through
`docker compose up` loads demo data the first time it starts (the `demo` profile): four accounts with four weeks of
workouts, meals, water and weigh-ins, a coach's plan, friends and challenges, all dated from the day it was loaded.
Every account has the password `demo-2026`:

| Account | Role | What it shows |
|---|---|---|
| `ana@fitsync.test` | Client | The main client: plan from Maria, workout history and records, meals and water, weight trend, friend Dan, a request from Radu, an active and an open challenge |
| `maria@fitsync.test` | Coach | Clients Ana and Radu (and an invitation to Dan); suggestions waiting for review |
| `dan@fitsync.test` | Client | Ana's friend; shares his workouts with friends; has a pending invitation from Maria |
| `radu@fitsync.test` | Client | Maria's second client, on a machine plan |

1. **Ana:** Today shows her plan day, calories, water and weight; **Start workout**, log the sets (prefilled from the
   suggestions), **Complete**: the progression engine proposes the next weights.
2. **Maria** (on a laptop): the new suggestions are in the queue: **Approve**, **Modify** or **Block**.
3. **Ana:** the next workout starts with the approved weights; **Log weight** and see the 7-day average.
4. **Ana ↔ Dan:** on **Social**, compare the last four weeks with Dan, open the active challenge (the workout just
   completed counts), or join Dan's open one; the scheduled job starts and finishes challenges by date.

To start again with fresh data dated from today: `docker compose down -v`, then `docker compose up`.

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
