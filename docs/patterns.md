# Design pattern catalogue

The 15 GoF patterns implemented in FitSync (Singleton excluded), as listed in the specification, section 8.
Each entry follows the same structure: **problem → why this pattern (and the rejected alternative) → class diagram → code → test**.

| # | Pattern | Module | Status |
|---|---|---|---|
| 1 | [Builder](#1-builder) | Training, Coaching | **Implemented** |
| 2 | [Prototype](#2-prototype) | Coaching | **Implemented** |
| 3 | [Factory Method](#3-factory-method) | Notification | **Implemented** |
| 4 | [Abstract Factory](#4-abstract-factory) | Nutrition + Training | **Implemented** |
| 5 | [Composite](#5-composite) | Nutrition | **Implemented** |
| 6 | [Proxy (protection)](#6-proxy-protection) | Social | **Implemented** |
| 7 | [Adapter](#7-adapter) | Nutrition | **Implemented** |
| 8 | [Facade](#8-facade) | Reporting | **Implemented** |
| 9 | [Decorator](#9-decorator) | Notification | **Implemented** |
| 10 | [Strategy](#10-strategy) | Nutrition, Training | **Implemented** |
| 11 | [Observer](#11-observer) | sharedkernel | **Implemented** |
| 12 | [State](#12-state) | Social | **Implemented** |
| 13 | [Command](#13-command) | Training | **Implemented** |
| 14 | [Chain of Responsibility](#14-chain-of-responsibility) | Training | **Implemented** |
| 15 | [Template Method](#15-template-method) | Reporting | **Implemented** |

---

## 1. Builder

**Category:** creational · **Modules:** `training.domain` (workouts), `coaching.domain` (plan templates) ·
**Requirements:** FR-05 (workout logging), FR-07, FR-08, FR-16 (plan templates)

### Problem
A `WorkoutSession` has two required values (the client, the start time) and many optional ones: its own id, notes,
a completion time, any number of exercises, each with any number of sets, and the undo/redo history. It is created in
three very different places: a new workout (only the required values), the database mapper (everything, with the
stored ids), and the tests (hand-built sessions with sets). A constructor with eight parameters, most of them `null`,
is unreadable and easy to call in the wrong order; setters would let a half-built, invalid session exist.

### Why Builder
`WorkoutSession.builder(client, startedAt)` returns a `WorkoutSessionBuilder`. Each call adds one part and returns
the builder, so a session reads like the workout itself:

```java
WorkoutSession.builder(ana, monday)
        .exercise(squat).warmupSet(Reps.of(10), Weight.of("60"))
                        .workingSet(Reps.of(5), Weight.of("100"), Rpe.of("8"))
        .exercise(bench).workingSet(Reps.of(8), Weight.of("70"), Rpe.of("8"))
        .build();
```

The session's rules are checked while it is built (a set needs an exercise before it, `completedAt` is not before
`startedAt`), and only `build()` hands out the aggregate, which has no setters. A builder is used
once: a second `build()` is refused.

**Rejected alternatives:**
- *Telescoping constructors / one big constructor:* every caller passes `null` for what it does not have, and two
  `Instant` parameters next to each other are easily swapped.
- *Setters on the aggregate:* the session could be seen half-built, and its rules ("a completed session cannot
  change") could be bypassed.
- *Lombok `@Builder`:* generates a builder of fields, not of a workout: it cannot express "this set belongs to the
  last exercise", and puts a library into the domain.

### Second use: plan templates (Coaching, FR-16)
A coach's plan template is a deeper tree: **weeks → days → exercises**, each exercise with a prescription (sets and a
rep range). It is built from a coach's request over HTTP, from the database, and in tests, and it has limits at every
level (1–12 weeks, 1–7 days a week, 1–15 exercises a day, names of the right length). `PlanTemplateBuilder` follows
the same idea, with two differences that fit this product:

```java
PlanTemplate.builder(maria, "Beginner full body", now)
        .week()
            .day("Full body A").exercise(squat, Prescription.of(3, 5))
                               .exercise(bench, Prescription.of(3, 8, 12))
            .day("Full body B").exercise(deadlift, Prescription.of(1, 5))
        .week()
            .day("Full body A").exercise(squat, Prescription.of(4, 5))
        .build();                                   // Result<PlanTemplate>
```

- **`build()` returns a `Result`, not an exception**, because the input comes from a coach typing a plan: an empty
  week or a 16th exercise is a mistake to report (400 with a stable code), not a bug. Building the parts in the wrong
  order (a day before any week) *is* a programming bug, so that throws.
- The checks run **from the top down**, so the coach is told about the first problem in the order they read the plan.

### Participants

| GoF role | FitSync class |
|---|---|
| Builder / ConcreteBuilder | `WorkoutSessionBuilder`; `PlanTemplateBuilder` (one concrete builder each, so no separate interface) |
| Product | `WorkoutSession` (with its `SessionExercise`s and `SetEntry`s); `PlanTemplate` (with its `PlanWeek`s, `PlanDay`s and `PlanExercise`s) |
| Director | `WorkoutSessionMapper.toDomain` (rebuilds a saved session), the tests and `TrainingFakes`; `CreatePlanTemplateHandler` (from a coach's request) and `JpaPlanTemplateRepository` (rebuilds a saved template, with its ids) |

### Class diagram
Source: [`diagrams/pattern-builder.puml`](diagrams/pattern-builder.puml) · PNG: `diagrams/png/pattern-builder.png`

### Code
- [`WorkoutSessionBuilder`](../backend/src/main/java/com/fitsync/training/domain/WorkoutSessionBuilder.java)
- [`WorkoutSession.builder`](../backend/src/main/java/com/fitsync/training/domain/WorkoutSession.java)
- [`WorkoutSessionMapper`](../backend/src/main/java/com/fitsync/training/infrastructure/WorkoutSessionMapper.java)
- [`PlanTemplateBuilder`](../backend/src/main/java/com/fitsync/coaching/domain/PlanTemplateBuilder.java),
  [`PlanTemplate.builder`](../backend/src/main/java/com/fitsync/coaching/domain/PlanTemplate.java),
  [`CreatePlanTemplateHandler`](../backend/src/main/java/com/fitsync/coaching/application/CreatePlanTemplateHandler.java),
  [`JpaPlanTemplateRepository`](../backend/src/main/java/com/fitsync/coaching/infrastructure/JpaPlanTemplateRepository.java)

### Tests
- [`WorkoutSessionBuilderTest`](../backend/src/test/java/com/fitsync/training/domain/WorkoutSessionBuilderTest.java):
  required and optional parts, sets under the right exercise, invalid combinations refused at `build()`, a builder
  used only once.
- [`JpaWorkoutSessionRepositoryTest`](../backend/src/test/java/com/fitsync/training/infrastructure/JpaWorkoutSessionRepositoryTest.java):
  the mapper, as a director, rebuilds a saved session identical to the original.
- [`PlanTemplateBuilderTest`](../backend/src/test/java/com/fitsync/coaching/domain/PlanTemplateBuilderTest.java):
  a template of several weeks and days reads like the plan, a loaded template keeps every id, the limits of every
  level are checked and reported with a stable code, parts in the wrong order are a programming error, a builder
  builds only once.
- [`JpaPlanTemplateRepositoryTest`](../backend/src/test/java/com/fitsync/coaching/infrastructure/JpaPlanTemplateRepositoryTest.java),
  [`PlanTemplateApiTest`](../backend/src/test/java/com/fitsync/coaching/web/PlanTemplateApiTest.java): a template
  created over HTTP is saved and rebuilt, through the builder, as the same tree.

---

## 2. Prototype

**Category:** creational · **Module:** `coaching.domain` · **Requirements:** FR-17 (assign a personalised copy of a
plan to each client)

### Problem
A coach writes one plan template ("Beginner full body") and gives it to many clients. Each client then needs small
changes: Ana does 4 × 3 squats instead of 3 × 5, Dan keeps the template's numbers. The template must stay as the
coach wrote it, and changing Ana's plan must never change Dan's. A template is a tree of parts that can change
(weeks → days → exercises), so handing every client a reference to the same tree, or a shallow copy that still shares
the weeks and days, means one client's change shows up in everybody's plan.

### Why Prototype
The template knows how to copy itself: `PlanTemplate.deepCopy()` (from `Prototype<T>`) returns a new, independent
plan. **Each level copies itself and its children** with new ids: `PlanWeek.copy()` → `PlanDay.copy()` →
`PlanExercise.copy()`. Only values that can never change are shared (names, exercise ids, `Prescription`s, which are
value objects). The copy remembers where it came from (`copiedFrom`, the specification's `TemplateCopyId`), so the
coach's template list leaves copies out.

The copy is then personalised on its own: the coach names an exercise by its id **in the template** (the ids they
see), `positionOf` finds its place (week, day, position), and `copy.prescribe(position, newPrescription)` changes the
same place in the copy. `AssignPlanHandler` copies, personalises, and creates a `PlanAssignment` (which records
`PlanAssigned`) in one transaction.

**Rejected alternatives:**
- *Rebuilding the plan field by field in the use case:* the code that copies would have to know every level of the
  tree and change with it; the tree is the only one that knows its parts.
- *A shallow copy (or `clone()`):* the copy's weeks and days would be the template's; personalising one client's plan
  would change the template and every other client's plan. `Cloneable` is also fragile in Java (no constructor runs,
  final fields cannot be given new ids).
- *Giving clients a reference to the template and storing their changes as a separate "diff":* every read would have
  to merge the template with the diff, and a later edit of the template would silently change plans already given.

### Participants

| GoF role | FitSync class |
|---|---|
| Prototype | `Prototype<T>` (`deepCopy()`) |
| ConcretePrototype | `PlanTemplate` (aggregate root), which copies `PlanWeek`, `PlanDay` and `PlanExercise` |
| Client | `AssignPlanHandler` (copies, personalises with `prescribe`, assigns) |

### Class diagram
Source: [`diagrams/pattern-prototype.puml`](diagrams/pattern-prototype.puml) · PNG: `diagrams/png/pattern-prototype.png`

### Code
- [`Prototype`](../backend/src/main/java/com/fitsync/coaching/domain/Prototype.java),
  [`PlanTemplate`](../backend/src/main/java/com/fitsync/coaching/domain/PlanTemplate.java) (`deepCopy`, `positionOf`,
  `prescribe`), [`PlanWeek`](../backend/src/main/java/com/fitsync/coaching/domain/PlanWeek.java),
  [`PlanDay`](../backend/src/main/java/com/fitsync/coaching/domain/PlanDay.java),
  [`PlanExercise`](../backend/src/main/java/com/fitsync/coaching/domain/PlanExercise.java)
- [`AssignPlanHandler`](../backend/src/main/java/com/fitsync/coaching/application/AssignPlanHandler.java),
  [`PlanAssignment`](../backend/src/main/java/com/fitsync/coaching/domain/PlanAssignment.java)

### Tests
- [`PlanTemplatePrototypeTest`](../backend/src/test/java/com/fitsync/coaching/domain/PlanTemplatePrototypeTest.java):
  the copy is the same plan with **no id in common**; **personalising one copy changes neither the template nor
  another copy**; an exercise is found by its place; a place outside the plan is refused.
- [`PlanAssignmentHandlersTest`](../backend/src/test/java/com/fitsync/coaching/application/PlanAssignmentHandlersTest.java):
  the client gets a personalised copy and the template stays as it was; a copy cannot be assigned as a template.
- [`JpaPlanAssignmentRepositoryTest`](../backend/src/test/java/com/fitsync/coaching/infrastructure/JpaPlanAssignmentRepositoryTest.java),
  [`PlanAssignmentApiTest`](../backend/src/test/java/com/fitsync/coaching/web/PlanAssignmentApiTest.java): over HTTP,
  two clients get their own copies, one personalised, and the template and the coach's template list do not change.

---

## 3. Factory Method

**Category:** creational · **Module:** `notification` · **Requirements:** FR-24 (in-app and email notifications)

### Problem
Five events from four modules (a new plan, a personal record, a progression suggestion, a challenge invitation, a
finished challenge) must reach the client **in the app and by email**. The two channels deliver in completely
different ways: in the app means saving a row in our database; email means building a message and handing it to an
SMTP server, which can be slow, down, or overwhelmed. The use case that notifies should not care about either: it
should say "deliver this message on every channel" and stay the same when a channel is added (push and SMS are
obvious next steps).

### Why Factory Method
**Factory Method** lets a base class do its work with an object whose class is chosen by a subclass.
`NotificationSenderCreator` (Creator) has `deliver(message)`, which uses a `NotificationSender` (Product) that it
gets from its **factory method** `createSender()`. Each channel is a Concrete Creator that overrides only that method:
- `InAppSenderCreator` makes an `InAppSender`, which saves the `Notification` (wrapped only in logging);
- `EmailSenderCreator` makes an `SmtpEmailSender`, wrapped in the decorators email needs (pattern 9).

`NotifyHandler` (Client) holds a list of creators and calls `deliver` on each one. It never sees a sender's class.
The creator makes its sender **once**, the first time it is needed, and keeps it: a decorated sender has state (the
rate limiter's counts), which must live as long as the channel.

**Rejected alternatives:**
- *An `if (channel == EMAIL) … else …` in the use case:* every new channel changes the use case, and the use case
  would know SMTP and the database.
- *A simple factory (one static method with a `switch` on the channel):* still one place that must change for every
  channel, and it cannot keep a sender's state between calls.
- *Spring injecting every `NotificationSender` bean:* works for plain senders, but how each channel's sender is built
  (which decorators, in which order) would move into configuration instead of a class that can be read and tested.

### Participants

| GoF role | FitSync class |
|---|---|
| Creator | `NotificationSenderCreator` (`deliver` is `final`; `createSender()` is the factory method) |
| ConcreteCreator | `InAppSenderCreator` (application), `EmailSenderCreator` (infrastructure) |
| Product | `NotificationSender` (`send(Message) : Delivery`) |
| ConcreteProduct | `InAppSender`, `SmtpEmailSender` (Spring `MailSender` → Mailpit) |
| Client | `NotifyHandler` (behind `NotifyCommand`, sent by `NotificationListeners`) |

### Class diagram
Source: [`diagrams/pattern-factory-method.puml`](diagrams/pattern-factory-method.puml) · PNG:
`diagrams/png/pattern-factory-method.png`. Sequence (a completed workout ends in a notification):
[`diagrams/seq-workout-notification.puml`](diagrams/seq-workout-notification.puml) · PNG:
`diagrams/png/seq-workout-notification.png`

### Code
- [`NotificationSenderCreator`](../backend/src/main/java/com/fitsync/notification/domain/NotificationSenderCreator.java),
  [`NotificationSender`](../backend/src/main/java/com/fitsync/notification/domain/NotificationSender.java),
  [`Message`](../backend/src/main/java/com/fitsync/notification/domain/Message.java)
- [`InAppSenderCreator`](../backend/src/main/java/com/fitsync/notification/application/InAppSenderCreator.java),
  [`InAppSender`](../backend/src/main/java/com/fitsync/notification/application/InAppSender.java),
  [`NotifyHandler`](../backend/src/main/java/com/fitsync/notification/application/NotifyHandler.java)
- [`EmailSenderCreator`](../backend/src/main/java/com/fitsync/notification/infrastructure/EmailSenderCreator.java),
  [`SmtpEmailSender`](../backend/src/main/java/com/fitsync/notification/infrastructure/SmtpEmailSender.java),
  [`NotificationListeners`](../backend/src/main/java/com/fitsync/notification/infrastructure/NotificationListeners.java)

### Tests
- [`NotificationSenderCreatorTest`](../backend/src/test/java/com/fitsync/notification/domain/NotificationSenderCreatorTest.java): a creator delivers
  with the sender its factory method makes; **the sender is made once and reused**; two creators are used alike by
  the caller, each with its own kind of sender.
- [`NotificationHandlersTest`](../backend/src/test/java/com/fitsync/notification/application/NotificationHandlersTest.java): one notification goes to
  every channel (the same id in the app and in the email); without a known address the email has none.
- [`EmailSenderCreatorTest`](../backend/src/test/java/com/fitsync/notification/infrastructure/EmailSenderCreatorTest.java): the email creator's sender
  sends a plain-text email.
- [`NotificationApiTest`](../backend/src/test/java/com/fitsync/notification/web/NotificationApiTest.java): end to end, a challenge invitation reaches the
  app and a real email arrives in Mailpit (Testcontainers).

---

## 4. Abstract Factory

**Category:** creational · **Modules:** `nutrition.domain` + `training.domain` · **Requirements:** FR-09 (progression), FR-12 (calorie and macro targets)

### Problem
The client's goal (cut, bulk, maintain) changes several things at once, and they must always belong together
(specification, section 7):

| Goal | Calories | Protein, fat | Compound lifts | Isolation lifts |
|---|---|---|---|---|
| Cut | −20 %, never below the BMR | 2.2 g/kg, 25 % of kcal | RPE-based | double |
| Bulk | +10 % | 1.8 g/kg, 25 % | linear | double |
| Maintain (also: no goal yet) | ±0 | 1.8 g/kg, 30 % | double | double |

Written as `if (goal == CUT) ... else if ...` in every place that needs one of these values, the same `switch`
appears in the calorie target, the macro split and the progression engine. A new goal would have to be added in
each of them, and nothing would stop a cut's deficit from being combined with a bulk's strategy.

### Why Abstract Factory
A `GoalProfileFactory` creates **a family of related products**: one concrete factory per goal
(`CutProfileFactory`, `BulkProfileFactory`, `MaintainProfileFactory`). Each `Goal` value knows its factory
(`goal.factory()`). The code that uses the products asks the factory it was given and never asks which goal it is,
so it can only ever receive products of one goal. A new goal is one new factory and one enum value.

**One family, in two halves.** The specification places this pattern in "Nutrition + Training". Modules may not share
classes, and the products are business rules, so they cannot live in `sharedkernel`. The family is therefore split
along the module boundary, one half in each module:

- `nutrition.domain.GoalProfileFactory` creates the **calorie adjustment** and the **macro split**, used by
  `NutritionTarget.calculate`.
- `training.domain.GoalProfileFactory` creates the **progression strategies** (pattern 10) for compound and isolation
  exercises, used by `ProgressionSuggestionHandler`. It replaced the week 3 `DefaultProgressionStrategy`.

Both halves are chosen by **the same goal**, read from Identity's public contract (`identity.contracts.Profiles`),
each through its own port (`ClientProfiles` in Nutrition, `ClientGoals` in Training). Training reads the
goal at every workout, but Nutrition stores its result, so Identity announces another goal (`GoalChanged`) and
Nutrition works the target out again, with the formula the client chose. So the two halves keep matching:
a client on a cut gets a cut's deficit *and* a cut's strategy. The compiler cannot compare the two `Goal` enums, so
`GoalFamiliesTests` does: a goal added to the profile but missing from one module fails the build.

**Why isolation lifts are "double" under every goal:** the specification's table asks for it, because small muscles
cannot take a bigger step in a bulk either. The family still names both products, so a goal that needs another
isolation strategy changes one factory and nothing else.

**Rejected alternatives:**
- *A `switch` on the goal wherever a value is needed:* the same decision in several places, and every new goal edits
  all of them.
- *One factory for both modules in `sharedkernel`:* puts nutrition and training rules into the shared kernel and
  makes it depend on both modules (a dependency cycle).
- *A factory only in Nutrition, read by Training:* Training would depend on Nutrition, and the specification says the
  goal chooses Training's default strategy (section 7).
- *Factory Method (one method per product, chosen by subclassing the user):* fits one product. Here several products
  must change together, which is exactly what Abstract Factory guarantees.

### Participants

| GoF role | Nutrition half | Training half |
|---|---|---|
| AbstractFactory | `GoalProfileFactory` | `GoalProfileFactory` |
| ConcreteFactory | `CutProfileFactory`, `BulkProfileFactory`, `MaintainProfileFactory` | `CutProfileFactory`, `BulkProfileFactory`, `MaintainProfileFactory` |
| AbstractProduct / ConcreteProduct | `CalorieAdjustment`, `MacroSplit` (records, values per goal) | `ProgressionStrategy` / `LinearProgression`, `DoubleProgression`, `RpeBasedProgression` |
| Factory chooser | `Goal.factory()`, the goal from `ClientProfiles` | `Goal.factory()`, the goal from `ClientGoals` (no profile → `MAINTAIN`) |
| Client | `NutritionTarget.calculate`, called by `SetDailyTargetHandler` | `ProgressionSuggestionHandler` (one factory per workout) |

### Class diagram
Source: [`diagrams/pattern-abstract-factory.puml`](diagrams/pattern-abstract-factory.puml) ·
PNG: `diagrams/png/pattern-abstract-factory.png`

### Code
- Nutrition: [`GoalProfileFactory`](../backend/src/main/java/com/fitsync/nutrition/domain/GoalProfileFactory.java),
  [`CutProfileFactory`](../backend/src/main/java/com/fitsync/nutrition/domain/CutProfileFactory.java),
  [`BulkProfileFactory`](../backend/src/main/java/com/fitsync/nutrition/domain/BulkProfileFactory.java),
  [`MaintainProfileFactory`](../backend/src/main/java/com/fitsync/nutrition/domain/MaintainProfileFactory.java),
  [`Goal`](../backend/src/main/java/com/fitsync/nutrition/domain/Goal.java), [`NutritionTarget`](../backend/src/main/java/com/fitsync/nutrition/domain/NutritionTarget.java)
- Training: [`GoalProfileFactory`](../backend/src/main/java/com/fitsync/training/domain/GoalProfileFactory.java),
  [`CutProfileFactory`](../backend/src/main/java/com/fitsync/training/domain/CutProfileFactory.java),
  [`BulkProfileFactory`](../backend/src/main/java/com/fitsync/training/domain/BulkProfileFactory.java),
  [`MaintainProfileFactory`](../backend/src/main/java/com/fitsync/training/domain/MaintainProfileFactory.java),
  [`Goal`](../backend/src/main/java/com/fitsync/training/domain/Goal.java)
- Where the goal comes from: [`Profiles`](../backend/src/main/java/com/fitsync/identity/contracts/Profiles.java) (Identity's contract),
  [`IdentityClientProfiles`](../backend/src/main/java/com/fitsync/nutrition/infrastructure/IdentityClientProfiles.java),
  [`ProfileClientGoals`](../backend/src/main/java/com/fitsync/training/infrastructure/ProfileClientGoals.java)

### Tests
- [`GoalFamiliesTests`](../backend/src/test/java/com/fitsync/architecture/GoalFamiliesTests.java): every goal of the
  profile has its family in both modules, and no module knows another goal.
- Nutrition [`GoalProfileFactoryTest`](../backend/src/test/java/com/fitsync/nutrition/domain/GoalProfileFactoryTest.java): the three goals checked by
  hand (Ana: TDEE 2046 → cut 1637 kcal, maintain 2046, bulk 2251), **the client works with any factory without
  knowing its goal**, a deficit never goes below the BMR, the macros add up to the calories, every formula combines
  with every goal.
- Training [`GoalProfileFactoryTest`](../backend/src/test/java/com/fitsync/training/domain/GoalProfileFactoryTest.java): each goal creates its own
  family, and the families really differ.
- [`ProfileClientGoalsTest`](../backend/src/test/java/com/fitsync/training/infrastructure/ProfileClientGoalsTest.java),
  [`ContractAdaptersTest`](../backend/src/test/java/com/fitsync/nutrition/infrastructure/ContractAdaptersTest.java): both halves read the goal from
  Identity's contract; Training falls back to `MAINTAIN`, Nutrition refuses to guess.
- [`SuggestionApiTest`](../backend/src/test/java/com/fitsync/training/web/SuggestionApiTest.java) and
  [`DailyTargetApiTest`](../backend/src/test/java/com/fitsync/nutrition/web/DailyTargetApiTest.java): over HTTP, the goal saved in the profile changes
  both the progression strategy and the calorie target.

---

## 5. Composite

**Category:** structural · **Module:** `nutrition.domain` · **Requirements:** FR-11 (recipes), FR-10 (meal logging)

### Problem
A recipe is made of foods ("40 g oats, 200 ml milk, 1 banana"), but it can also contain another recipe ("granola"
inside "breakfast bowl"), which contains its own foods, and so on. The calories and macros of a recipe are the sum of
its parts, whatever each part is. Code that asks "is this part a food or a recipe?" at every level needs a separate
loop for each depth, and a recipe inside a recipe inside a recipe breaks it.

### Why Composite
`NutritionItem` is the one question everybody asks: *what are your macros, and how much do you weigh?*
- A **leaf** answers alone: a `FoodPortion` is the food's values per 100 g × grams / 100.
- A **composite** answers by asking its parts: `Recipe.macros()` is the sum of its items' `macros()`.
- A `RecipePortion` (an amount of a recipe used inside another one) asks its recipe and scales the answer.

So a recipe of any depth is added up by one line of code, and the recursion happens by itself. The tree also
protects itself: `Recipe.add` refuses a part that would make the recipe contain itself, directly or through a
sub-recipe (otherwise the sum would never end), and a recipe has at most 50 items.

The pattern pays off a second time in meal logging: a meal of "250 g of the breakfast bowl" is a `RecipePortion`, and
a meal of "40 g of oats" is a `FoodPortion`. `MealEntry` asks the portion for its macros, without knowing which kind
it is, and stores them so the history never changes when a recipe is edited later.

**Rejected alternatives:**
- *Two lists in a recipe (`foods` and `subRecipes`) with two loops:* every user of a recipe needs both loops, and the
  depth is limited by how many loops were written.
- *Saving the totals in the recipe:* the totals would go stale when a sub-recipe changes, and nothing would check
  for cycles.

### Participants

| GoF role | FitSync class |
|---|---|
| Component | `NutritionItem` (`macros()`, `weight()`) |
| Leaf | `FoodPortion` (a food + grams) |
| Composite | `Recipe` (aggregate root; `add`, cycle check, `per100g()`) |
| Leaf wrapping a composite | `RecipePortion` (an amount of a recipe used as an item) |
| Client | `CreateRecipeHandler`, `MealEntry.ofFood` / `ofRecipe` |

### Class diagram
Source: [`diagrams/pattern-composite.puml`](diagrams/pattern-composite.puml) · PNG: `diagrams/png/pattern-composite.png`

### Code
- [`NutritionItem`](../backend/src/main/java/com/fitsync/nutrition/domain/NutritionItem.java),
  [`FoodPortion`](../backend/src/main/java/com/fitsync/nutrition/domain/FoodPortion.java),
  [`RecipePortion`](../backend/src/main/java/com/fitsync/nutrition/domain/RecipePortion.java),
  [`Recipe`](../backend/src/main/java/com/fitsync/nutrition/domain/Recipe.java)
- [`MealEntry`](../backend/src/main/java/com/fitsync/nutrition/domain/MealEntry.java) (uses the portions to log a meal)

### Tests
- [`RecipeTest`](../backend/src/test/java/com/fitsync/nutrition/domain/RecipeTest.java): a recipe is the sum of its parts, **a sub-recipe is added up
  through its own parts, at any depth**, foods and recipes are treated the same way, a recipe cannot contain itself
  (directly or through a sub-recipe), the same sub-recipe twice is not a cycle, the 50-item and 10 kg limits.
- [`RecipeHandlersTest`](../backend/src/test/java/com/fitsync/nutrition/application/RecipeHandlersTest.java),
  [`JpaRecipeRepositoryTest`](../backend/src/test/java/com/fitsync/nutrition/infrastructure/JpaRecipeRepositoryTest.java),
  [`RecipeApiTest`](../backend/src/test/java/com/fitsync/nutrition/web/RecipeApiTest.java): a nested recipe is created over HTTP, saved and loaded back
  as the same tree.
- [`MealAndWaterEntryTest`](../backend/src/test/java/com/fitsync/nutrition/domain/MealAndWaterEntryTest.java): a meal from a recipe keeps the macros of
  its portion.

---

## 6. Proxy (protection)

**Category:** structural · **Module:** `social` · **Requirements:** FR-20 (visibility per data type), NFR-02
(nobody sees another user's data without permission)

### Problem
A client's progress (latest weight, recent workouts) can be seen by other people: their coach, their friends,
anyone. Each client chooses, **for each kind of data**, who may see it: Private, Coach, Friends or Public (FR-20).
The data itself lives in other modules (Body Metrics, Training) and is read through their contracts. If every place
that shows progress had to check the settings itself, the check would be repeated, easy to forget in a new screen,
and mixed with the code that fetches the data. One forgotten check leaks private data.

### Why Proxy
A **protection proxy** stands in front of the real object, has **the same interface**, and decides before each call
whether the caller may go through. `ProgressReader` is the interface (Subject). `DefaultProgressReader` (Real Subject)
only fetches data, and knows nothing about privacy. `PrivacyProgressProxy` (Proxy) is created for one viewer. For
each part it asks two questions: what level the owner chose for this kind of data (`PrivacySettings`), and who the
viewer is to the owner (`RelationshipResolver`: self, coach, friend or stranger). Then it answers with
`Visibility.allows(relationship)`:
- **allowed:** it calls the real reader and returns its answer unchanged;
- **not allowed:** it returns `ProgressPart.Hidden` and **never calls the real reader**, so data the viewer may not
  see is not even loaded.

`GetUserProgressHandler` (Client) asks `ProgressReaders.forViewer(viewer)` for its reader and always gets the proxy.
The real reader is not a Spring bean and the proxy's constructor is package-private, so a new use case cannot read
progress and forget the check. A part is
either `Visible` or `Hidden`, so "hidden" is never confused with "empty" (a client with no workouts shares an empty
list; a client who keeps workouts private shares nothing). The levels widen step by step: PRIVATE (self) → COACH
(+ the coach) → FRIENDS (+ friends) → PUBLIC (every signed-in user). Every kind of data starts PRIVATE.

**Rejected alternatives:**
- *Checking the settings in each handler or controller:* the rule is repeated wherever progress is shown, and a
  new screen that forgets it leaks data.
- *Putting the check inside the real reader:* one class would both fetch data from two modules and decide privacy;
  the fetching could no longer be reused or tested on its own.
- *Filtering after reading everything:* works, but private data is loaded first and then thrown away; one mistake in
  the filter shows it. The proxy does not read it at all.
- *Spring Security method annotations (`@PreAuthorize` with a custom expression):* hides the rule in the framework,
  outside the domain, and cannot hide one part of the answer while showing another.

**The coaching screens do not go through the proxy, on purpose.** A coach's progress view and client report
(`GetClientProgressHandler`, `CoachClientReport`) have another rule, not a forgotten one: the client **accepted** this
coach, which is the consent to share, and either of them can end the link, which takes it back at once. Both check the
active link before reading anything. The proxy answers the other question, what people see on a client's *profile*,
where the levels apply to everyone, the coach included. (See the decision table in `requirements.md`.)

### Participants

| GoF role | FitSync class |
|---|---|
| Subject | `ProgressReader` (`latestWeight`, `recentWorkouts`, each a `ProgressPart`) |
| RealSubject | `DefaultProgressReader` (infrastructure: `metrics.contracts.BodyWeights`, `training.contracts.Workouts`) |
| Creates the proxy | `ProgressReaders` (`forViewer`; the only holder of the real reader) |
| Proxy | `PrivacyProgressProxy` (with `PrivacySettingsRepository`, `RelationshipResolver`, `Visibility.allows`) |
| Client | `GetUserProgressHandler` (behind `GET /api/v1/users/{id}/progress`) |

### Class diagram
Source: [`diagrams/pattern-proxy.puml`](diagrams/pattern-proxy.puml) · PNG: `diagrams/png/pattern-proxy.png`.
Sequence (Dan views his friend Ana's progress): [`diagrams/seq-friend-progress.puml`](diagrams/seq-friend-progress.puml)
· PNG: `diagrams/png/seq-friend-progress.png`

### Code
- [`ProgressReader`](../backend/src/main/java/com/fitsync/social/domain/ProgressReader.java),
  [`ProgressReaders`](../backend/src/main/java/com/fitsync/social/domain/ProgressReaders.java),
  [`PrivacyProgressProxy`](../backend/src/main/java/com/fitsync/social/domain/PrivacyProgressProxy.java),
  [`ProgressPart`](../backend/src/main/java/com/fitsync/social/domain/ProgressPart.java),
  [`Visibility`](../backend/src/main/java/com/fitsync/social/domain/Visibility.java),
  [`RelationshipResolver`](../backend/src/main/java/com/fitsync/social/domain/RelationshipResolver.java),
  [`PrivacySettings`](../backend/src/main/java/com/fitsync/social/domain/PrivacySettings.java)
- [`DefaultProgressReader`](../backend/src/main/java/com/fitsync/social/infrastructure/DefaultProgressReader.java),
  [`GetUserProgressHandler`](../backend/src/main/java/com/fitsync/social/application/GetUserProgressHandler.java)

### Tests
- [`PrivacyProgressProxyTest`](../backend/src/test/java/com/fitsync/social/domain/PrivacyProgressProxyTest.java): the proxy is a `ProgressReader`
  that gives the real reader's answer when allowed; **by default only the owner sees anything**; **a hidden part is
  never read from the real reader** (a counting fake stays at 0); each kind of data is checked on its own; COACH is
  for the coach and not for friends; FRIENDS includes the coach; a waiting friend request is not a friendship; a
  changed setting counts at once.
- [`VisibilityTest`](../backend/src/test/java/com/fitsync/social/domain/VisibilityTest.java) (who may see each level),
  [`RelationshipResolverTest`](../backend/src/test/java/com/fitsync/social/domain/RelationshipResolverTest.java),
  [`GetUserProgressHandlerTest`](../backend/src/test/java/com/fitsync/social/application/GetUserProgressHandlerTest.java),
  [`DefaultProgressReaderTest`](../backend/src/test/java/com/fitsync/social/infrastructure/DefaultProgressReaderTest.java).
- [`UserProgressApiTest`](../backend/src/test/java/com/fitsync/social/web/UserProgressApiTest.java): over HTTP, Ana, her friend, her coach and a
  stranger each see only what Ana shares; an unknown id looks like a client who shares nothing; the
  application has no `ProgressReader` bean without the proxy.

---

## 7. Adapter

**Category:** structural · **Module:** `nutrition` · **Requirements:** FR-10 (food search, external food database)

### Problem
FitSync's own catalogue holds the common foods, but clients also search for branded products. Open Food Facts has
millions of them, through an HTTP API with its own JSON: products in `hits`, values in a map called `nutriments` with
keys like `energy-kcal_100g`, energy sometimes only in kilojoules, brands as a list or a string, missing or impossible
values. If the application layer read that JSON, the use case would be tied to one external service: its format,
its failures, and its changes.

The format did change during development: the old search endpoint (`/cgi/search.pl`) answered 503 most of the time,
and the project moved to `search.openfoodfacts.org`.

### Why Adapter
The domain says what it needs in its own words, as a port: `FoodCatalog.search(FoodSearch, limit)` returns a list of
`Food`. `OpenFoodFactsAdapter` implements that port and is the only class that knows Open Food Facts. It sends the
request, reads the JSON, and translates each product into a `Food`:
- kJ → kcal when only kilojoules are given (1 kcal = 4.184 kJ);
- values rounded to 0.01;
- products with missing or impossible values are left out.

Any failure (timeout, error, unreadable answer) becomes an empty list, so a search still shows the local results.
`SearchFoodsHandler` asks the external catalogue only when the local one finds fewer than 5 foods. It only
reads: the external foods it uses are saved by a command, `ImportFoodsCommand`, so they get a FitSync id and are not
saved twice. The transaction starts after the external call has ended, so a slow answer holds no database connection.

**Moving to the new endpoint changed only the adapter**, and its test. No use case, controller or other test
changed, which is exactly what the pattern promises.

**Rejected alternatives:**
- *Calling `RestClient` inside `SearchFoodsHandler`:* the application layer would depend on HTTP and on Open Food
  Facts' JSON, and could be tested only with a fake server.
- *Generating a client from an OpenAPI description:* still exposes the external model, and Open Food Facts' search
  API has no stable description to generate from.

### Participants

| GoF role | FitSync class |
|---|---|
| Target | `FoodCatalog` (domain port) |
| Adapter | `OpenFoodFactsAdapter` (`nutrition.infrastructure`) |
| Adaptee | Open Food Facts Search API (`search.openfoodfacts.org/search`), read as `SearchResponse` / `Product` records |
| Client | `SearchFoodsHandler` |
| Wiring | `NutritionConfiguration.externalFoodCatalog` (the adapter when enabled, a catalogue that finds nothing in tests) |

### Class diagram
Source: [`diagrams/pattern-adapter.puml`](diagrams/pattern-adapter.puml) · PNG: `diagrams/png/pattern-adapter.png`

### Code
- [`FoodCatalog`](../backend/src/main/java/com/fitsync/nutrition/domain/FoodCatalog.java)
- [`OpenFoodFactsAdapter`](../backend/src/main/java/com/fitsync/nutrition/infrastructure/OpenFoodFactsAdapter.java),
  [`OpenFoodFactsProperties`](../backend/src/main/java/com/fitsync/nutrition/infrastructure/OpenFoodFactsProperties.java),
  [`NutritionConfiguration`](../backend/src/main/java/com/fitsync/nutrition/infrastructure/NutritionConfiguration.java)
- [`SearchFoodsHandler`](../backend/src/main/java/com/fitsync/nutrition/application/SearchFoodsHandler.java),
  [`ImportFoodsHandler`](../backend/src/main/java/com/fitsync/nutrition/application/ImportFoodsHandler.java)

### Tests
- [`OpenFoodFactsAdapterTest`](../backend/src/test/java/com/fitsync/nutrition/infrastructure/OpenFoodFactsAdapterTest.java): against a fake server,
  never the internet. It checks that the adapter asks Open Food Facts in its own format, **translates a product into
  a `Food` with exact values per 100 g**, converts kilojoules, leaves out products it cannot trust, and turns an
  error, a timeout or an unreadable answer into no foods.
- [`SearchFoodsHandlerTest`](../backend/src/test/java/com/fitsync/nutrition/application/SearchFoodsHandlerTest.java): with a fake `FoodCatalog`
  (the port makes this possible). Enough local results mean no external call; external foods are saved once; an
  unavailable catalogue still gives the local results.
- [`ExternalFoodSearchApiTest`](../backend/src/test/java/com/fitsync/nutrition/web/ExternalFoodSearchApiTest.java): over HTTP, an external food is
  saved and keeps its FitSync id.

---

## 8. Facade

**Category:** structural · **Module:** `reporting` · **Requirements:** FR-26 (daily dashboard), NFR-04 (dashboard
under 500 ms)

### Problem
The dashboard shows a client's day on one screen: calories, macros and water (Nutrition), the day's workouts
(Training), the latest weight (Body Metrics) and the goal (Identity). That is **four modules**, each with its own
contract, types and rules. Without help, the screen would make four calls, know four APIs, and work out the rules
itself: how many calories are left, which workouts count as "today", which weigh-in is the latest.

### Why Facade
A **Facade** gives one simple interface to a set of subsystems. `DashboardFacade.dashboard(clientId, date)` is the
single call; behind it, the facade asks four ports of the Reporting module (`NutritionLog`, `WorkoutLog`,
`WeightLog`, `GoalLookup`), each implemented by an adapter over one module's contract, and assembles a
`DashboardView`. The rules live in one place: remaining kcal = target − eaten, only workouts completed on that day,
the latest weigh-in of the last 30 days. The subsystems are not hidden from the rest of the system (the reports use
the same ports), they are only simplified for this caller. The facade logs how long each dashboard took, which is
how NFR-04 is measured.

**Rejected alternatives:**
- *Four calls from the frontend:* four round trips on a phone, and the rules repeated in TypeScript.
- *A dashboard table filled by events:* fast to read, but a second copy of every module's data that must be kept in
  step; too much for one screen in Phase 1.
- *The controller calling the four contracts:* the web layer would hold the rules and depend on four modules.

### Participants

| GoF role | FitSync class |
|---|---|
| Facade | `DashboardFacade` (application) |
| Subsystems | Nutrition, Training, Body Metrics, Identity, reached through the ports `NutritionLog`, `WorkoutLog`, `WeightLog`, `GoalLookup` and their adapters (`ReportingNutritionLog`, `ReportingWorkoutLog`, `ReportingWeightLog`, `ReportingGoalLookup`) |
| Client | `DashboardController` (`GET /api/v1/dashboard?date=`) |

### Class diagram
Source: [`diagrams/pattern-facade.puml`](diagrams/pattern-facade.puml) · PNG: `diagrams/png/pattern-facade.png`

### Code
- [`DashboardFacade`](../backend/src/main/java/com/fitsync/reporting/application/DashboardFacade.java),
  [`DashboardView`](../backend/src/main/java/com/fitsync/reporting/application/DashboardView.java)
- Ports: [`NutritionLog`](../backend/src/main/java/com/fitsync/reporting/domain/NutritionLog.java),
  [`WorkoutLog`](../backend/src/main/java/com/fitsync/reporting/domain/WorkoutLog.java), [`WeightLog`](../backend/src/main/java/com/fitsync/reporting/domain/WeightLog.java),
  [`GoalLookup`](../backend/src/main/java/com/fitsync/reporting/domain/GoalLookup.java)
- New contracts: [`NutritionDays`](../backend/src/main/java/com/fitsync/nutrition/contracts/NutritionDays.java),
  [`BodyWeightHistory`](../backend/src/main/java/com/fitsync/metrics/contracts/BodyWeightHistory.java)

### Tests
- [`DashboardFacadeTest`](../backend/src/test/java/com/fitsync/reporting/application/DashboardFacadeTest.java): **one call brings the day from four
  modules** (remaining kcal, only today's workout, the latest weigh-in); a new client gets an empty but complete
  dashboard for today.
- [`ReportingAdaptersTest`](../backend/src/test/java/com/fitsync/reporting/infrastructure/ReportingAdaptersTest.java): each adapter translates its
  module's contract and keeps only the asked days.
- [`ReportingApiTest`](../backend/src/test/java/com/fitsync/reporting/web/ReportingApiTest.java): end to end, what a client logs in Nutrition,
  Training and Body Metrics shows on the dashboard; the dashboard is for clients only.

---

## 9. Decorator

**Category:** structural · **Module:** `notification` · **Requirements:** FR-24 (notifications), NFR-10 (logging)

### Problem
Sending an email is more than sending it. Every email should be **logged**; a mail server that does not answer for a
moment should be **tried again**; a burst of events (a workout with five exercises can produce five suggestions)
must not **flood an inbox**; and an email must go out only **after the transaction commits**, otherwise a rolled-back
workout could still send "well done", and a mail server that is down could undo a saved workout. Putting all of that
in the sender makes one class with four jobs; subclasses for each combination (a logging retrying sender, a logging
rate-limited sender…) multiply.

### Why Decorator
A **Decorator** has the same interface as the object it wraps and adds one thing before or after passing the call on.
`SenderDecorator` implements `NotificationSender` and holds the wrapped sender; each concrete decorator adds one
extra:
- `LoggingSenderDecorator`: one log line per message and outcome (JDK `System.Logger`, so the domain stays free of
  logging libraries);
- `RetrySenderDecorator`: up to 3 tries, waiting 200 ms and then 400 ms;
- `RateLimitSenderDecorator`: at most 10 emails per person in any hour; above that, `RATE_LIMITED` (the notification
  is still in the app);
- `AfterCommitSenderDecorator` (infrastructure, it needs Spring's transactions): sends after the commit, on a background
  thread, so a slow mail server keeps no request waiting; it answers `QUEUED`, and a failure is logged, never thrown.

`EmailSenderCreator` stacks them: `AfterCommit → Logging → RateLimit → Retry → SmtpEmailSender`. The order matters
and is chosen in one method: a message over the limit is dropped before any try, and the outcome is logged once,
not once per try. The in-app channel uses only logging.

The background threads are Spring Boot's (`spring.task.execution`: 2 threads, at most 1000 emails waiting), and SMTP
gives up after 3 seconds of silence (`spring.mail.properties`). The queue is in memory: emails still waiting when the
application crashes are lost, but the notification is in the app.

**Rejected alternatives:**
- *Everything inside `SmtpEmailSender`:* one class with four reasons to change, and the extras could not be reused
  for another channel or tested alone.
- *Subclasses (`RetryingSmtpSender`, …):* one class per combination, fixed at compile time.
- *Spring Retry / AOP annotations:* hides the behaviour in the framework, outside the domain, and the order of the
  extras is no longer visible in the code.

### Participants

| GoF role | FitSync class |
|---|---|
| Component | `NotificationSender` |
| ConcreteComponent | `SmtpEmailSender` (and `InAppSender`) |
| Decorator | `SenderDecorator` (holds `wrapped`) |
| ConcreteDecorator | `LoggingSenderDecorator`, `RetrySenderDecorator`, `RateLimitSenderDecorator`, `AfterCommitSenderDecorator` |
| Assembler | `EmailSenderCreator.createSender()` (the Factory Method of pattern 3) |

### Class diagram
Source: [`diagrams/pattern-decorator.puml`](diagrams/pattern-decorator.puml) · PNG:
`diagrams/png/pattern-decorator.png`

### Code
- [`SenderDecorator`](../backend/src/main/java/com/fitsync/notification/domain/SenderDecorator.java),
  [`LoggingSenderDecorator`](../backend/src/main/java/com/fitsync/notification/domain/LoggingSenderDecorator.java),
  [`RetrySenderDecorator`](../backend/src/main/java/com/fitsync/notification/domain/RetrySenderDecorator.java),
  [`RateLimitSenderDecorator`](../backend/src/main/java/com/fitsync/notification/domain/RateLimitSenderDecorator.java)
- [`AfterCommitSenderDecorator`](../backend/src/main/java/com/fitsync/notification/infrastructure/AfterCommitSenderDecorator.java),
  [`EmailSenderCreator`](../backend/src/main/java/com/fitsync/notification/infrastructure/EmailSenderCreator.java)

### Tests
- [`SenderDecoratorsTest`](../backend/src/test/java/com/fitsync/notification/domain/SenderDecoratorsTest.java): retry tries again and waits longer each
  time, then gives up; **the rate limit counts per person in a moving one-hour window** (a movable clock); logging
  passes the message on and logs the outcome or the failure; **the decorators stack** around the same sender (a
  failure retried under the hood, then the next message rate-limited without reaching the sender).
- [`EmailSenderCreatorTest`](../backend/src/test/java/com/fitsync/notification/infrastructure/EmailSenderCreatorTest.java): the real stack; a failed
  try is repeated; too many emails are dropped; **inside a transaction the email waits for the commit**; a rollback
  sends nothing; a failure after the commit, or a full queue, is only logged.
- [`SlowMailServerTest`](../backend/src/test/java/com/fitsync/notification/infrastructure/SlowMailServerTest.java): **the request ends while the mail server
  has not answered yet**.
- [`SmtpTimeoutTest`](../backend/src/test/java/com/fitsync/notification/infrastructure/SmtpTimeoutTest.java): a mail server that stays silent is given up on.

---

## 10. Strategy

**Category:** behavioral · **Modules:** `training.domain`, `nutrition.domain` · **Requirements:** FR-09 (progression suggestion), FR-12 (BMR and TDEE)

### Problem
After a workout, the system proposes the weight and reps for the next one (specification, section 7). *How much*
heavier depends on the kind of exercise and lifter: a squat goes up 5 kg each time (linear), a cable fly first adds
reps from 8 to 12 and only then the smallest step (double progression), an advanced lifter adjusts the weight to keep
RPE at 8 (RPE-based). Writing all three in one method means a growing `if/switch` on the strategy name, which every
new strategy has to change, and which cannot be tested one strategy at a time.

Nutrition has the same problem with the **basal metabolic rate** (BMR, specification, FR-12). Three accepted formulas
give different answers from different data: Mifflin-St Jeor (the default) and Harris-Benedict use weight, height, age
and sex; Katch-McArdle uses only lean mass, so it needs the body fat. The client chooses one.

### Why Strategy
`ProgressionStrategy` is an interface with two questions: *which rep range do you aim for?* (`repRange`) and *what is
the next target when the client has earned an increase?* (`increase`). Each way of progressing is one class. Linear and
RPE-based progression aim for the most reps the client has done since they came to the current weight, not for those of
the latest workout, so a worse workout misses the target instead of lowering it. The
engine receives the strategy as an object and never asks which one it is.

The strategy works together with the rule chain (pattern 14): **the rules decide *whether* to go up, the strategy
decides *how much*.** `IncreaseRule` is the only rule that calls `strategy.increase(...)`; `TooHardRule` and
`HoldRule` only read the strategy's rep range.

**Who chooses the strategy:** the client's goal, through an Abstract Factory (pattern 4). For example, a cut
uses RPE-based progression for compound lifts, and a bulk uses linear progression. In week 3,
`DefaultProgressionStrategy` chose by the exercise type alone. In week 4 the goal's factory replaced it, and **no
strategy and no rule changed**: the proof that the strategies are really independent of who chooses them.

**In Nutrition**, `BmrFormula` is the strategy, with `bmr(BodyStats)`. `MifflinStJeor`, `HarrisBenedict` and
`KatchMcArdle` are the concrete strategies. The context is `EnergyExpenditure.of(formula, body, activity)`: it asks
the formula for the BMR, multiplies by the activity level to get the TDEE, and rounds only at the end. It never
knows which formula it has. `BmrFormulaType` turns the client's choice (a name in the request) into the strategy
object; leaving it out means Mifflin-St Jeor. A formula that cannot answer refuses instead of guessing: Katch-McArdle
without a body fat value returns `BODY_FAT_REQUIRED`.

**Rejected alternatives:**
- *An enum `StrategyType` with a `switch` inside the engine:* every new strategy edits the engine (closed for
  extension), and the three calculations are tested only through the engine.
- *Inheritance (`LinearProgressionEngine extends ProgressionEngine`):* the strategy would be fixed when the engine is
  created, and a second axis of variation (the rules) would multiply the subclasses.

### Participants

| GoF role | Training (FR-09) | Nutrition (FR-12) |
|---|---|---|
| Strategy | `ProgressionStrategy` | `BmrFormula` |
| ConcreteStrategy | `LinearProgression`, `DoubleProgression`, `RpeBasedProgression` | `MifflinStJeor`, `HarrisBenedict`, `KatchMcArdle` |
| Context | `ProgressionContext` (exercise + history + strategy), used by `IncreaseRule`, `TooHardRule`, `HoldRule` | `EnergyExpenditure` (BMR → TDEE) |
| Client (chooses the strategy) | `ProgressionSuggestionHandler`, via the goal's `GoalProfileFactory` (pattern 4) | `SetDailyTargetHandler`, via `BmrFormulaType` (the client's choice) |

### Class diagram
Source: [`diagrams/pattern-strategy.puml`](diagrams/pattern-strategy.puml) · PNG: `diagrams/png/pattern-strategy.png`

### Code
- [`ProgressionStrategy`](../backend/src/main/java/com/fitsync/training/domain/ProgressionStrategy.java)
- [`LinearProgression`](../backend/src/main/java/com/fitsync/training/domain/LinearProgression.java),
  [`DoubleProgression`](../backend/src/main/java/com/fitsync/training/domain/DoubleProgression.java),
  [`RpeBasedProgression`](../backend/src/main/java/com/fitsync/training/domain/RpeBasedProgression.java)
- [`BmrFormula`](../backend/src/main/java/com/fitsync/nutrition/domain/BmrFormula.java),
  [`MifflinStJeor`](../backend/src/main/java/com/fitsync/nutrition/domain/MifflinStJeor.java),
  [`HarrisBenedict`](../backend/src/main/java/com/fitsync/nutrition/domain/HarrisBenedict.java),
  [`KatchMcArdle`](../backend/src/main/java/com/fitsync/nutrition/domain/KatchMcArdle.java),
  [`EnergyExpenditure`](../backend/src/main/java/com/fitsync/nutrition/domain/EnergyExpenditure.java),
  [`BmrFormulaType`](../backend/src/main/java/com/fitsync/nutrition/domain/BmrFormulaType.java)

### Tests
- [`ProgressionStrategiesTest`](../backend/src/test/java/com/fitsync/training/domain/ProgressionStrategiesTest.java):
  **the same history gives three different targets, depending only on the strategy object**; +2.5 kg upper body,
  +5 kg legs, rounding up to a machine's 5 kg step; double progression back to 8 reps; RPE-based at least one step.
- [`ProgressionEngineTest`](../backend/src/test/java/com/fitsync/training/domain/ProgressionEngineTest.java):
  a cable fly over six workouts, 8 → 9 → 10 → 11 → 12 → 12 reps, then +2.5 kg and back to 8; **fewer reps at the same weight are never an increase**.
- [`ProgressionSuggestionHandlerTest`](../backend/src/test/java/com/fitsync/training/application/ProgressionSuggestionHandlerTest.java):
  the same workout gets a different strategy when the client's goal changes.
- [`BmrFormulaTest`](../backend/src/test/java/com/fitsync/nutrition/domain/BmrFormulaTest.java): each formula checked by hand (Ana, 30, 165 cm,
  60 kg: Mifflin-St Jeor 1320 kcal), **the context works with any formula without knowing which one**, a new formula
  is a new class and the context does not change, Katch-McArdle refuses to guess without body fat, rounding only at
  the end.
- [`SetDailyTargetHandlerTest`](../backend/src/test/java/com/fitsync/nutrition/application/SetDailyTargetHandlerTest.java): the client's choice of
  formula changes the target (Harris-Benedict, Katch-McArdle with 25 % body fat).

---

## 11. Observer

**Category:** behavioral · **Module:** `sharedkernel` · **Requirements:** NFR-07 (decoupled modules); used by FR-08, FR-09, FR-24

### Problem
When a workout is completed, several modules must react: Training computes the next progression suggestion,
Notification informs the client, Social updates challenge progress. If Training called each of them directly,
it would depend on all of them, every new reaction would require changing Training, and the module boundaries
verified by Spring Modulith would be broken.

### Why Observer
The publisher announces *what happened* (`WorkoutCompleted`) through a `DomainEventDispatcher` (the subject),
and every interested module registers a `DomainEventHandler` (an observer). The publisher knows no observer,
so new reactions are added without touching it (open/closed principle).

This is now visible in the code: `CompleteWorkoutHandler` was written in step 7 and has not changed since, yet two
observers react to its event: `PersonalRecordDetector` (FR-08) and `ProgressionSuggestionHandler` (FR-09). Each was
added as one class and one bean. In week 6 the first observer **in another module** arrived: Social counts
challenge workouts (FR-22). Following ADR 0004, Training's `PublicWorkoutCompletedPublisher` (itself an observer)
publishes a public copy, `training.contracts.WorkoutCompleted`, and Social's `ChallengeWorkoutListener` turns it into
a Social command; Training was not changed. Inside a module, observers run in the
transaction of the completion, so the workout, its records and its suggestions are saved together or not at all.
**Public events wait for the commit** (`PublicEvent`): each observer in another module then runs in its own
transaction, and if one fails, it is logged and the workout stays saved.

**Rejected alternatives:**
- *Direct calls between modules:* simple, but couples every module to every reaction and creates cycles.
- *Spring's `ApplicationEventPublisher` and `@EventListener` directly in the modules:* works, but puts Spring
  into the domain and application layers (forbidden by rules 1 and 2 of the specification, section 6) and hides
  the pattern inside the framework. Our interfaces are framework-free; Spring is used only as the transport
  inside `sharedkernel.infrastructure` (see [ADR 0004](adr/0004-custom-dispatcher.md)).

### Participants

| GoF role | FitSync class |
|---|---|
| Subject | `DomainEventDispatcher` (interface, `sharedkernel`) |
| ConcreteSubject | `SpringDomainEventDispatcher` + `DomainEventRouter` (`sharedkernel.infrastructure`) |
| Observer | `DomainEventHandler<E>` (interface, `sharedkernel`) |
| ConcreteObserver | `PersonalRecordDetector`, `ProgressionSuggestionHandler` (Training); Notification and Social (weeks 6–7) |
| State passed to observers | the `DomainEvent` record (`WorkoutCompleted`, `PersonalRecordAchieved`, `ProgressionSuggested`; `BodyWeightLogged` and `DailyTargetReached` are published already, observed from week 7) |

### Class diagram
Source: [`diagrams/pattern-observer.puml`](diagrams/pattern-observer.puml) · PNG: `diagrams/png/pattern-observer.png`

### Code
- [`DomainEventDispatcher`](../backend/src/main/java/com/fitsync/sharedkernel/DomainEventDispatcher.java)
- [`DomainEventHandler`](../backend/src/main/java/com/fitsync/sharedkernel/DomainEventHandler.java)
- [`SpringDomainEventDispatcher`](../backend/src/main/java/com/fitsync/sharedkernel/infrastructure/SpringDomainEventDispatcher.java)
- [`DomainEventRouter`](../backend/src/main/java/com/fitsync/sharedkernel/infrastructure/DomainEventRouter.java)
- [`PersonalRecordDetector`](../backend/src/main/java/com/fitsync/training/application/PersonalRecordDetector.java),
  [`ProgressionSuggestionHandler`](../backend/src/main/java/com/fitsync/training/application/ProgressionSuggestionHandler.java)

### Tests
- [`DomainEventRouterTest`](../backend/src/test/java/com/fitsync/sharedkernel/infrastructure/DomainEventRouterTest.java):
  every observer of a type receives the event, observers of other types do not, an event without observers is
  ignored, an observer of a supertype receives all subtypes; an internal event is delivered in the publisher's
  transaction, a public one only after its commit, and an observer that fails stops nobody else. No Spring context.
- [`DomainEventDispatcherIntegrationTest`](../backend/src/test/java/com/fitsync/sharedkernel/infrastructure/DomainEventDispatcherIntegrationTest.java):
  the full chain inside a Spring context, with observers discovered automatically.
- [`PersonalRecordDetectorTest`](../backend/src/test/java/com/fitsync/training/application/PersonalRecordDetectorTest.java),
  [`ProgressionSuggestionHandlerTest`](../backend/src/test/java/com/fitsync/training/application/ProgressionSuggestionHandlerTest.java):
  each concrete observer alone, with the event handed to it directly.
- [`ExerciseHistoryApiTest`](../backend/src/test/java/com/fitsync/training/web/ExerciseHistoryApiTest.java),
  [`SuggestionApiTest`](../backend/src/test/java/com/fitsync/training/web/SuggestionApiTest.java):
  completing a workout over HTTP reaches both observers through the real dispatcher.

---

## 12. State

**Category:** behavioral · **Module:** `social.domain` · **Requirements:** FR-22 (challenges with invitations and
automatic completion)

### Problem
A challenge ("12 workouts in 30 days") goes through stages: set up, invitations out, under way, over, or called
off. **The same action has a different meaning in each stage:** a friend may join only while invitations are open; a
workout counts until the challenge is over; nothing may change once it is over. With a status field, every
method of `Challenge` would start with a `switch` on it, and the rules of one stage would be spread over six methods.
Adding a stage, or changing one, would mean editing all of them.

### Why State
Each stage is **its own class** holding that stage's rules: `Draft`, `Inviting`, `Active`, `Finished`, `Cancelled`,
behind the sealed interface `ChallengeState`. The `Challenge` (Context) keeps its current state and **hands every
action to it**: `join(user)` is `state.join(this, user)`. `ChallengeState` refuses every action by default, and each
stage overrides only what it allows. A state that allows an action changes the challenge and may move it on, for
example `Inviting.start` → `challenge.moveTo(new Active())`, recording `ChallengeStarted`.

- **Draft:** only the creator is in; the first invitation moves it to Inviting; at the start date, with nobody
  invited, it is called off.
- **Inviting:** the creator invites more friends, invited friends join, and a block between somebody and the creator
  takes that person out (`withdraw`); at the start date it becomes Active with
  at least 2 joined, otherwise it is called off.
- **Active:** nobody can be invited, join or call it off any more; after the end date it finishes and records
  `ChallengeFinished` with those who reached the goal.
- **Finished, Cancelled:** every action is refused.

A workout counts for people who joined, between the start and the end date. On the start date the hourly job may not
have moved the challenge to Active yet, so Draft and Inviting count that day's workouts too.

Two actions on one challenge at the same moment (the job starts it while its creator cancels it) run one after the
other: `ChallengeRepository.findForChange` locks the row, as for a workout session, so the second one is decided by
the state the first one left.

The stages move on by themselves: a scheduled job (`ChallengeScheduler`, every hour) sends `AdvanceChallengesCommand`,
whose handler only asks each due challenge to start or finish; the states decide. "Today" comes from a `Clock`, so
the tests choose the day. Workouts arrive from Training's public `WorkoutCompleted` event (Observer, pattern 11).
`ChallengeStatus` only *names* the stage, for the database and the API, and turns a stored name back into its state
object.

**Rejected alternatives:**
- *A status enum and a `switch` in every method:* the rules of one stage are scattered across all the methods, and
  the compiler cannot help when a stage is added.
- *Behaviour on the enum constants (each constant overriding methods):* close, but the states need the challenge's
  package-private operations and would mix the stage's name (stored, shown) with its behaviour.
- *A generic state-machine library (Spring Statemachine):* heavy for five stages, puts the framework into the domain
  (forbidden by rules 1 and 2 of the specification, section 6) and hides the pattern.

### Participants

| GoF role | FitSync class |
|---|---|
| Context | `Challenge` (aggregate root) |
| State | `ChallengeState` (sealed interface; every action refused by default) |
| ConcreteState | `Draft`, `Inviting`, `Active`, `Finished`, `Cancelled` |
| Clients | `CreateChallengeHandler`, `InviteToChallengeHandler`, `JoinChallengeHandler`, `CancelChallengeHandler`, `RecordChallengeWorkoutHandler`, `AdvanceChallengesHandler` (sent by `ChallengeScheduler`) |

### Class diagram
Source: [`diagrams/pattern-state.puml`](diagrams/pattern-state.puml) · PNG: `diagrams/png/pattern-state.png`.
State diagram (the life cycle): [`diagrams/state-challenge.puml`](diagrams/state-challenge.puml) · PNG:
`diagrams/png/state-challenge.png`

### Code
- [`Challenge`](../backend/src/main/java/com/fitsync/social/domain/Challenge.java),
  [`ChallengeState`](../backend/src/main/java/com/fitsync/social/domain/ChallengeState.java),
  [`Draft`](../backend/src/main/java/com/fitsync/social/domain/Draft.java), [`Inviting`](../backend/src/main/java/com/fitsync/social/domain/Inviting.java),
  [`Active`](../backend/src/main/java/com/fitsync/social/domain/Active.java), [`Finished`](../backend/src/main/java/com/fitsync/social/domain/Finished.java),
  [`Cancelled`](../backend/src/main/java/com/fitsync/social/domain/Cancelled.java), [`ChallengeStatus`](../backend/src/main/java/com/fitsync/social/domain/ChallengeStatus.java)
- [`AdvanceChallengesHandler`](../backend/src/main/java/com/fitsync/social/application/AdvanceChallengesHandler.java),
  [`ChallengeScheduler`](../backend/src/main/java/com/fitsync/social/infrastructure/ChallengeScheduler.java),
  [`RecordChallengeWorkoutHandler`](../backend/src/main/java/com/fitsync/social/application/RecordChallengeWorkoutHandler.java)

### Tests
- [`ChallengeStateTest`](../backend/src/test/java/com/fitsync/social/domain/ChallengeStateTest.java): **every action tried in every stage**: invite,
  join, withdraw, cancel, start, finish and counting a workout each succeed only where the stage allows it, and **a refusal
  changes nothing** (same stage, same participants, no event).
- [`ChallengeTest`](../backend/src/test/java/com/fitsync/social/domain/ChallengeTest.java): a whole challenge from creation to its results, with
  `ChallengeStarted` and `ChallengeFinished`; called off with fewer than 2 people; workouts outside the dates do not
  count.
- [`ChallengeConcurrencyTest`](../backend/src/test/java/com/fitsync/social/infrastructure/ChallengeConcurrencyTest.java): a cancelled
  challenge is not brought back by the job, and one the job has just started can no longer be cancelled.
- [`ChallengeProgressHandlersTest`](../backend/src/test/java/com/fitsync/social/application/ChallengeProgressHandlersTest.java): with a fixed clock,
  the scheduled run starts, calls off and finishes challenges on the right day; a second run changes nothing.
- [`ChallengeApiTest`](../backend/src/test/java/com/fitsync/social/web/ChallengeApiTest.java),
  [`ChallengeFlowApiTest`](../backend/src/test/java/com/fitsync/social/web/ChallengeFlowApiTest.java): over HTTP; after a cancel, joining is refused
  with `join-closed`; a workout completed in Training counts in the active challenge.

---

## 13. Command

**Category:** behavioral · **Module:** `training.domain` · **Requirements:** FR-07 (edit, delete, undo/redo while logging)

### Problem
At the gym, a client logs sets with one hand between sets, and mistakes happen: a wrong weight, a set logged twice.
FR-07 asks for edit, delete, and undo/redo of the last actions. Undo needs to know *what* was done and *how to
reverse it*: removing a set must remember where it was so undo puts it back in the same place; editing must remember
the old values. And because every tap is a separate HTTP request, the history must survive between requests.

### Why Command
Every change to the sets is an object: `AddSetLogCommand`, `EditSetLogCommand`, `RemoveSetLogCommand`. Each knows how
to `execute` itself on a session and how to `undo` itself, and carries exactly the data it needs for both (the
removed set and its position; the set before and after the edit). `CommandHistory` keeps two stacks: performing a
command pushes it on *done* and empties *undone*; undo moves the top of *done* to *undone*; redo moves it back.
The commands are records, so the whole history is plain data that the database adapter stores in `log_command`
(migration V4) and the builder restores (pattern 1).

Only the invoker can run a command. The records are public, because the adapter reads and rebuilds them, but
`execute` and `undo` take an `ExercisesToChange`, a package-private type that only the session can give. Code in
another layer that tries to run a command, and so to change sets behind the history's back, does not compile.

The names end in `LogCommand` so they are not mistaken for the application's use-case commands
(`AddSetCommand`, handled by the command dispatcher), which are requests, not undoable actions.

**Rejected alternatives:**
- *Snapshots (Memento) of the whole session before each change:* simpler undo, but stores every set again for every
  tap, and says nothing about *what* changed.
- *An `if` per action type inside `undo()`:* every new undoable action edits the undo code, and the "how to reverse"
  logic lives far from the "how to do" logic.

### Participants

| GoF role | FitSync class |
|---|---|
| Command | `LogCommand` (sealed interface) |
| ConcreteCommand | `AddSetLogCommand`, `EditSetLogCommand`, `RemoveSetLogCommand` |
| Invoker | `CommandHistory` (done / undone stacks) |
| Receiver | `SessionExercise` (its sets) |
| Client | `WorkoutSession` (`addSet`, `editSet`, `removeSet`, `undo`, `redo`) |

### Class diagram
Source: [`diagrams/pattern-command.puml`](diagrams/pattern-command.puml) · PNG: `diagrams/png/pattern-command.png`

### Code
- [`LogCommand`](../backend/src/main/java/com/fitsync/training/domain/LogCommand.java) and its three records
- [`CommandHistory`](../backend/src/main/java/com/fitsync/training/domain/CommandHistory.java)
- [`LogCommandRow`](../backend/src/main/java/com/fitsync/training/infrastructure/LogCommandRow.java) (persistence)

### Tests
- [`CommandHistoryTest`](../backend/src/test/java/com/fitsync/training/domain/CommandHistoryTest.java): the two
  stacks, a new action clears redo, nothing to undo/redo, no other package can run a command.
- [`WorkoutSessionUndoRedoTest`](../backend/src/test/java/com/fitsync/training/domain/WorkoutSessionUndoRedoTest.java):
  undo of a removal puts the set back in the same place, undo of an edit restores the old values with the same id.
- [`UndoRedoApiTest`](../backend/src/test/java/com/fitsync/training/web/UndoRedoApiTest.java): undo and redo across
  separate HTTP requests (the history is saved with the session).

---

## 14. Chain of Responsibility

**Category:** behavioral · **Module:** `training.domain` · **Requirements:** FR-05, FR-07 (set validation), FR-09 (progression rules)

### Problem
Two places in Training must apply an ordered list of rules, where the order matters:

1. **Validating a logged set:** an external-weight exercise needs a weight greater than zero; the weight must be a
   multiple of the exercise's step; a warm-up must be lighter than the heaviest working set, whichever is
   logged first. The client should see
   the *first* problem.
2. **Choosing the next target** (specification, section 7): deload after 3 stalled sessions, else keep the weight if
   the last session was too hard, else increase after two good sessions, else hold. The *first* rule that applies
   decides, so the order is the business logic itself.

One long method of `if/else` would mix all the rules, make the order hard to see and to change, and could only be
tested as a whole.

### Why Chain of Responsibility
Each rule is a handler class with one question. An abstract base class (`SetValidationHandler`, `ProgressionRule`)
holds the link to the next handler and the "ask me, otherwise pass it on" logic, written once; each subclass
implements only its own check (`check` / `tryApply`). The order is written in exactly one place
(`SetValidationChain.standard()`, `ProgressionChain.standard()`), and a test can build any shorter chain.

The two chains stop differently, which is the point of having both:
- **Validation** stops at the first *error* (a set that passes every rule is valid).
- **Progression** stops at the first rule that *has an answer*; `HoldRule` always answers, so the chain always ends
  with a target.

**Rejected alternatives:**
- *One method with `if/else`:* the order is hidden among the conditions, and adding a rule means editing it.
- *A list of rules in a loop:* would work for validation, but the GoF chain lets each handler decide whether to pass
  on, and keeps the exact shape of the specification's code (section 7).

### Participants

| GoF role | Set validation | Progression rules |
|---|---|---|
| Handler | `SetValidationHandler` | `ProgressionRule` |
| ConcreteHandler | `WeightRequiredRule`, `WeightStepRule`, `WarmupLighterRule` | `DeloadRule`, `TooHardRule`, `IncreaseRule`, `HoldRule` |
| Chain assembly | `SetValidationChain.standard()` | `ProgressionChain.standard()` |
| Request | `SetEntry` + `SetValidationContext` | `ProgressionContext` |
| Client | `AddSetHandler`, `EditSetHandler` | `ProgressionEngine` |

### Class diagram
Source: [`diagrams/pattern-chain-of-responsibility.puml`](diagrams/pattern-chain-of-responsibility.puml) ·
PNG: `diagrams/png/pattern-chain-of-responsibility.png`

### Code
- [`SetValidationHandler`](../backend/src/main/java/com/fitsync/training/domain/SetValidationHandler.java),
  [`SetValidationChain`](../backend/src/main/java/com/fitsync/training/domain/SetValidationChain.java)
- [`ProgressionRule`](../backend/src/main/java/com/fitsync/training/domain/ProgressionRule.java),
  [`ProgressionChain`](../backend/src/main/java/com/fitsync/training/domain/ProgressionChain.java),
  [`ProgressionEngine`](../backend/src/main/java/com/fitsync/training/domain/ProgressionEngine.java)

### Tests
- [`SetValidationRulesTest`](../backend/src/test/java/com/fitsync/training/domain/SetValidationRulesTest.java),
  [`SetValidationChainTest`](../backend/src/test/java/com/fitsync/training/domain/SetValidationChainTest.java):
  each rule alone, and the chain reports the first error in order.
- [`ProgressionRulesTest`](../backend/src/test/java/com/fitsync/training/domain/ProgressionRulesTest.java): each
  rule alone with hand-built histories, e.g. **3 stalled sessions → deload** (the specification's example).
- [`ProgressionChainTest`](../backend/src/test/java/com/fitsync/training/domain/ProgressionChainTest.java):
  **when two rules could apply, the earlier one wins** (deload before too hard, too hard before increase).

---

## 15. Template Method

**Category:** behavioral · **Module:** `reporting` · **Requirements:** FR-27 (weekly and monthly report for the
client; per-client report for the coach), FR-28 (CSV export)

### Problem
There are three reports: the client's **week** (one row per day), the client's **month** (one row per calendar
week), and the **coach's report** about one client (a week or a month). They are made the same way: check who may see
it, find the period, read workouts, weigh-ins and food for it, split it into rows, add it up, explain it. They differ
in a few steps: the period, the rows and their labels, the title, **who may see it** (the client, or only their
active coach), and **what the notes talk about**. Writing three separate classes would copy the skeleton three
times, and one copy could forget the access check.

### Why Template Method
**Template Method** writes the skeleton once in a base class and lets subclasses fill in only the steps that vary.
`ReportGenerator.generate(request)` is the template method and is `final`:
1. `checkAccess(request)`: **hook**; by default only the client themselves (a client cannot read another's report
   by changing the id, NFR-02);
2. `period(date)`: primitive;
3. read the client's data, **once per module** for the whole period (fixed, private);
4. `rows(period)` and `rowLabel(row)`: primitives; the sums of each row are fixed (`ClientHistory`);
5. the summary: fixed;
6. `notes(history)`: **hook**; none by default.

`WeeklyReport` and `MonthlyReport` fill in the period, rows and title, and add notes about the days (days trained,
biggest day) or the month (weight trend, strongest week). `CoachClientReport` changes **both hooks**: only the
client's active coach may see it (anybody else gets "not found"), and its notes are about adherence (workouts a
week, days with food logged, days on the calorie target). The CSV export (FR-28) asks for the same report and only
writes it differently, so the file and the screen always agree.

**Rejected alternatives:**
- *Three independent classes:* the skeleton copied three times; a fix (or the access check) in one is easily missed
  in the others.
- *One class with `if (kind == …)` in every step:* each new report touches every step.
- *Strategy objects for each step:* more flexible than needed; the steps always change together for a given report,
  which is what a subclass expresses. (Strategy is used where steps vary independently, pattern 10.)

### Participants

| GoF role | FitSync class |
|---|---|
| AbstractClass | `ReportGenerator` (`generate` is the `final` template method) |
| ConcreteClass | `WeeklyReport`, `MonthlyReport`, `CoachClientReport` (a week or a month) |
| Primitive operations | `kind`, `period`, `rows`, `rowLabel`, `title` |
| Hooks | `checkAccess` (default: only the client), `notes` (default: none) |
| Client | `GetReportHandler` (and `ExportReportHandler`, behind `GET /api/v1/reports/weekly`, `/monthly`, `/export`) |

### Class diagram
Source: [`diagrams/pattern-template-method.puml`](diagrams/pattern-template-method.puml) · PNG:
`diagrams/png/pattern-template-method.png`

### Code
- [`ReportGenerator`](../backend/src/main/java/com/fitsync/reporting/domain/ReportGenerator.java),
  [`WeeklyReport`](../backend/src/main/java/com/fitsync/reporting/domain/WeeklyReport.java),
  [`MonthlyReport`](../backend/src/main/java/com/fitsync/reporting/domain/MonthlyReport.java),
  [`CoachClientReport`](../backend/src/main/java/com/fitsync/reporting/domain/CoachClientReport.java),
  [`ClientHistory`](../backend/src/main/java/com/fitsync/reporting/domain/ClientHistory.java),
  [`ReportPeriod`](../backend/src/main/java/com/fitsync/reporting/domain/ReportPeriod.java)
- [`GetReportHandler`](../backend/src/main/java/com/fitsync/reporting/application/GetReportHandler.java),
  [`ExportReportHandler`](../backend/src/main/java/com/fitsync/reporting/application/ExportReportHandler.java),
  [`ReportCsv`](../backend/src/main/java/com/fitsync/reporting/application/ReportCsv.java)

### Tests
- [`ReportGeneratorTest`](../backend/src/test/java/com/fitsync/reporting/domain/ReportGeneratorTest.java): **the steps run in the same order every
  time** (a recording subclass); **a refused report stops at the first step and reads nothing**; `generate` is
  `final`; by default only the client sees their report.
- [`ReportsTest`](../backend/src/test/java/com/fitsync/reporting/domain/ReportsTest.java): the three reports over the same data: same sums, different
  rows, titles, access and notes.
- [`ReportPeriodTest`](../backend/src/test/java/com/fitsync/reporting/domain/ReportPeriodTest.java),
  [`ClientHistoryTest`](../backend/src/test/java/com/fitsync/reporting/domain/ClientHistoryTest.java),
  [`ReportHandlersTest`](../backend/src/test/java/com/fitsync/reporting/application/ReportHandlersTest.java) (the right report per viewer; the CSV).
- [`ReportingApiTest`](../backend/src/test/java/com/fitsync/reporting/web/ReportingApiTest.java): end to end; a coach reads only their own clients'
  reports; the CSV downloads; PDF is refused (Phase 2).
