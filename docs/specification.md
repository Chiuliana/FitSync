# FitSync – Final System Specification

Nov 4, 2026 · Iuliana Chichioi

## 1. Overview

FitSync is a multi-user web application (PWA) in which clients log their workouts, nutrition, water intake and body weight, coaches assign plans and track progress, and the system automatically suggests weight increases when the user progresses.

**Title:** FitSync – Information system for monitoring and coordinating workouts and nutrition, with controlled social sharing.

**Actors:**

| Actor | What they do in the system |
| --- | --- |
| Client | Logs workouts, meals, water, body weight; receives progression suggestions; shares progress; takes part in challenges |
| Coach | Creates plan templates, assigns them to clients, tracks progress, approves or modifies suggestions |
| Administrator | Manages accounts, roles, the exercise and food catalog; moderates content |

**Motivation:** the project comes from a real personal need; the author will actually use the application at the gym, and real data will support the demonstration.

## 2. Functional requirements

The system covers 30 functional requirements grouped into the 9 modules; the codes (FR-xx) are used in the report, in tests and in commit messages.

**Prioritization:** everything not marked is part of **Phase 1 (mandatory)**. Items marked **(Phase 2)** are implemented only after the checkpoint in section 12; anything not finished goes into the "Scope & Future Work" section of the report (section 13).

**Identity & Access**

- FR-01 Registration, JWT authentication and session refresh (refresh token – **Phase 2**).
- FR-02 Three roles (Client, Coach, Admin) with distinct permissions.
- FR-03 Profile: age, sex, height, activity level, goal (cut, bulk, maintain).
  **Training**

- FR-04 Exercise catalog (muscle group, equipment, type: compound or isolation, minimum weight step).
- FR-05 Workout session: exercises, sets, reps, weight, RPE, notes.
- FR-06 Machine photos attached to an exercise or a session (machine setting, seat position). **(Phase 2)**
- FR-07 Undo/redo for the latest logging actions.
- FR-08 Per-exercise history and automatic detection of personal records: maximum weight (estimated 1RM and volume – **Phase 2**).
- FR-09 **Progression suggestion:** after each session, the system proposes the weight and reps for the next workout (details in section 7).
  **Nutrition**

- FR-10 Meal logging from the food database (local + external API) or manual entry.
- FR-11 Recipes composed of foods and sub-recipes, with automatically calculated macronutrients.
- FR-12 Calorie and macronutrient target calculated from the chosen formula and the goal.
- FR-13 Water logging with a daily target.
  **Body Metrics**

- FR-14 Body weight logging (measurements: waist, arm, chest, etc. – **Phase 2**).
- FR-15 Progress charts and a 7-day moving average of body weight.
  **Coaching**

- FR-16 The coach creates plan templates (weeks → days → exercises → target sets).
- FR-17 Assignment of a cloned, personalized plan to each client.
- FR-18 The coach sees clients' progress and approves, modifies or blocks progression suggestions (session comments – **Phase 2**).
  **Social**

- FR-19 Friend requests: send, accept, reject (block – **Phase 2**).
- FR-20 Separate visibility per data type (weight, photos, workouts, nutrition): Private, Coach, Friends, Public.
- FR-21 Comparison with friends on permitted metrics (weekly volume, records, consistency). **(Phase 2)**
- FR-22 Challenges (e.g. "12 workouts in 30 days") with invitations and automatic completion (leaderboard – **Phase 2**).
  **Media**

- FR-23 Photo upload (resizing, thumbnails), local or cloud storage. **(Phase 2)**
  **Notification**

- FR-24 In-app and email notifications: new plan, personal record, progression suggestion, challenge invitation, challenge finished.
- FR-25 Notification preferences per type and channel. **(Phase 2)**
  **Reporting**

- FR-26 Daily dashboard (calories, water, workout, weight) on a single screen.
- FR-27 Weekly and monthly report for the client; per-client report for the coach.
- FR-28 CSV export (PDF – **Phase 2**).
  **Administration**

- FR-29 User and role management, administration of the exercise and food catalog. In Phase 1 the catalog comes from a Flyway seed, and the Admin role exists only in security; **administration UI – Phase 2**.
- FR-30 Export and deletion of personal data on request (GDPR). **(Phase 2)**
## 3. Non-functional requirements

Each non-functional requirement has a measurable criterion so it can be verified in the demonstration.

| Code | Category | Requirement | How it is verified |
| --- | --- | --- | --- |
| NFR-01 | Security | Passwords hashed with BCrypt (Spring Security), JWT with 15 min expiry (refresh token – Phase 2), HTTPS | Integration test on protected endpoints |
| NFR-02 | Security | Resource-level authorization: nobody sees another user's data without permission | Tests on the privacy proxy |
| NFR-03 | Privacy | GDPR compliance: data export and deletion **(Phase 2)** | Dedicated endpoint + test |
| NFR-04 | Performance | Logging a set < 300 ms; dashboard < 500 ms | Measurements in logs |
| NFR-05 | Usability | Mobile-first; logging a set in at most 3 taps | Demonstration on a phone |
| NFR-06 | Availability | Offline logging in the PWA, sync on reconnect **(Phase 2)** | Demonstration in airplane mode |
| NFR-07 | Maintainability | Decoupled modules; domain without Spring or JPA dependencies | Spring Modulith (`verify()`) + ArchUnit in CI |
| NFR-08 | Testability | Coverage ≥ 70% on the domain and application layers | JaCoCo report in CI |
| NFR-09 | Portability | Full startup with `docker compose up` | README |
| NFR-10 | Observability | Structured logs (SLF4J + Logback, JSON format), health checks | `/actuator/health` endpoint |
| NFR-11 | Documentation | Automatically documented API (springdoc-openapi) | Swagger UI page |

## 4. Architecture

The system is a **modular monolith with hexagonal architecture (Ports & Adapters)** inside each module, and modules communicate with each other only through public interfaces and domain events.

**Why this architecture:**

- **No microservices.** For a single developer, microservices would bring networking, multiple deployments and distributed consistency with no benefit at this scale. The modular monolith keeps the boundaries and allows a module to be extracted later.
- **Isolated domain.** Hexagonal architecture makes the domain testable without a database or framework; external dependencies (food API, photo storage, email) are replaceable adapters.
- **Modules decoupled through events.** Training does not know about Social or Notification; the `WorkoutCompleted` event triggers their reactions.
- **Automatically verified architecture.** Spring Modulith and ArchUnit check the boundaries between modules and between layers on every build; domain cannot import Spring or JPA.
  **Layers of a module:**

| Layer (package) | Contains | Depends on |
| --- | --- | --- |
| domain | entities, value objects, rules, domain events, ports (interfaces) | only `sharedkernel` |
| application | commands and queries, handlers, DTOs, validation | domain |
| infrastructure | JPA entities and repositories, external adapters, port implementations | application, domain |
| web | the module's REST controllers | application |

**Components (modules):**

| Module | Responsibility | Published events |
| --- | --- | --- |
| Identity & Access | accounts, roles, JWT, profile | `UserRegistered` |
| Training | exercises, sessions, sets, records, progression | `WorkoutCompleted`, `PersonalRecordAchieved`, `ProgressionSuggested` |
| Nutrition | foods, recipes, meals, water, calorie targets | `DailyTargetReached` |
| Body Metrics | weight, measurements | `BodyWeightLogged` |
| Coaching | coach–client relationship, templates, plan assignment | `PlanAssigned` |
| Social | friends, privacy, comparisons, challenges | `ChallengeStarted`, `ChallengeFinished` |
| Media **(Phase 2)** | photo upload and storage | `PhotoUploaded` |
| Notification | in-app and email delivery | — (consumes only) |
| Reporting | dashboard, reports, export | — (reads only) |

[embedded content: component diagram · 9 modules, 4 external dependencies]

Requests enter a module through the API; modules send events to each other through the SharedKernel, and external systems are reached only through the adapters in Infrastructure. Training is highlighted because it hosts the progression engine.

The Media module remains in the architecture (the component diagram shows it), but it is implemented in Phase 2; in Phase 1 the system has 8 functional modules.

## 5. Technology stack

The backend is Java 25 (LTS) with Spring Boot 4.1, and the frontend is React with TypeScript, delivered as a PWA installable on a phone.

| Area | Technology | Role |
| --- | --- | --- |
| Backend | Java 25, Spring Boot 4.1, Spring Web MVC | REST API |
| Modularity | Spring Modulith 2.1 | module boundaries, inter-module events, generated documentation |
| Build | Maven | dependencies, build, reports |
| Persistence | Spring Data JPA (Hibernate), PostgreSQL 17, Flyway | database, per-schema migrations |
| Mapping | hand-written mappers (MapStruct only for flat DTOs, if needed) | conversion domain ↔ JPA entities and DTOs |
| Authentication | Spring Security + OAuth2 Resource Server (JWT) | accounts, roles |
| Validation | Jakarta Bean Validation | command validation |
| Internal messaging | custom command and event dispatcher | Command + Observer visible in the code |
| Jobs | Spring `@Scheduled` | weekly reports, challenge completion |
| Images **(Phase 2)** | Thumbnailator | resizing, thumbnails |
| Logging | SLF4J + Logback (JSON) | structured logs |
| Frontend | React 19, TypeScript, Vite | user interface |
| Frontend data | TanStack Query, React Router | caching, routing |
| UI | Tailwind CSS + shadcn/ui, Recharts | components, charts |
| PWA | vite-plugin-pwa (install – Phase 1), IndexedDB (offline logging – Phase 2) | installation, offline logging |
| Testing | JUnit 5, AssertJ, Mockito, Testcontainers, ArchUnit, Spring Modulith Test, Vitest | unit, integration, architecture |
| DevOps | Docker Compose (including Mailpit for email, the maintained successor of MailHog), GitHub Actions | local run, CI |
| Documentation | springdoc-openapi (Swagger UI), PlantUML | API, diagrams |

The custom dispatcher is a deliberate decision: its interfaces live in `sharedkernel`, with no Spring dependencies, and the infrastructure implementation builds on Spring events. This keeps Command and Observer visible in the code and the domain independent of the framework.

Versions were verified on 11 November 2026 ([Spring Modulith releases](https://github.com/spring-projects/spring-modulith/releases)).

## 6. Project structure

The repository has a single Spring Boot (Maven) project in `backend/`, in which each module is a top-level package; the frontend lives in `web/`, and versioned documentation in `docs/`.

```text
FitSync/
├─ backend/
│  ├─ pom.xml
│  └─ src/
│     ├─ main/java/com/fitsync/
│     │  ├─ FitSyncApplication.java
│     │  ├─ sharedkernel/            # Entity, ValueObject, DomainEvent, dispatcher, Result
│     │  ├─ training/
│     │  │  ├─ domain/               # entities, rules, events, ports (no Spring/JPA)
│     │  │  ├─ application/          # commands, queries, handlers, DTOs
│     │  │  ├─ infrastructure/       # JPA entities and repositories, adapters
│     │  │  ├─ web/                  # REST controllers
│     │  │  └─ contracts/            # public API used by other modules
│     │  ├─ nutrition/  metrics/  coaching/  social/
│     │  └─ identity/   media/    notification/  reporting/
│     ├─ main/resources/db/migration/  # Flyway, one folder per schema
│     └─ test/java/com/fitsync/
│        ├─ training/ …               # unit and integration tests per module
│        └─ architecture/            # ModularityTests (Spring Modulith), LayerRulesTests (ArchUnit)
├─ web/                              # React + TypeScript (PWA)
│  └─ src/features/{training,nutrition,social,coach,admin}
├─ docs/
│  ├─ diagrams/*.puml                # PlantUML
│  ├─ adr/                           # Architecture Decision Records
│  └─ patterns.md                    # design pattern catalogue
├─ docker-compose.yml
├─ .github/workflows/ci.yml
└─ README.md
```

**Dependency rules (verified in CI with Spring Modulith and ArchUnit):**

1. `*.domain` imports only `sharedkernel` and the JDK; no Spring, JPA or Jackson.
2. `*.application` depends only on its own domain and on `sharedkernel`.
3. A module accesses another module only through that module's `contracts` package and through events; all other packages are internal (`ApplicationModules.verify()`).
4. Each module has its own PostgreSQL schema (`training`, `nutrition`, `social`, etc.), with separate Flyway migrations; there are no joins across schemas.
   JPA entities live in `infrastructure` and are mapped to domain objects by small hand-written mappers, so the domain stays free of framework annotations. The mappers call the aggregate's `reconstitute` factory explicitly: aggregates have no public setters or no-argument constructors, which a generated mapper (MapStruct) would need. Unlike separate projects in .NET, these rules are not enforced by the compiler but by tests that fail the build in CI.

## 7. The progression engine

After each completed session, the system analyzes the latest sessions of each exercise and proposes the weight and reps for the next workout; the coach can accept, modify or block the suggestion.

**Rules (evaluated in this order):**

1. **Deload.** If there is no progress for 3 consecutive sessions, suggest −10% of the weight.
2. **Too hard.** If in the last session RPE ≥ 9.5 or reps fell below the bottom of the range, keep the weight.
3. **Increase.** If all sets hit the target reps with RPE ≤ 8 in 2 sessions in a row, increase the weight by the exercise's step.
4. **Hold.** In any other case, keep the weight and target one more rep.
   **Progression strategies (chosen per exercise):**

| Strategy | Suitable for | Increase rule |
| --- | --- | --- |
| Linear | compound exercises, beginners | +2.5 kg (upper body) / +5 kg (legs) on each success |
| Double progression | isolation exercises, machines | within the 8–12 range, increase reps; at 12 on all sets, +minimum step and back to 8 |
| RPE-based | advanced lifters | adjust the weight so the target RPE (e.g. 8) stays constant |

The increase step comes from the exercise (the smallest plate or machine increment); it is not fixed.

**Flow:** `CompleteWorkoutCommand` → `WorkoutCompleted` event → `ProgressionSuggestionHandler` fetches the history, chooses the strategy, runs the rule chain → saves the `ProgressionSuggestion` (status: Proposed) → `ProgressionSuggested` → notification. In the next session, the suggestion appears prefilled in the logging form.

**Patterns used:** Strategy (the strategies), Chain of Responsibility (the rules), Observer (event-driven triggering), Abstract Factory (the goal chooses the default strategy).

```java
public interface ProgressionStrategy {
    ProgressionSuggestion suggest(ExerciseHistory history);
}
 
public abstract class ProgressionRule {
    private ProgressionRule next;
 
    public ProgressionRule setNext(ProgressionRule next) {
        this.next = next;
        return next;
    }
 
    public ProgressionSuggestion evaluate(ExerciseHistory h, ProgressionStrategy s) {
        return tryApply(h, s)
            .or(() -> Optional.ofNullable(next).map(n -> n.evaluate(h, s)))
            .orElseGet(() -> ProgressionSuggestion.hold(h.lastWeight()));
    }
 
    protected abstract Optional<ProgressionSuggestion> tryApply(ExerciseHistory h, ProgressionStrategy s);
}
 
public final class DeloadRule extends ProgressionRule {
    private static final BigDecimal DELOAD_FACTOR = new BigDecimal("0.9");
 
    @Override
    protected Optional<ProgressionSuggestion> tryApply(ExerciseHistory h, ProgressionStrategy s) {
        return h.stalledSessions() >= 3
            ? Optional.of(ProgressionSuggestion.deload(h.lastWeight().multiply(DELOAD_FACTOR)))
            : Optional.empty();
    }
}
 
public final class IncreaseRule extends ProgressionRule {
    @Override
    protected Optional<ProgressionSuggestion> tryApply(ExerciseHistory h, ProgressionStrategy s) {
        return h.hitAllTargetsInLast(2, 8) ? Optional.of(s.suggest(h)) : Optional.empty();
    }
}
```

Unit tests cover each rule and each strategy with hand-built histories (e.g. 3 stalled sessions → deload).

## 8. Design pattern catalogue

The system implements 15 GoF patterns, excluding Singleton: 4 creational, 5 structural and 6 behavioral, each tied to a concrete domain problem. All 15 are part of Phase 1.

| # | Category | Pattern | Module | Problem solved | Main classes |
| --- | --- | --- | --- | --- | --- |
| 1 | Creational | Builder | Training | A session has many optional fields and is built step by step | `WorkoutSessionBuilder`, `PlanTemplateBuilder` |
| 2 | Creational | Prototype | Coaching | The coach reuses a template for many clients | `Prototype<T>`, `PlanTemplate.deepCopy()` |
| 3 | Creational | Factory Method | Notification | The sender depends on the channel (email, in-app) | `NotificationSenderCreator`, `EmailSenderCreator`, `InAppSenderCreator` |
| 4 | Creational | Abstract Factory | Nutrition + Training | The goal requires a consistent family: calorie target + progression strategy | `GoalProfileFactory`, `CutProfileFactory`, `BulkProfileFactory`, `MaintainProfileFactory` |
| 5 | Structural | Composite | Nutrition | A recipe contains foods and sub-recipes; macronutrients are calculated recursively | `NutritionItem`, `FoodPortion`, `Recipe` |
| 6 | Structural | Proxy (protection) | Social | A friend's data is exposed only according to privacy settings | `ProgressReader`, `DefaultProgressReader`, `PrivacyProgressProxy` |
| 7 | Structural | Adapter | Nutrition (Media – Phase 2) | The external food API has a different interface from the internal port; in Phase 2, photo storage too | `FoodCatalog` ← `OpenFoodFactsAdapter`; Phase 2: `PhotoStorage` ← `LocalDiskAdapter`, `S3StorageAdapter` |
| 8 | Structural | Facade | Reporting | The dashboard needs data from 4 modules in a single call | `DashboardFacade` |
| 9 | Structural | Decorator | Notification | Logging, retry and rate limiting without modifying the sender | `LoggingSenderDecorator`, `RetrySenderDecorator`, `RateLimitSenderDecorator` |
| 10 | Behavioral | Strategy | Nutrition, Training | Interchangeable calorie formulas and progression methods | `BmrFormula` (`MifflinStJeor`, `HarrisBenedict`, `KatchMcArdle`), `ProgressionStrategy` |
| 11 | Behavioral | Observer | sharedkernel | Modules react to events without knowing each other | `DomainEventDispatcher`, `DomainEventHandler<T>` |
| 12 | Behavioral | State | Social | A challenge has different rules at each stage | `ChallengeState`: `Draft`, `Inviting`, `Active`, `Finished`, `Cancelled` |
| 13 | Behavioral | Command | Training | Undo/redo while logging (offline sync queue – Phase 2) | `LogCommand`, `AddSetLogCommand`, `EditSetLogCommand`, `RemoveSetLogCommand`, `CommandHistory` (the `Log` prefix keeps them apart from the dispatcher messages such as `AddSetCommand`) |
| 14 | Behavioral | Chain of Responsibility | Training | Progression rules and set validation are applied in order | `ProgressionRule` (`DeloadRule`, `IncreaseRule`…), `SetValidationHandler` |
| 15 | Behavioral | Template Method | Reporting | Reports share the same skeleton but have different content | `ReportGenerator` → `WeeklyReport`, `MonthlyReport`, `CoachClientReport` |

**How each pattern is documented in the report and in `docs/patterns.md`:** problem → why this pattern (and which alternative was rejected) → class diagram → link to the code file → the test that demonstrates it.

## 9. Core data model

The main entities are grouped into schemas, one per module; links between modules use IDs only (`UserId`), with no foreign keys across schemas. Entities that belong only to Phase 2 features (`Measurement`, `Photo`, `Preference`, `SessionExercise.PhotoId`) are created only in Phase 2, with new Flyway migrations.

| Schema | Entity | Key fields |
| --- | --- | --- |
| identity | User | Id, Email, Role, CreatedAt |
| identity | Profile | UserId, BirthDate, Sex, HeightCm, ActivityLevel, Goal |
| training | Exercise | Id, Name, MuscleGroup, Equipment, Type, WeightStepKg |
| training | WorkoutSession | Id, UserId, StartedAt, CompletedAt, Notes |
| training | SessionExercise | Id, SessionId, ExerciseId, Order, PhotoId? |
| training | SetEntry | Id, SessionExerciseId, Reps, WeightKg, Rpe, IsWarmup |
| training | PersonalRecord | UserId, ExerciseId, Kind, Value, AchievedAt |
| training | ProgressionSuggestion | Id, UserId, ExerciseId, WeightKg, TargetReps, Reason, Status |
| nutrition | Food | Id, Name, KcalPer100g, Protein, Carbs, Fat, ExternalId? |
| nutrition | Recipe / RecipeItem | Id, Name; RecipeId, FoodId? / SubRecipeId?, Grams |
| nutrition | MealEntry | Id, UserId, Date, MealType, FoodId? / RecipeId?, Grams |
| nutrition | WaterEntry | Id, UserId, LoggedAt, Ml |
| nutrition | DailyTarget | UserId, Kcal, Protein, Carbs, Fat, WaterMl, Formula |
| metrics | BodyWeight / Measurement | Id, UserId, Date, Kg / Kind, Cm |
| coaching | CoachClient | CoachId, ClientId, Since, Status |
| coaching | PlanTemplate → PlanWeek → PlanDay → PlanExercise | Id, OwnerId, Name; order, target sets and reps |
| coaching | PlanAssignment | Id, TemplateCopyId, ClientId, StartDate, Status |
| social | Friendship | RequesterId, AddresseeId, Status |
| social | PrivacySetting | UserId, DataType, Visibility |
| social | Challenge / ChallengeParticipant | Id, Type, Goal, StartDate, EndDate, State; UserId, Progress |
| media | Photo | Id, OwnerId, StorageKey, ThumbKey, CreatedAt |
| notification | Notification / Preference | Id, UserId, Type, Read; UserId, Type, Channel, Enabled |

## 10. Core REST API

All endpoints are under `/api/v1`, protected with JWT and automatically documented in Swagger; the list below is the core, not the full inventory.

| Method | Endpoint | Role | What it does |
| --- | --- | --- | --- |
| POST | `/auth/register`, `/auth/login` (`/auth/refresh` – Phase 2) | anyone | account, authentication |
| GET / PUT | `/me/profile` | all | profile and goal |
| GET | `/exercises` | all | exercise catalog |
| POST | `/workouts` | Client | starts a session |
| POST | `/workouts/{id}/sets` | Client | adds a set |
| POST | `/workouts/{id}/undo`, `/workouts/{id}/redo` | Client | undoes / redoes the last action |
| POST | `/workouts/{id}/complete` | Client | completes the session (triggers progression) |
| GET | `/exercises/{id}/suggestion` | Client | suggestion for the next workout |
| PUT | `/clients/{clientId}/suggestions/{id}` | Coach | approves, modifies or blocks the suggestion |
| GET | `/foods?query=` | all | food search (local + external API) |
| POST | `/meals`, `/water`, `/body-weight` | Client | daily logging |
| GET | `/dashboard?date=` | Client | the day's dashboard (Facade) |
| POST | `/coach/templates`, `/coach/templates/{id}/assign` | Coach | creates and assigns plans |
| GET | `/coach/clients/{id}/progress` | Coach | the client's progress |
| POST / PUT | `/friends`, `/friends/{id}` | Client | friend requests |
| PUT | `/me/privacy` | Client | visibility settings |
| GET | `/users/{id}/progress` | Client | a friend's progress (through the Proxy) |
| POST | `/challenges`, `/challenges/{id}/join` | Client | challenges |
| GET | `/reports/weekly`, `/reports/monthly`, `/reports/export?format=csv` | Client, Coach | reports and export |
| POST | `/photos` **(Phase 2)** | Client | photo upload |
| GET / PUT | `/admin/users`, `/admin/exercises`, `/admin/foods` **(Phase 2)** | Admin | administration |
| GET / DELETE | `/me/data` **(Phase 2)** | all | data export / deletion (GDPR) |

## 11. Required UML diagrams

The report contains 24 mandatory diagrams (plus 2 optional), all written in PlantUML in `docs/diagrams/` and exported as PNG for the report and presentation.

| Type | What it shows | Count |
| --- | --- | --- |
| Use case | actors and features (one package per module) | 1 |
| Component | modules, ports, adapters and external dependencies | 1 |
| Deployment | Docker containers: API, PostgreSQL, frontend, Mailpit | 1 |
| Class – domain | Training, Nutrition, Social entities | 3 |
| Class – patterns | one for each of the 15 patterns | 15 |
| Sequence | workout completion → progression → notification; viewing a friend's progress through the Proxy | 2 |
| State | the challenge lifecycle (complements the State pattern class diagram) | 1 |
| Activity **(optional, Phase 2)** | evaluation of progression rules; plan assignment by the coach | 2 |

If the professor asks for fewer diagrams, the 15 pattern diagrams can be grouped into one diagram per category (3 instead of 15).

## 12. Implementation plan

Implementation takes 10 weeks, from 9 November 2026 to 17 January 2027, in two phases. **Phase 1** contains everything mandatory: the 15 patterns, the verified architecture and the demo flow. **Phase 2** starts only after the checkpoint and uses the remaining time.

### Phase 1 – Mandatory

1. **Week 1 (9–15 Nov) – Analysis and validation.** Topic validation with the professor; final requirements; use case, component and domain diagrams; the first ADRs.
2. **Week 2 (16–22 Nov) – Skeleton.** The Spring Boot (Maven) project with the modules, `sharedkernel` with the command and event dispatcher, Docker Compose, CI in GitHub Actions, architecture tests (Spring Modulith, ArchUnit); the Identity module with Spring Security, access JWT and roles. Patterns: Observer.
3. **Week 3 (23–29 Nov) – Training and progression.** Exercises, sessions, sets, undo/redo, the maximum-weight record; the progression engine. Patterns: Builder, Command, Chain of Responsibility, Strategy.
4. **Week 4 (30 Nov–6 Dec) – Nutrition and Body Metrics.** Foods (local seed + Open Food Facts), recipes with sub-recipes, meals, water, calorie targets; body weight only. Patterns: Composite, Strategy (formulas), Adapter, Abstract Factory.
5. **Week 5 (7–13 Dec) – Coaching + first screens.** Templates, cloning and assignment, coach approval of suggestions. Patterns: Prototype, Builder (templates). Without the Media module this week is shorter: use the remaining time to build the workout logging screen, so you can start using it at the gym and collect real data.
6. **Week 6 (14–20 Dec) – Social.** Friend requests (send, accept, reject), visibility settings, challenges with all states and automatic completion via `@Scheduled`. Patterns: Proxy, State.
7. **Week 7 (21–27 Dec) – Notification and Reporting.** In-app and email notifications (Mailpit), the decorators; dashboard; weekly, monthly and per-client reports, CSV export. Patterns: Factory Method, Decorator, Facade, Template Method. (A lighter week because of the holidays.)
8. **Week 8 (28 Dec–3 Jan) – Frontend for the demo.** The mobile-first screens of the demo flow: sign in, logging with the prefilled suggestion, dashboard with the weight chart, coach approval, challenge; installable PWA (no offline mode).
9. **Week 9 (4–10 Jan) – Testing and documentation.** One test per pattern, coverage ≥ 70% on domain and application, integration tests with Testcontainers, demo data (seed), `docs/patterns.md`, the 15 pattern class diagrams.
10. **Week 10 (11–17 Jan) – Deliverables.** Final diagrams, the report (including the "Scope & Future Work" section), README, presentation, recording of the video demonstration.

### Phase 1 checkpoint

Phase 2 starts only when all of the conditions below are met:

- [ ] All 15 patterns are implemented and each has a green unit test.
- [ ] `ApplicationModules.verify()` and the ArchUnit tests pass in CI.
- [ ] The demo flow works end to end: log a workout → suggestion → coach approval → challenge with a friend.
- [ ] `docker compose up` starts everything from scratch.
- [ ] Coverage on domain and application is ≥ 70%.
### Phase 2 – Future Work (in priority order)

Work on these in the days gained against the plan, one at a time and in this order, each with its own tests. **Freeze on 10 January:** after this date nothing new is started, and whatever remains goes into section 13 as future work.

1. Refresh token (FR-01, NFR-01) – 1 day; completes security.
2. The Media module: photo upload, thumbnails, machine photos (FR-23, FR-06) – a second Adapter example (`LocalDiskAdapter`, `S3StorageAdapter`).
3. PDF export (FR-28) – a new output type for the existing reports.
4. Notification preferences per type and channel (FR-25).
5. Challenge leaderboard (FR-22) and comparison with friends (FR-21).
6. Body measurements (FR-14), coach comments (FR-18), blocking a user (FR-19).
7. Extended records: estimated 1RM and volume (FR-08).
8. Administration UI (FR-29).
9. GDPR data export and deletion (FR-30, NFR-03).
10. Offline logging in the PWA with IndexedDB and sync (NFR-06) – the most expensive, hence last; it reuses the same Command objects as a sync queue.
11. Activity diagrams (optional).
## 13. Scope & Future Work

The scope was deliberately reduced on 1 December 2026: the priority is for the 15 patterns and the architecture to be complete, tested and documented, not the number of features. Phase 2 features introduce no new patterns and do not change the architecture. The existing module boundaries and ports allow them to be added without modifying the modules already delivered, which is itself an argument for the chosen architecture.

| Deferred feature | Requirements | Why it is not in Phase 1 | Where it fits |
| --- | --- | --- | --- |
| Offline logging and sync | NFR-06 | Highest complexity (conflicts, sync); Command is already justified by undo/redo | Frontend (IndexedDB) + a queue of `LogCommand`s |
| The Media module | FR-06, FR-23 | Adapter is already demonstrated by `OpenFoodFactsAdapter` | New module, `PhotoStorage` port |
| GDPR export and deletion | FR-30, NFR-03 | Touches every schema and is not tied to any pattern | One handler per module, triggered by an event |
| Friend comparison, leaderboard | FR-21, FR-22 | Proxy and State are already demonstrated | Social module, through `PrivacyProgressProxy` |
| PDF export | FR-28 | CSV demonstrates export | Reporting, a new output implementation |
| Notification preferences | FR-25 | Factory Method and Decorator work without them | Notification, a filter before the sender |
| Measurements, comments, blocking, extended records | FR-14, FR-18, FR-19, FR-08 | Extend existing entities, with no new architectural value | The respective modules |
| Administration UI | FR-29 | The catalog is loaded through a Flyway seed | Frontend `admin` + `/admin` endpoints |
| Refresh token | FR-01 | The access JWT covers authentication in the demo | Identity |

The list is updated on 10 January: Phase 2 items finished by then move to the implemented features in the report, and the rest remain here as future work.

## 14. Deliverables and quality criteria

Each required deliverable has a defined minimum content, and the checklist at the end shows what makes the difference for a grade of 10.

| Deliverable | Minimum content |
| --- | --- |
| Source code | Spring Boot backend + React frontend, buildable and runnable with `docker compose up` |
| Repository | GitHub, small commits with clear messages (`feat(training): FR-09 progression engine`), green CI |
| README | description, stack, startup in 3 commands, demo accounts (client, coach, admin), pattern table with links to code, screenshots |
| Report | introduction, requirements (FR/NFR), architecture and its rationale, components, the 15 patterns (problem → solution → diagram → code → test), testing, scope and future work, conclusions |
| Presentation | 12–15 slides: the problem, the actors, the architecture, 4–5 patterns explained in detail, the progression engine, demo, conclusions |
| Demonstration | 5–7 minute video on phone and desktop: log a workout → suggestion → coach approval → challenge with a friend |
| Diagrams | the 24 mandatory diagrams from section 11, in PlantUML and PNG |

**Criteria for a grade of 10:**

- [ ] Each pattern solves a real domain problem and has a unit test that demonstrates it.
- [ ] The pattern table in the README links directly to the class in the code.
- [ ] Architecture tests prove the dependency rules are respected.
- [ ] At least 6 ADRs: modular monolith vs. microservices, hexagonal, PostgreSQL, custom dispatcher vs. using Spring events directly, Java/Spring vs. C#/.NET, PWA vs. native app.
- [ ] CI runs build, tests and coverage on every push.
- [ ] The demonstration uses real data from your own usage.
- [ ] The report compares at least one rejected alternative for each important decision.
- [ ] The "Scope & Future Work" section justifies each deferred feature.
 