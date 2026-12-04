# Phase 1 checkpoint

The conditions of the specification (section 12, "Phase 1 checkpoint") and the evidence for each, checked on
4 December 2026 (week 9) on branch `feat/demo-seed`. Phase 2 starts only when all of them hold.

| # | Condition | Evidence | Result |
|---|---|---|---|
| 1 | All 15 patterns are implemented and each has a green unit test | One test class per pattern, listed below and in [`patterns.md`](patterns.md); all green in `./mvnw verify` | ✅ |
| 2 | `ApplicationModules.verify()` and the ArchUnit tests pass in CI | `architecture/ModularityTests` (3 tests) and `architecture/LayerRulesTests` (4 rules), part of every CI run | ✅ |
| 3 | The demo flow works end to end: log a workout → suggestion → coach approval → challenge with a friend | On a fresh `docker compose up` with the demo data, through the web container (nginx): Ana completed a bench press workout, the engine put a new suggestion in Maria's queue, Maria approved it, Ana's next suggestion showed it as approved, and Ana's active challenge went from 4 to 5 workouts. The same flow is covered by `ChallengeFlowApiTest`, `SuggestionReviewApiTest` and the web tests | ✅ |
| 4 | `docker compose up` starts everything from scratch | A new Compose project with an empty volume: postgres, mailpit, backend and web start; `/actuator/health` is UP; the demo data loads once (`DemoDataSeederTest`) | ✅ |
| 5 | Coverage on domain and application is ≥ 70% | JaCoCo (`./mvnw verify`): domain 98.4%, application 99.6%, shared kernel 100% of lines; the build fails below 70% | ✅ |

Whole build: 808 backend tests and 99 web tests, 0 failures.

## One test per pattern

| # | Pattern | Test | Tests |
|---|---|---|---|
| 1 | Builder | `WorkoutSessionBuilderTest` | 7 |
| 2 | Prototype | `PlanTemplatePrototypeTest` | 4 |
| 3 | Factory Method | `NotificationSenderCreatorTest` | 3 |
| 4 | Abstract Factory | `ProfileClientGoalsTest` | 2 |
| 5 | Composite | `RecipeTest` | 12 |
| 6 | Proxy (protection) | `PrivacyProgressProxyTest` | 9 |
| 7 | Adapter | `OpenFoodFactsAdapterTest` | 9 |
| 8 | Facade | `DashboardFacadeTest` | 2 |
| 9 | Decorator | `SenderDecoratorsTest` | 5 |
| 10 | Strategy | `ProgressionStrategiesTest` | 9 |
| 11 | Observer | `DomainEventRouterTest` | 4 |
| 12 | State | `ChallengeStateTest` | 11 |
| 13 | Command | `CommandHistoryTest` | 6 |
| 14 | Chain of Responsibility | `SetValidationRulesTest` | 8 |
| 15 | Template Method | `ReportGeneratorTest` | 4 |

## Decisions recorded at the checkpoint
- The web app also shows the friend comparison (FR-21) and the challenge leaderboard (FR-22), which the requirements
  list as Phase 2. They were built in week 8 from the design, on Phase 1 endpoints only, and are kept.
- Before the deliverables, every backend feature gets its web screen. The Media module (FR-23, FR-06) and PDF export
  (FR-28) stay future work: where the design shows a photo the app shows a default illustration, and PDF appears as
  a placeholder next to CSV.
