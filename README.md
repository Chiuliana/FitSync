<div align="center">

# FitSync

**Workout and nutrition tracking for clients, coaches and administrators**

[![CI](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml/badge.svg)](https://github.com/Chiuliana/FitSync/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F)
![React](https://img.shields.io/badge/React-19-61DAFB)
![TypeScript](https://img.shields.io/badge/TypeScript-7-3178C6)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-336791)

</div>

---

FitSync lets **clients** log workouts, meals, water and body weight; **coaches** build training plans, assign them
and review their clients' progress; **administrators** manage accounts and the exercise and food catalogues.
After every workout, a progression engine suggests the next weight and reps based on the client's goal.

It is built as a **modular monolith** with **hexagonal modules** and implements **all 15 GoF design patterns** listed
in the project requirements.

## Table of contents
- [Features](#features)
- [Screenshots](#screenshots)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Installation](#installation)
  - [Run with Docker (recommended)](#run-with-docker-recommended)
  - [Run for development](#run-for-development)
- [Demo accounts](#demo-accounts)
- [Running the tests](#running-the-tests)
- [Architecture](#architecture)
- [Design patterns](#design-patterns)
- [Project structure](#project-structure)
- [Documentation](#documentation)
- [License](#license)

## Features

| Module | What it does |
|---|---|
| **Identity** | Registration, JWT login with a refresh token (the session renews itself for 7 days), roles (client, coach, admin), profile with the client's goal, account administration (change role, suspend), GDPR data export and account deletion |
| **Training** | Exercise catalogue, workout logging with undo/redo, workout history, records (max weight, estimated 1RM, volume) and a progression engine that suggests the next weight and reps |
| **Nutrition** | Food search (local catalogue + Open Food Facts), recipes made of foods and sub-recipes, meal and water logging, daily calorie, macro and water targets from the chosen BMR formula and goal |
| **Body Metrics** | Body weight with a 7-day moving average, body measurements (waist, chest, arm, thigh) |
| **Coaching** | Plan templates (weeks → days → exercises), coach–client link by invitation (either side can end it), personalised plan copies per client, review of progression suggestions (approve, modify, block), comments on sessions, client progress |
| **Social** | Friend requests, blocking, comparison with friends (volume, records, consistency), per-data privacy settings (Private, Coach, Friends, Public), challenges between friends with automatic workout counting |
| **Notification** | In-app and email notifications for new plans, personal records, suggestions and challenges; emails are logged, retried, rate-limited and sent in the background after commit; preferences per type and channel |
| **Reporting** | Client daily dashboard, weekly and monthly reports, per-client report for coaches, CSV export |

The web app is an installable **PWA**: a mobile layout for clients and a desktop layout for coaches and
administrators.

## Screenshots

| Today | Nutrition | Exercise history | Friends | Weekly report |
|---|---|---|---|---|
| ![Today](docs/screenshots/client-today.png) | ![Nutrition](docs/screenshots/client-nutrition.png) | ![Exercise history](docs/screenshots/client-exercise-history.png) | ![Friends](docs/screenshots/client-social.png) | ![Weekly report](docs/screenshots/client-report.png) |

**Coach: clients and suggestion queue**
![Coach clients](docs/screenshots/coach-clients.png)

**Coach: plan templates**
![Plan templates](docs/screenshots/coach-plan-templates.png)

**Coach: client progress report**
![Client progress report](docs/screenshots/coach-client-report.png)

**Administrator: catalogue**
![Admin catalogue](docs/screenshots/admin-catalog.png)

## Tech stack

| Layer | Technologies |
|---|---|
| Backend | Java 25, Spring Boot 4.1, Spring Modulith, Spring Data JPA, Spring Security (JWT), Flyway, springdoc-openapi |
| Database | PostgreSQL 17 (one schema per module) |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS, TanStack Query, PWA |
| Testing | JUnit 5, Testcontainers, ArchUnit, JaCoCo, Vitest, Testing Library |
| DevOps | Docker, Docker Compose, nginx, GitHub Actions, Mailpit (development email) |

## Getting started

### Prerequisites

| Tool | Version | Needed for |
|---|---|---|
| [Git](https://git-scm.com/) | any | cloning the repository |
| [Docker Desktop](https://www.docker.com/products/docker-desktop/) (or Docker Engine + Compose v2) | recent | running the whole system, and the backend tests |
| [JDK](https://adoptium.net/) | 25 | development only (running the backend outside Docker) |
| [Node.js](https://nodejs.org/) | 24 | development only (running the web app outside Docker) |

To only run the application, **Docker is all you need**: Java and Node are used inside the containers.

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/Chiuliana/FitSync.git
   cd FitSync
   ```

2. **Configure the environment (optional)**

   Without a `.env` file, the system uses safe local development defaults. To set your own database password and
   JWT signing key:
   ```bash
   cp .env.example .env
   openssl rand -base64 48   # paste the output as FITSYNC_SECURITY_JWT_SECRET in .env
   ```

   | Variable | Description | Default |
   |---|---|---|
   | `POSTGRES_DB` | Database name | `fitsync` |
   | `POSTGRES_USER` | Database user | `fitsync` |
   | `POSTGRES_PASSWORD` | Database password | `fitsync` |
   | `FITSYNC_SECURITY_JWT_SECRET` | Key that signs login tokens (at least 32 bytes) | development key (a warning is logged) |

### Run with Docker (recommended)

Start the whole system (database, mail server, backend and web app) with one command:

```bash
docker compose up --build
```

The first run builds the images and takes a few minutes. When it is ready:

| Service | URL |
|---|---|
| Web app | http://localhost:3000 |
| REST API | http://localhost:8080 |
| API documentation (Swagger UI) | http://localhost:8080/swagger-ui.html |
| Health check | http://localhost:8080/actuator/health |
| Mail inbox (Mailpit) | http://localhost:8025 |

Open http://localhost:3000 and sign in with one of the [demo accounts](#demo-accounts).

Useful commands:

```bash
docker compose up -d --build   # start in the background
docker compose logs -f backend # follow the backend logs
docker compose down            # stop (data is kept)
docker compose down -v         # stop and delete all data (the next start loads fresh demo data)
```

> **On a phone:** connect it to the same network and open `http://<your-computer's-IP>:3000`.
> Browsers offer "Install" / "Add to Home Screen" only over HTTPS or on `localhost`.

### Run for development

Run the database and mail server in Docker, and the backend and web app on your machine with live reload.

1. **Start the database and mail server**
   ```bash
   docker compose up -d postgres mailpit
   ```

2. **Start the backend** (http://localhost:8080)
   ```bash
   cd backend
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo   # "demo" loads the demo accounts; omit it for an empty system
   ```
   On Windows use `mvnw.cmd` instead of `./mvnw`. You can also run `FitSyncApplication` from your IDE.

3. **Start the web app** (http://localhost:5173), in a second terminal
   ```bash
   cd web
   npm install
   npm run dev
   ```
   The Vite dev server forwards `/api` to the backend on port 8080 and reloads on every change.

## Demo accounts

There are two ways to try FitSync:

- **Create your own account:** on the sign-in page choose **Create account** (client or coach). The profile setup
  then asks for body data, BMR formula and goal.
- **Use a demo account** to see every feature with four weeks of history already in place: workouts, meals, water,
  weigh-ins, a coach's plan, friendships and challenges.

Every demo account uses the password **`demo-2026`**.

| Account | Role | What it shows |
|---|---|---|
| `ana@fitsync.test` | Client | The main client: plan from Maria, workout history and records, meals and water, weight trend, friend Dan, a request from Radu, an active and an open challenge |
| `maria@fitsync.test` | Coach | Clients Ana and Radu (and an invitation to Dan); suggestions waiting for review |
| `dan@fitsync.test` | Client | Ana's friend; shares his workouts with friends; has a pending invitation from Maria |
| `radu@fitsync.test` | Client | Maria's second client, on a machine plan |
| `admin@fitsync.test` | Admin | Users & roles, exercise and food catalogues |
| `lena@fitsync.test` | Client | A suspended spam account (blocked by Ana): signing in is refused |

A step-by-step tour of the main features with these accounts is in [`docs/demo.md`](docs/demo.md).

> **Note:** the demo accounts are fictional (`.test` is a reserved domain) and are created only by the `demo` Spring
> profile, for local evaluation. The data is dated relative to the day it is loaded; to reset it, run
> `docker compose down -v`, then `docker compose up`. Turn the `demo` profile off in any real deployment.

## Running the tests

```bash
# Backend: unit, integration (Testcontainers + PostgreSQL) and architecture tests, plus the coverage check
cd backend
./mvnw verify          # Docker must be running; coverage report: target/site/jacoco/index.html

# Frontend
cd ../web
npm test               # Vitest
npm run typecheck      # TypeScript check
npm run build          # production build
```

All of these run on every push and pull request in [GitHub Actions](.github/workflows/ci.yml).

## Architecture

FitSync is a **modular monolith**: one deployable Spring Boot application split into independent business modules
(Identity, Training, Nutrition, Body Metrics, Coaching, Social, Notification, Reporting).

- **Hexagonal modules:** each module has `domain`, `application` and `infrastructure` layers; the domain does not
  depend on Spring or JPA.
- **Module boundaries** are enforced by Spring Modulith and ArchUnit tests: modules talk only through public
  contracts and domain events.
- **Schema per module:** each module owns its own PostgreSQL schema and Flyway migration history.
- **Domain events** connect modules (e.g. a completed workout updates challenges and sends notifications) through a
  custom dispatcher.

The decisions behind these choices are recorded in the [Architecture Decision Records](docs/adr/README.md).

## Design patterns

The 15 GoF patterns, where each one lives and the test that proves it. Each name links to its section in
[`docs/patterns.md`](docs/patterns.md) (problem → solution → class diagram → code → test).

| # | Pattern | Module | Main classes | Test |
|---|---|---|---|---|
| 1 | [Builder](docs/patterns.md#1-builder) | Training | [`WorkoutSessionBuilder`](backend/src/main/java/com/fitsync/training/domain/WorkoutSessionBuilder.java) | [`WorkoutSessionBuilderTest`](backend/src/test/java/com/fitsync/training/domain/WorkoutSessionBuilderTest.java) |
| 2 | [Prototype](docs/patterns.md#2-prototype) | Coaching | [`PlanTemplate`](backend/src/main/java/com/fitsync/coaching/domain/PlanTemplate.java) | [`PlanTemplatePrototypeTest`](backend/src/test/java/com/fitsync/coaching/domain/PlanTemplatePrototypeTest.java) |
| 3 | [Factory Method](docs/patterns.md#3-factory-method) | Notification | [`NotificationSenderCreator`](backend/src/main/java/com/fitsync/notification/domain/NotificationSenderCreator.java), [`InAppSenderCreator`](backend/src/main/java/com/fitsync/notification/application/InAppSenderCreator.java), [`EmailSenderCreator`](backend/src/main/java/com/fitsync/notification/infrastructure/EmailSenderCreator.java) | [`NotificationSenderCreatorTest`](backend/src/test/java/com/fitsync/notification/domain/NotificationSenderCreatorTest.java) |
| 4 | [Abstract Factory](docs/patterns.md#4-abstract-factory) | Training + Nutrition | [`GoalProfileFactory`](backend/src/main/java/com/fitsync/training/domain/GoalProfileFactory.java), [`GoalProfileFactory`](backend/src/main/java/com/fitsync/nutrition/domain/GoalProfileFactory.java) | [`ProfileClientGoalsTest`](backend/src/test/java/com/fitsync/training/infrastructure/ProfileClientGoalsTest.java) |
| 5 | [Composite](docs/patterns.md#5-composite) | Nutrition | [`NutritionItem`](backend/src/main/java/com/fitsync/nutrition/domain/NutritionItem.java), [`FoodPortion`](backend/src/main/java/com/fitsync/nutrition/domain/FoodPortion.java), [`Recipe`](backend/src/main/java/com/fitsync/nutrition/domain/Recipe.java) | [`RecipeTest`](backend/src/test/java/com/fitsync/nutrition/domain/RecipeTest.java) |
| 6 | [Proxy (protection)](docs/patterns.md#6-proxy-protection) | Social | [`ProgressReader`](backend/src/main/java/com/fitsync/social/domain/ProgressReader.java), [`PrivacyProgressProxy`](backend/src/main/java/com/fitsync/social/domain/PrivacyProgressProxy.java), [`DefaultProgressReader`](backend/src/main/java/com/fitsync/social/infrastructure/DefaultProgressReader.java) | [`PrivacyProgressProxyTest`](backend/src/test/java/com/fitsync/social/domain/PrivacyProgressProxyTest.java) |
| 7 | [Adapter](docs/patterns.md#7-adapter) | Nutrition | [`FoodCatalog`](backend/src/main/java/com/fitsync/nutrition/domain/FoodCatalog.java), [`OpenFoodFactsAdapter`](backend/src/main/java/com/fitsync/nutrition/infrastructure/OpenFoodFactsAdapter.java) | [`OpenFoodFactsAdapterTest`](backend/src/test/java/com/fitsync/nutrition/infrastructure/OpenFoodFactsAdapterTest.java) |
| 8 | [Facade](docs/patterns.md#8-facade) | Reporting | [`DashboardFacade`](backend/src/main/java/com/fitsync/reporting/application/DashboardFacade.java) | [`DashboardFacadeTest`](backend/src/test/java/com/fitsync/reporting/application/DashboardFacadeTest.java) |
| 9 | [Decorator](docs/patterns.md#9-decorator) | Notification | [`SenderDecorator`](backend/src/main/java/com/fitsync/notification/domain/SenderDecorator.java), [`LoggingSenderDecorator`](backend/src/main/java/com/fitsync/notification/domain/LoggingSenderDecorator.java), [`RateLimitSenderDecorator`](backend/src/main/java/com/fitsync/notification/domain/RateLimitSenderDecorator.java), [`RetrySenderDecorator`](backend/src/main/java/com/fitsync/notification/domain/RetrySenderDecorator.java), [`AfterCommitSenderDecorator`](backend/src/main/java/com/fitsync/notification/infrastructure/AfterCommitSenderDecorator.java) | [`SenderDecoratorsTest`](backend/src/test/java/com/fitsync/notification/domain/SenderDecoratorsTest.java) |
| 10 | [Strategy](docs/patterns.md#10-strategy) | Training + Nutrition | [`ProgressionStrategy`](backend/src/main/java/com/fitsync/training/domain/ProgressionStrategy.java), [`BmrFormula`](backend/src/main/java/com/fitsync/nutrition/domain/BmrFormula.java) | [`ProgressionStrategiesTest`](backend/src/test/java/com/fitsync/training/domain/ProgressionStrategiesTest.java) |
| 11 | [Observer](docs/patterns.md#11-observer) | Shared kernel | [`DomainEventDispatcher`](backend/src/main/java/com/fitsync/sharedkernel/DomainEventDispatcher.java), [`DomainEventRouter`](backend/src/main/java/com/fitsync/sharedkernel/infrastructure/DomainEventRouter.java) | [`DomainEventRouterTest`](backend/src/test/java/com/fitsync/sharedkernel/infrastructure/DomainEventRouterTest.java) |
| 12 | [State](docs/patterns.md#12-state) | Social | [`Challenge`](backend/src/main/java/com/fitsync/social/domain/Challenge.java), [`ChallengeState`](backend/src/main/java/com/fitsync/social/domain/ChallengeState.java) | [`ChallengeStateTest`](backend/src/test/java/com/fitsync/social/domain/ChallengeStateTest.java) |
| 13 | [Command](docs/patterns.md#13-command) | Training | [`LogCommand`](backend/src/main/java/com/fitsync/training/domain/LogCommand.java), [`CommandHistory`](backend/src/main/java/com/fitsync/training/domain/CommandHistory.java) | [`CommandHistoryTest`](backend/src/test/java/com/fitsync/training/domain/CommandHistoryTest.java) |
| 14 | [Chain of Responsibility](docs/patterns.md#14-chain-of-responsibility) | Training | [`SetValidationChain`](backend/src/main/java/com/fitsync/training/domain/SetValidationChain.java), [`SetValidationHandler`](backend/src/main/java/com/fitsync/training/domain/SetValidationHandler.java), [`ProgressionChain`](backend/src/main/java/com/fitsync/training/domain/ProgressionChain.java) | [`SetValidationRulesTest`](backend/src/test/java/com/fitsync/training/domain/SetValidationRulesTest.java) |
| 15 | [Template Method](docs/patterns.md#15-template-method) | Reporting | [`ReportGenerator`](backend/src/main/java/com/fitsync/reporting/domain/ReportGenerator.java), [`WeeklyReport`](backend/src/main/java/com/fitsync/reporting/domain/WeeklyReport.java) | [`ReportGeneratorTest`](backend/src/test/java/com/fitsync/reporting/domain/ReportGeneratorTest.java) |

## Project structure

```
FitSync/
├── backend/                 Spring Boot application
│   ├── src/main/java/com/fitsync/
│   │   ├── identity/        accounts, authentication, profiles
│   │   ├── training/        exercises, workouts, progression
│   │   ├── nutrition/       foods, recipes, meals, targets
│   │   ├── metrics/         body weight and measurements
│   │   ├── coaching/        plan templates, coach–client link
│   │   ├── social/          friends, privacy, challenges
│   │   ├── notification/    in-app and email notifications
│   │   ├── reporting/       dashboard and reports
│   │   └── sharedkernel/    domain events and shared types
│   └── src/main/resources/  configuration, Flyway migrations, demo data
├── web/                     React + TypeScript PWA (served by nginx)
├── docs/                    specification, patterns, ADRs, diagrams, screenshots
├── docker-compose.yml       the whole system with one command
└── .env.example             environment variables template
```

## Documentation

| Document | Content |
|---|---|
| [`docs/specification.md`](docs/specification.md) | Project specification |
| [`docs/requirements.md`](docs/requirements.md) | Functional and non-functional requirements |
| [`docs/patterns.md`](docs/patterns.md) | Design pattern catalogue |
| [`docs/adr/`](docs/adr/README.md) | Architecture Decision Records |
| [`docs/diagrams/`](docs/diagrams/README.md) | Use case, component, deployment, domain, sequence and pattern diagrams (PlantUML) |
| [`docs/ui-design.md`](docs/ui-design.md) | UI design |
| [`docs/demo.md`](docs/demo.md) | Demo walk-through with the demo accounts |
| Swagger UI | http://localhost:8080/swagger-ui.html (while the backend is running) |

## License

This project is licensed under the [MIT License](LICENSE).
