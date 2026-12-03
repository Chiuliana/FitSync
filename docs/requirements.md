# Requirements

Functional requirements (FR) and non-functional requirements (NFR) of FitSync.
IDs are stable: they are used in tests, commit messages and the report.

This file is the requirements and traceability matrix. It must stay consistent with
`docs/specification.md` (sections 2, 3, 8 and 12), which is the source of truth for scope.

**Phase:** Phase 1 = mandatory (the 15 patterns, the verified architecture and the demo flow).
Phase 2 = Future Work, started only after the Phase 1 checkpoint (specification, section 12).
When only part of a requirement is deferred, the deferred part is listed in the Phase 2 column.

## Functional requirements

### Identity & Access
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-01 | Register and log in with JWT; refresh the session with a refresh token | All | Register, log in, access JWT | Refresh token | |
| FR-02 | Three roles (Client, Coach, Admin) with distinct permissions | All | ✓ | | |
| FR-03 | Profile: age, sex, height, activity level, goal (cut, bulk, maintain) | All | ✓ | | |

### Training
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-04 | Exercise catalogue: muscle group, equipment, type (compound or isolation), minimum weight step | All | ✓ | | |
| FR-05 | Workout session: exercises, sets, reps, weight, RPE, notes | Client | ✓ |; completing a workout: `WorkoutSession.complete` (needs a working set, empties the undo history, records the domain event `WorkoutCompleted`), `CompleteWorkoutHandler` (saves, then publishes through `DomainEventDispatcher`, Observer), `POST /workouts/{id}/complete`; the public `training.contracts` copy of the event comes when another module first needs it (Social, week 6) | Builder, Chain of Responsibility (set validation), `WorkoutSessionCompletionTest`, `CompleteWorkoutHandlerTest`, `CompleteWorkoutApiTest` (event through the real dispatcher) |
| FR-06 | Machine photos attached to an exercise or a session (machine settings, seat position) | Client | — | Whole requirement | |
| FR-07 | **Command** `LogCommand` (sealed) → `AddSetLogCommand`, `EditSetLogCommand`, `RemoveSetLogCommand` (each record keeps what it needs to reverse itself); invoker `CommandHistory` (done and undone stacks; a new change empties the undone stack); receiver `WorkoutSession` (`addSet`, `editSet`, `removeSet`, `undo`, `redo`, `canUndo`, `canRedo`) and `SessionExercise` (`insertSet`, `removeSet`, `replaceSet`). The history is saved with the session (`WorkoutSessionBuilder.history`, `LogCommandRow`, migration `training/V4`, table `log_command`), so undo works across requests. Use cases `EditSetHandler` (same validation chain as a new set, via `SetValidationContext.forEditedSet`), `RemoveSetHandler`, `UndoHandler`, `RedoHandler`; `WorkoutController` (`PUT`/`DELETE /api/v1/workouts/{id}/sets/{setId}`, `POST /workouts/{id}/undo`, `/redo`; `canUndo`/`canRedo` in `WorkoutView`; nothing to undo or redo → 409) | `CommandHistoryTest` (Command), `WorkoutSessionUndoRedoTest`, `SetValidationContextTest`, `UndoRedoHandlersTest`, `JpaWorkoutSessionRepositoryTest.theUndoRedoHistoryIsSavedAndLoadedWithTheSession`, `UndoRedoApiTest` |
| FR-08 | Per-exercise history and automatic personal record detection | Client | History, max-weight record | Estimated 1RM and volume records | Observer |
| FR-09 | Progression suggestion: after each session, propose weight and reps for the next workout | Client | ✓ | | Strategy, Chain of Responsibility, Observer, Abstract Factory |

### Nutrition
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-10 | Log meals from the food database (local + external API) or manual entry | Client | ✓ | | Adapter |
| FR-11 | Recipes made of foods and sub-recipes, with automatically calculated macros | Client | ✓ | | Composite |
| FR-12 | Calorie and macro target calculated from the chosen formula and goal | Client | ✓ | | Strategy, Abstract Factory |
| FR-13 | Water logging with a daily target | Client | ✓ | | |

### Body Metrics
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-14 | Log body weight and measurements (waist, arm, chest, etc.) | Client | Body weight | Measurements | |
| FR-15 | Progress charts and 7-day moving average of body weight | Client | ✓ | | |

### Coaching
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-16 | Coach creates plan templates (weeks → days → exercises → target sets) | Coach | ✓ | | Builder |
| FR-17 | Assign a cloned and personalised copy of a plan to each client | Coach | ✓ | | Prototype |
| FR-18 | Coach views client progress, comments on sessions and approves, edits or blocks progression suggestions | Coach | Progress view; approve, edit, block | Session comments | |

### Social
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-19 | Friend requests (send, accept, reject, block) | Client | Send, accept, reject | Block | |
| FR-20 | Separate visibility per data type (weight, photos, workouts, nutrition): Private, Coach, Friends, Public | Client | ✓ | | Proxy |
| FR-21 | Compare with friends on permitted metrics (weekly volume, records, consistency) | Client | — | Whole requirement | Proxy (reused) |
| FR-22 | Challenges (e.g. "12 workouts in 30 days") with invitations, leaderboard and automatic closing | Client | Invitations, all states, automatic closing | Leaderboard | State |

### Media
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-23 | Photo upload (resizing, thumbnails), local or cloud storage | Client | — | Whole requirement | Adapter (second example) |

### Notification
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-24 | In-app and email notifications: new plan, personal record, progression suggestion, challenge invitation, challenge finished | All | ✓ | | Factory Method, Decorator, Observer |
| FR-25 | Notification preferences per type and channel | All | — | Whole requirement | |

### Reporting
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-26 | Daily dashboard (calories, water, workout, weight) on a single screen | Client | ✓ | | Facade |
| FR-27 | Weekly and monthly report for the client; per-client report for the coach | Client, Coach | ✓ | | Template Method |
| FR-28 | CSV and PDF export | Client, Coach | CSV | PDF | |

### Administration
| ID | Requirement | Actor | Phase 1 | Phase 2 part | Patterns |
|---|---|---|---|---|---|
| FR-29 | Manage users and roles; manage the exercise and food catalogues | Admin | Admin role in security; catalogue from Flyway seed | Administration UI | |
| FR-30 | Export and delete personal data on request (GDPR) | All | — | Whole requirement | |

## Non-functional requirements

| ID | Category | Requirement | Phase 2 part | Verification |
|---|---|---|---|---|
| NFR-01 | Security | Passwords hashed with BCrypt; JWT expires after 15 min, plus refresh token; HTTPS | Refresh token | Integration test on protected endpoints |
| NFR-02 | Security | Resource-level authorisation: nobody sees another user's data without permission | | Tests on the privacy proxy |
| NFR-03 | Privacy | GDPR compliance: data export and deletion | Whole requirement | Dedicated endpoint + test |
| NFR-04 | Performance | Logging a set < 300 ms; dashboard < 500 ms | | Measurements in logs |
| NFR-05 | Usability | Mobile-first; logging a set takes at most 3 taps | | Demo on a phone |
| NFR-06 | Availability | Offline logging in the PWA, sync on reconnect | Whole requirement | Demo in airplane mode |
| NFR-07 | Maintainability | Decoupled modules; domain has no Spring or JPA dependencies | | Spring Modulith `verify()` + ArchUnit in CI |
| NFR-08 | Testability | ≥ 70% coverage on the domain and application layers | | JaCoCo report in CI |
| NFR-09 | Portability | Full startup with `docker compose up` | | README |
| NFR-10 | Observability | Structured JSON logs (SLF4J + Logback), health checks | | `/actuator/health` endpoint |
| NFR-11 | Documentation | API documented automatically (springdoc-openapi) | | Swagger UI page |
## Traceability
Filled in during implementation: each requirement links to its main classes and the tests that prove it.

| ID | Main classes | Tests |
|---|---|---|
| FR-01 | `identity.domain.User`, `Email`, `Password`; `RegisterUserHandler`, `LogInHandler`; `JpaUserRepository`, `JwtAccessTokenIssuer`; `AuthController` (`POST /api/v1/auth/register`, `/login`). Refresh token: Phase 2 | `UserTest`, `EmailTest`, `PasswordTest`, `RegisterUserHandlerTest`, `LogInHandlerTest`, `JpaUserRepositoryTest`, `AuthApiTest` |
| FR-02 | `identity.domain.Role` (only CLIENT and COACH self-register), `roles` claim in the JWT → `ROLE_*` authorities (`SecurityConfiguration`, `@EnableMethodSecurity`); per-endpoint roles with `@PreAuthorize`, e.g. `WorkoutController` for clients only | `UserTest`, `AuthApiTest.nobodyCanRegisterAsAdministrator`, `JwtAccessTokenIssuerTest.theRolesClaimBecomesSpringAuthorities`, `WorkoutApiTest.onlyClientsLogWorkouts` |
| FR-03 | `identity.domain.Profile`, `BirthDate` (the age is calculated, not stored), `Height`, `Sex`, `ActivityLevel`, `Goal`; `UpdateProfileHandler`, `GetProfileHandler`; `JpaProfileRepository` (migration `identity/V2`); `ProfileController` (`GET`/`PUT /api/v1/me/profile`, user taken from the token's `sub`, a first step towards NFR-02) | `BirthDateTest`, `HeightTest`, `ProfileChoicesTest`, `ProfileHandlersTest`, `JpaProfileRepositoryTest`, `ProfileApiTest.eachUserSeesOnlyTheirOwnProfile` |
| FR-04 | `training.domain.Exercise`, `MuscleGroup`, `Equipment`, `ExerciseType`, `Weight` (exact `BigDecimal` kg); `ListExercisesHandler`; `JpaExerciseRepository`; migrations `training/V1` (table) and `training/V2` (seed of 24 exercises, FR-29 Phase 1); `ExerciseController` (`GET /api/v1/exercises?muscleGroup=`) | `WeightTest`, `ExerciseTest`, `ListExercisesHandlerTest`, `JpaExerciseRepositoryTest`, `ExerciseApiTest` |
| FR-05 | `training.domain.WorkoutSession` (aggregate root), `SessionExercise`, `SetEntry`, `Reps`, `Rpe`, `ClientId`; **Builder** `WorkoutSessionBuilder` (also used by `WorkoutSessionMapper` to load a session); **Chain of Responsibility** `SetValidationHandler` → `WeightRequiredRule`, `WeightStepRule`, `WarmupLighterRule`, ordered by `SetValidationChain`; `StartWorkoutHandler`, `AddExerciseHandler`, `AddSetHandler`, `GetWorkoutHandler`; `JpaWorkoutSessionRepository` (`SELECT ... FOR UPDATE` while changing; migration `training/V3`); `WorkoutController` (`POST /api/v1/workouts`, `GET /workouts/{id}`, `POST /workouts/{id}/exercises`, `POST /workouts/{id}/sets`; clients only, own workouts only) | `RepsAndRpeTest`, `SetEntryTest`, `WorkoutSessionTest`, `WorkoutSessionBuilderTest` (Builder), `SetValidationRulesTest`, `SetValidationChainTest` (Chain of Responsibility), `WorkoutHandlersTest`, `JpaWorkoutSessionRepositoryTest`, `WorkoutApiTest` |
| FR-07 | **Command** `LogCommand` (sealed) → `AddSetLogCommand`, `EditSetLogCommand`, `RemoveSetLogCommand` (each record keeps what it needs to reverse itself); invoker `CommandHistory` (done and undone stacks; a new change empties the undone stack); receiver `WorkoutSession` (`addSet`, `editSet`, `removeSet`, `undo`, `redo`, `canUndo`, `canRedo`) and `SessionExercise` (`insertSet`, `removeSet`, `replaceSet`). Step 5: domain only; saving the history and the API (`POST /workouts/{id}/undo`, `/redo`, edit and remove set) come in step 6 | `CommandHistoryTest` (Command), `WorkoutSessionUndoRedoTest` |
| FR-08 | History: `ExerciseHistory`, `ExercisePerformance` (completed workouts only, newest first; also read by FR-09), `WorkoutSessionRepository.findCompletedWithExercise`, `GetExerciseHistoryHandler` (last 20 workouts), `ExerciseController` (`GET /api/v1/exercises/{id}/history`, clients only, own history only). Records: `PersonalRecord` (aggregate, id `PersonalRecordId` = client + exercise + `RecordKind.MAX_WEIGHT`; the first result is set quietly, only a strictly heavier working set beats it), `PersonalRecordAchieved` (domain event), **Observer** `PersonalRecordDetector` (a `DomainEventHandler<WorkoutCompleted>`, runs in the completion's transaction), `JpaPersonalRecordRepository` (migration `training/V5`). Estimated 1RM and volume records: Phase 2 | `PersonalRecordTest`, `ExerciseHistoryTest`, `PersonalRecordDetectorTest` (Observer), `GetExerciseHistoryHandlerTest`, `JpaPersonalRecordRepositoryTest`, `JpaWorkoutSessionRepositoryTest.findsTheClientsCompletedWorkoutsWithAnExerciseNewestFirst`, `ExerciseHistoryApiTest` (observer wired end to end) |
| FR-09 | Engine (domain, plain Java): `ProgressionEngine` → **Chain of Responsibility** `ProgressionRule` → `DeloadRule`, `TooHardRule`, `IncreaseRule`, `HoldRule`, ordered by `ProgressionChain` (specification, section 7); **Strategy** `ProgressionStrategy` → `LinearProgression` (+2.5 kg upper / +5 kg legs, rounded up to the exercise's step), `DoubleProgression` (8–12 reps, then + one step), `RpeBasedProgression` (≈4% per RPE point below 8, at least one step); `NextTarget` (weight, reps, `ProgressionReason`), `RepRange`, `ProgressionContext`; history analysis in `ExerciseHistory.stalledSessions` and `ExercisePerformance` (top sets, RPE); `Weight.timesInSteps`. Suggestions: `ProgressionSuggestion` (aggregate; `SuggestionStatus` PROPOSED → SUPERSEDED when a newer workout replaces it; coach statuses in week 5, FR-18), `ProgressionSuggested` (domain event), **Observer** `ProgressionSuggestionHandler` (a `DomainEventHandler<WorkoutCompleted>`, reads the last 8 completed workouts per exercise, runs in the completion's transaction), **Abstract Factory** (Training's half, week 4): `GoalProfileFactory` ← `CutProfileFactory` (compound RPE-based, isolation double), `BulkProfileFactory` (compound linear, isolation double: the table of section 7), `MaintainProfileFactory` (double for both; also clients without a goal); `Goal` (Training's own, each knows its factory); port `ClientGoals` ← `ProfileClientGoals` (reads `identity.contracts.Profiles`); the handler takes one factory per workout, `JpaProgressionSuggestionRepository` (migration `training/V6`, at most one PROPOSED per client and exercise), `GetSuggestionHandler`, `ExerciseController` (`GET /api/v1/exercises/{id}/suggestion`, clients only, own suggestions only) | `ProgressionStrategiesTest` (Strategy), `ProgressionRulesTest`, `ProgressionChainTest` (Chain of Responsibility), `ProgressionEngineTest`, `WeightTest.multipliesAndRoundsToAWholeNumberOfSteps`, `ProgressionSuggestionTest`, `ProgressionSuggestionHandlerTest` (Observer; the goal changes the strategy), `GoalProfileFactoryTest` (Abstract Factory, Training), `ProfileClientGoalsTest`, `ProfilesAdapterTest`, `GetSuggestionHandlerTest`, `JpaProgressionSuggestionRepositoryTest`, `SuggestionApiTest` (observer wired end to end; the goal from the profile chooses the strategy) |
| FR-10 | Food catalogue: `nutrition.domain.Food` (aggregate, values per 100 g, optional external id), `Macros` (exact `BigDecimal`, at most 100 g of macros and 900 kcal per 100 g), `FoodSearch` (2–100 characters), `FoodRepository`; `SearchFoodsHandler` (at most 20 results); `JpaFoodRepository` (case-insensitive "contains", names starting with the text first, LIKE wildcards escaped; migrations `nutrition/V1`, `V2` = 52 seeded foods); `FoodController` (`GET /api/v1/foods?query=`, every logged-in user). External foods (**Adapter**): `FoodCatalog` (port) ← `OpenFoodFactsAdapter` (search service `search.openfoodfacts.org`; translates `hits`/`nutriments`, kJ → kcal, skips products with missing or impossible values, any failure → empty list), asked only when fewer than 5 local results (the API allows about 10 searches a minute); external results saved locally once per `externalId` and reused; `OpenFoodFactsProperties` (`fitsync.nutrition.open-food-facts.*`, generic User-Agent, 2 s / 3 s timeouts, off in tests). Meal logging: `MealEntry` (a food or one of the client's recipes with grams, both through the Composite's `FoodPortion` / `RecipePortion`, or a manual entry with the macros typed in; the macros are kept as they were when logged, so history never changes), `MealType`, `LogDate` (the client's local day, up to one day ahead of the server's UTC date); `LogMealHandler`, `GetNutritionDayHandler`; `nutrition/V4` (`meal_entry` with a CHECK that the source matches its references); `POST /api/v1/meals`, `GET /api/v1/nutrition/days/{date}` (totals, per meal type, entries, water) | `FoodTest`, `SearchFoodsHandlerTest`, `JpaFoodRepositoryTest`, `FoodApiTest`, `OpenFoodFactsAdapterTest` (Adapter, fake HTTP server), `ExternalFoodSearchApiTest`, `MealAndWaterEntryTest`, `NutritionLogHandlersTest`, `JpaMealAndWaterRepositoryTest`, `NutritionLogApiTest` |
| FR-11 | **Composite** (domain, plain Java): `NutritionItem` (Component: `macros()`, `weight()`) ← `FoodPortion` (Leaf: a food's values per 100 g scaled to the amount), `Recipe` (Composite and aggregate: sum of its parts at any depth; refuses a part that would make it contain itself, directly or through a sub-recipe; at most 50 parts; `per100g()` for meals), `RecipePortion` (an amount of a sub-recipe, scaled by its share of the recipe's weight); `Grams` (exact, 0 < g ≤ 10 000), `Macros.plus` / `times` (rounded half up to 0.01 per portion). Use cases: `CreateRecipeHandler` (command; each ingredient a food or one of the client's own recipes, first problem returned, nothing saved), `GetRecipeHandler` (another client's recipe is "not found", NFR-02). Persistence: `nutrition/V3` (`recipe`, `recipe_item` with a CHECK for exactly one of food / sub-recipe, foreign keys, no stored totals), `JpaRecipeRepository` rebuilds the tree (shared sub-recipes loaded once, a looping row gives a clear error). API: `POST /api/v1/recipes`, `GET /api/v1/recipes`, `GET /api/v1/recipes/{id}` (clients only) | `RecipeTest` (Composite: a real breakfast checked by hand, sub-recipes, three levels, foods and recipes in one list, direct and indirect cycles), `GramsAndMacrosTest`, `RecipeHandlersTest`, `JpaRecipeRepositoryTest`, `RecipeApiTest` |
| FR-12 | **Strategy** (domain, plain Java): `BmrFormula` (Strategy) ← `MifflinStJeor` (default), `HarrisBenedict` (Roza–Shizgal revision), `KatchMcArdle` (lean body mass; refuses without a body-fat measurement); `EnergyExpenditure` (Context: BMR × `ActivityLevel` multiplier 1.2–1.9 = TDEE, rounded half up only at the end); `BmrFormulaType` (stored name, each knows its strategy, no `switch`); `BodyStats` (Nutrition's own `Sex`, `ActivityLevel`; profile and weigh-in ranges). **Abstract Factory** (Nutrition's half): `GoalProfileFactory` ← `CutProfileFactory` (−20 %, never below the BMR; protein 2.2 g/kg, fat 25 %), `BulkProfileFactory` (+10 %; 1.8 g/kg, 25 %), `MaintainProfileFactory` (±0; 1.8 g/kg, 30 %); products `CalorieAdjustment`, `MacroSplit` (carbs fill the rest, never negative); `Goal` (Nutrition's own); `NutritionTarget.calculate` (the client: formula × goal family → kcal, protein, carbs, fat). The two halves share the goal from `identity.contracts.Profiles` (`ClientProfile`, JDK types, `ProfilesAdapter`). Target: `DailyTarget` (aggregate, one per client; kcal, macros, water, with the formula, body fat, goal, weight, BMR and TDEE it came from), `SetDailyTargetHandler` (profile and weight through Nutrition's ports `ClientProfiles` ← `IdentityClientProfiles` over `identity.contracts.Profiles`, `ClientWeights` ← `MetricsClientWeights` over `metrics.contracts.BodyWeights`, 7-day average; formula → Strategy, goal → Abstract Factory), `GetDailyTargetHandler`; body fat optional in the request, required by Katch-McArdle (decision: option A); `nutrition/V5` (`daily_target`, CHECK: Katch needs body fat); `PUT` / `GET /api/v1/nutrition/target` (409 when the profile or the weight is missing); the day summary shows the target and what is left | `BmrFormulaTest` (Strategy: every formula checked by hand for two people, one context loop over all three, a new formula plugged in without changes), `GoalProfileFactoryTest` (Abstract Factory, Nutrition: three goals checked by hand, the deficit floor at the BMR, formula × goal), `DailyTargetTest`, `SetDailyTargetHandlerTest`, `ContractAdaptersTest`, `JpaDailyTargetRepositoryTest`, `DailyTargetApiTest` (three modules end to end) |
| FR-13 | Water logging: `WaterEntry` (1 to 3000 ml per drink, on the client's `LogDate`), `LogWaterHandler`; `nutrition/V4` (`water_entry`); `POST /api/v1/water`; the day's total in `GET /api/v1/nutrition/days/{date}`. Daily water target: `WaterTarget` (35 ml/kg, nearest 100 ml, 1.5–4 L) in the `DailyTarget`; the day shows the water left | `MealAndWaterEntryTest`, `NutritionLogHandlersTest`, `JpaMealAndWaterRepositoryTest`, `NutritionLogApiTest`, `DailyTargetTest`, `DailyTargetApiTest` |
| FR-14 | Body Metrics module (`metrics`): `BodyWeight` (aggregate; one weigh-in per client and day, weighing again corrects it; records `BodyWeightLogged`, handed to the event dispatcher), `Kilograms` (20–400 kg, 0.01 kg), `WeighInDate` (the client's local day); `LogBodyWeightHandler`; `metrics/V1` (`body_weight`, unique per client and day); `POST /api/v1/body-weight`. Public contract `metrics.contracts.BodyWeights` (`latest` → `LatestBodyWeight`, JDK types only) implemented by `BodyWeightsAdapter`, for the calorie target (FR-12). Measurements: Phase 2 | `BodyWeightTest`, `MovingAverageTest`, `BodyWeightHandlersTest`, `BodyWeightPersistenceTest`, `BodyWeightApiTest` |
| FR-15 | `MovingAverage` (domain, plain Java: mean of the weigh-ins of the day and the six before; missing days skipped, not zero; none in the window → no value), `GetBodyWeightHistoryHandler` (one point per day; reads six days before `from` so every point has a full window; default last 30 days, at most 366); `GET /api/v1/body-weight?from=&to=` | `BodyWeightTest`, `MovingAverageTest`, `BodyWeightHandlersTest`, `BodyWeightPersistenceTest`, `BodyWeightApiTest` |
| NFR-01 | `BCryptPasswordHasher`; `JwtAccessTokenIssuer` + `JwtProperties` (HS256, 15 min); `SecurityConfiguration` (stateless, every endpoint except register, login and health needs a token). HTTPS: at deployment. Refresh token: Phase 2 | `BCryptPasswordHasherTest`, `JwtAccessTokenIssuerTest`, `AuthApiTest` (protected endpoints) |
| NFR-02 | So far, own data only: the user id always comes from the token's subject, never from the request (`ProfileController`, `WorkoutController`, `ExerciseController`); `OwnedWorkouts` answers "not found" for another client's workout (not 403, so a stranger cannot even learn that the id exists); repository queries filter by `ClientId` (history, records, suggestions); per-role access with `@PreAuthorize` (FR-02). Sharing with permission (coach, friends, public) through the **Proxy** `PrivacyProgressProxy`: week 6 (FR-20) | `ProfileApiTest.eachUserSeesOnlyTheirOwnProfile`, `WorkoutApiTest.anotherClientsWorkoutIsNotFound`, `UndoRedoApiTest.anotherClientCannotUndoOrChangeTheWorkout`, `CompleteWorkoutApiTest.anotherClientCannotCompleteTheWorkout`, `ExerciseHistoryApiTest.eachClientSeesOnlyTheirOwnHistory`, `SuggestionApiTest.eachClientSeesOnlyTheirOwnSuggestion`, `WorkoutHandlersTest.anotherClientsWorkoutIsNotFoundForReadingOrChanging`, `UndoRedoHandlersTest.anotherClientCannotChangeOrUndoTheWorkout`, `CompleteWorkoutHandlerTest.anotherClientCannotCompleteTheWorkout`, `JpaPersonalRecordRepositoryTest.listsOnlyTheClientsOwnRecords`, `JpaProgressionSuggestionRepositoryTest.eachClientHasTheirOwnSuggestions` |
| NFR-07 | `FitSyncApplication` (`@Modulithic`), `package-info.java` per module (`@ApplicationModule`) and per `contracts` package (`@NamedInterface`) | `architecture/ModularityTests`, `architecture/LayerRulesTests` |
| NFR-08 | JaCoCo in `backend/pom.xml` (minimum 70% line coverage on domain, application and `sharedkernel`), `.github/workflows/ci.yml` | `./mvnw verify` locally and on every push (CI) |
| NFR-09 | `docker-compose.yml` (postgres, mailpit, backend), `backend/Dockerfile`, `.env.example` | Manual: `docker compose up --build`, then `/actuator/health` returns UP |
| NFR-10 | `application.yml` (Actuator health and probes; ECS JSON logs in the `docker` profile) | `HealthEndpointTest` |
| NFR-11 | springdoc-openapi (`backend/pom.xml`), `identity.infrastructure.OpenApiConfiguration` (title, JWT bearer scheme for Swagger UI's "Authorize"), `/v3/api-docs` and `/swagger-ui.html` open without a token in `SecurityConfiguration` (the documentation lists endpoints, never data) | `ApiDocumentationTest`; manual: open `http://localhost:8080/swagger-ui.html` |
