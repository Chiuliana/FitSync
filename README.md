# FitSync

[![CI](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml/badge.svg)](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml)

Workout and nutrition tracking system for clients, coaches and administrators.
Clients log workouts, meals, water and body weight; coaches assign plans and review progress;
the system suggests weight increases automatically when the user progresses.

Master's project — modular monolith with hexagonal modules and 15 GoF design patterns.

## Status
**Phase 1 is complete** (checkpoint met on 4 December 2026, see [`docs/checkpoint.md`](docs/checkpoint.md)), and every
backend feature has its web screen. The backend:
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
- **Patterns implemented (15 of 15):** Builder, Prototype, Factory Method, Abstract Factory, Composite, Proxy,
  Adapter, Facade, Decorator, Strategy, Observer, State, Command, Chain of Responsibility, Template Method (see
  [`docs/patterns.md`](docs/patterns.md))

The web app (React + TypeScript, installable PWA, served by nginx in its own container), built from the
[UI design](docs/ui-design.md):

| Who | Screens |
|---|---|
| Everyone | Sign in, Create account (client or coach) |
| Client (mobile, bottom bar Today · Train · Eat · Social · Me) | **Today** (week strip, plan day, calories and macros, water, weight, a coach's invitation) · **Onboarding / profile setup** (body data, BMR formula with a preview, goal, activity) · **Body metrics** (30-day chart) and **Log weight** · **Workouts** (the assigned plan) · **Exercise library**, **Exercise detail**, **Exercise history** (records, chart, strategy) · **Active workout** (one exercise at a time, suggestion prefilled, undo/redo, edit a set, rest timer) · **Workout complete** · **Nutrition day** (target, macros, water, meals, earlier days) · **Add food** (catalogue, my recipes, manual entry), **Food detail**, **Recipe builder** (foods and sub-recipes) · **Social** (friends, requests, comparison) · **Friend profile** · **Create challenge**, **Challenge** (life-cycle stepper, leaderboard) · **Profile** (reports with CSV) · **Weekly / monthly report** · **Privacy** · **Notifications** |
| Coach (desktop, sidebar Clients · Plan templates · Reports) | **Clients** (summary, invite a client, suggestion queue with Approve / Modify / Block, clients table) · **Plan templates** (week by week, Duplicate, Clone & assign with per-client sets and reps) · **Template builder** · **Client progress** (week or month, 8 weeks of volume, CSV) |

Shown as placeholders, future work: photos (Media: a default illustration instead), PDF export, notification
preferences, exporting and deleting personal data (GDPR), body measurements. Not built: the administrator screens
(the admin role exists in security; its UI is Phase 2).

Next: the deliverables (week 10): the patterns and architecture reports, their presentations and the video.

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

**Client: Ana** (`ana@fitsync.test`, phone-sized window)
1. **Today:** the week strip, Maria's plan day with its first suggestion, calories and macros against the target,
   water, weight. **Start workout**: one exercise at a time, the next set prefilled from the suggestion; log sets,
   try **Undo** / **Redo**, change a logged set, open the **rest timer**, then **Complete workout**: totals, new
   records and the next targets chosen by the progression engine.
2. **Train:** the plan week by week; the **exercise library** → an exercise → its **history** (record, chart,
   strategy).
3. **Eat:** the day's meals and water (**+250 ml**); **Add food** → search "oat" → pick a portion → add; open
   **My recipes**, or build a new **recipe** with a sub-recipe (the Composite pattern).
4. **Weight card** → **Body metrics** → **Log weight**.
5. **Social:** compare four weeks with Dan, **View profile** (only what Dan shares with friends: the Proxy),
   answer Radu's request, open the active challenge (the workout just completed counts) or join Dan's open one.
6. **Me:** profile and goal, the weekly and monthly **reports** (open one, Export CSV), **Privacy** (set Workouts to
   Private, then open Ana's profile from Dan's account: the Proxy hides them), **Notifications**.

**Coach: Maria** (`maria@fitsync.test`, laptop window)
7. **Clients:** Ana's new suggestions are in the queue: **Approve**, **Modify** or **Block**; invite a client by
   email; click a client's name for their **progress report**.
8. **Plan templates:** open the template, **Duplicate** it or build a new one; **Clone & assign** to Radu with
   "Adjust sets and reps for this client": the client gets an adjusted copy, the template stays as it is (the
   Prototype pattern).

**Back to Ana:** the next workout starts with the weights Maria approved.

**A new account:** **Create account** → the profile setup asks for body data, formula and goal, then Today.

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
