# Design pattern catalogue

The 15 GoF patterns implemented in FitSync (Singleton excluded), as listed in the specification, section 8.
Each entry follows the same structure: **problem → why this pattern (and the rejected alternative) → class diagram → code → test**.

| # | Pattern | Module | Status |
|---|---|---|---|
| 1 | [Builder](#1-builder) | Training, Coaching | **Implemented** (Training); Coaching planned (week 5) |
| 2 | Prototype | Coaching | Planned (week 5) |
| 3 | Factory Method | Notification | Planned (week 7) |
| 4 | Abstract Factory | Nutrition + Training | Planned (week 4) |
| 5 | Composite | Nutrition | Planned (week 4) |
| 6 | Proxy (protection) | Social | Planned (week 6) |
| 7 | Adapter | Nutrition | Planned (week 4) |
| 8 | Facade | Reporting | Planned (week 7) |
| 9 | Decorator | Notification | Planned (week 7) |
| 10 | [Strategy](#10-strategy) | Nutrition, Training | **Implemented** (Training); Nutrition planned (week 4) |
| 11 | [Observer](#11-observer) | sharedkernel | **Implemented** |
| 12 | State | Social | Planned (week 6) |
| 13 | [Command](#13-command) | Training | **Implemented** |
| 14 | [Chain of Responsibility](#14-chain-of-responsibility) | Training | **Implemented** |
| 15 | Template Method | Reporting | Planned (week 7) |

---

## 1. Builder

**Category:** creational · **Module:** `training.domain` · **Requirements:** FR-05 (workout logging), FR-07, FR-08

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

### Participants

| GoF role | FitSync class |
|---|---|
| Builder / ConcreteBuilder | `WorkoutSessionBuilder` (one concrete builder, so no separate interface) |
| Product | `WorkoutSession` (with its `SessionExercise`s and `SetEntry`s) |
| Director | `WorkoutSessionMapper.toDomain` (rebuilds a saved session), the tests and `TrainingFakes` |

### Class diagram
Source: [`diagrams/pattern-builder.puml`](diagrams/pattern-builder.puml) · PNG: `diagrams/png/pattern-builder.png`

### Code
- [`WorkoutSessionBuilder`](../backend/src/main/java/com/fitsync/training/domain/WorkoutSessionBuilder.java)
- [`WorkoutSession.builder`](../backend/src/main/java/com/fitsync/training/domain/WorkoutSession.java)
- [`WorkoutSessionMapper`](../backend/src/main/java/com/fitsync/training/infrastructure/WorkoutSessionMapper.java)

### Tests
- [`WorkoutSessionBuilderTest`](../backend/src/test/java/com/fitsync/training/domain/WorkoutSessionBuilderTest.java):
  required and optional parts, sets under the right exercise, invalid combinations refused at `build()`, a builder
  used only once.
- [`JpaWorkoutSessionRepositoryTest`](../backend/src/test/java/com/fitsync/training/infrastructure/JpaWorkoutSessionRepositoryTest.java):
  the mapper, as a director, rebuilds a saved session identical to the original.

---

## 10. Strategy

**Category:** behavioral · **Module:** `training.domain` · **Requirements:** FR-09 (progression suggestion)

### Problem
After a workout, the system proposes the weight and reps for the next one (specification, section 7). *How much*
heavier depends on the kind of exercise and lifter: a squat goes up 5 kg each time (linear), a cable fly first adds
reps from 8 to 12 and only then the smallest step (double progression), an advanced lifter adjusts the weight to keep
RPE at 8 (RPE-based). Writing all three in one method means a growing `if/switch` on the strategy name, which every
new strategy has to change, and which cannot be tested one strategy at a time.

### Why Strategy
`ProgressionStrategy` is an interface with two questions: *which rep range do you aim for?* (`repRange`) and *what is
the next target when the client has earned an increase?* (`increase`). Each way of progressing is one class. The
engine receives the strategy as an object and never asks which one it is.

The strategy works together with the rule chain (pattern 14): **the rules decide *whether* to go up, the strategy
decides *how much*.** `IncreaseRule` is the only rule that calls `strategy.increase(...)`; `TooHardRule` and
`HoldRule` only read the strategy's rep range.

Today `DefaultProgressionStrategy` picks the strategy from the exercise type (compound → linear, isolation → double),
as the table in section 7 says. In week 4 an Abstract Factory chosen by the client's goal (pattern 4) replaces it,
without touching any strategy or rule.

**Rejected alternatives:**
- *An enum `StrategyType` with a `switch` inside the engine:* every new strategy edits the engine (closed for
  extension), and the three calculations are tested only through the engine.
- *Inheritance (`LinearProgressionEngine extends ProgressionEngine`):* the strategy would be fixed when the engine is
  created, and a second axis of variation (the rules) would multiply the subclasses.

### Participants

| GoF role | FitSync class |
|---|---|
| Strategy | `ProgressionStrategy` |
| ConcreteStrategy | `LinearProgression`, `DoubleProgression`, `RpeBasedProgression` |
| Context | `ProgressionContext` (exercise + history + strategy), used by `IncreaseRule`, `TooHardRule`, `HoldRule` |
| Client (chooses the strategy) | `ProgressionSuggestionHandler`, via `DefaultProgressionStrategy` (Abstract Factory in week 4) |

### Class diagram
Source: [`diagrams/pattern-strategy.puml`](diagrams/pattern-strategy.puml) · PNG: `diagrams/png/pattern-strategy.png`

### Code
- [`ProgressionStrategy`](../backend/src/main/java/com/fitsync/training/domain/ProgressionStrategy.java)
- [`LinearProgression`](../backend/src/main/java/com/fitsync/training/domain/LinearProgression.java),
  [`DoubleProgression`](../backend/src/main/java/com/fitsync/training/domain/DoubleProgression.java),
  [`RpeBasedProgression`](../backend/src/main/java/com/fitsync/training/domain/RpeBasedProgression.java)
- [`DefaultProgressionStrategy`](../backend/src/main/java/com/fitsync/training/domain/DefaultProgressionStrategy.java)

### Tests
- [`ProgressionStrategiesTest`](../backend/src/test/java/com/fitsync/training/domain/ProgressionStrategiesTest.java):
  **the same history gives three different targets, depending only on the strategy object**; +2.5 kg upper body,
  +5 kg legs, rounding up to a machine's 5 kg step; double progression back to 8 reps; RPE-based at least one step.
- [`ProgressionEngineTest`](../backend/src/test/java/com/fitsync/training/domain/ProgressionEngineTest.java):
  a cable fly over six workouts, 8 → 9 → 10 → 11 → 12 → 12 reps, then +2.5 kg and back to 8.
- [`ProgressionSuggestionTest`](../backend/src/test/java/com/fitsync/training/domain/ProgressionSuggestionTest.java):
  compound exercises get linear progression, isolation exercises double progression.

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
added as one class and one bean. Observers run synchronously, inside the transaction of the completion, so the
workout, its records and its suggestions are saved together or not at all.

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
| State passed to observers | the `DomainEvent` record (`WorkoutCompleted`, `PersonalRecordAchieved`, `ProgressionSuggested`) |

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
  ignored, an observer of a supertype receives all subtypes. Plain Java, no Spring.
- [`DomainEventDispatcherIntegrationTest`](../backend/src/test/java/com/fitsync/sharedkernel/infrastructure/DomainEventDispatcherIntegrationTest.java):
  the full chain inside a Spring context, with observers discovered automatically.
- [`PersonalRecordDetectorTest`](../backend/src/test/java/com/fitsync/training/application/PersonalRecordDetectorTest.java),
  [`ProgressionSuggestionHandlerTest`](../backend/src/test/java/com/fitsync/training/application/ProgressionSuggestionHandlerTest.java):
  each concrete observer alone, with the event handed to it directly.
- [`ExerciseHistoryApiTest`](../backend/src/test/java/com/fitsync/training/web/ExerciseHistoryApiTest.java),
  [`SuggestionApiTest`](../backend/src/test/java/com/fitsync/training/web/SuggestionApiTest.java):
  completing a workout over HTTP reaches both observers through the real dispatcher.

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
  stacks, a new action clears redo, nothing to undo/redo.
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
   multiple of the exercise's step; a warm-up must be lighter than the heaviest working set. The client should see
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
