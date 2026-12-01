# Design pattern catalogue

The 15 GoF patterns implemented in FitSync (Singleton excluded), as listed in the specification, section 8.
Each entry follows the same structure: **problem → why this pattern (and the rejected alternative) → class diagram → code → test**.

| # | Pattern | Module | Status |
|---|---|---|---|
| 1 | Builder | Training, Coaching | Planned (week 3, 5) |
| 2 | Prototype | Coaching | Planned (week 5) |
| 3 | Factory Method | Notification | Planned (week 7) |
| 4 | Abstract Factory | Nutrition + Training | Planned (week 4) |
| 5 | Composite | Nutrition | Planned (week 4) |
| 6 | Proxy (protection) | Social | Planned (week 6) |
| 7 | Adapter | Nutrition | Planned (week 4) |
| 8 | Facade | Reporting | Planned (week 7) |
| 9 | Decorator | Notification | Planned (week 7) |
| 10 | Strategy | Nutrition, Training | Planned (week 3, 4) |
| 11 | [Observer](#11-observer) | sharedkernel | **Implemented** |
| 12 | State | Social | Planned (week 6) |
| 13 | Command | Training | Planned (week 3) |
| 14 | Chain of Responsibility | Training | Planned (week 3) |
| 15 | Template Method | Reporting | Planned (week 7) |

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
| ConcreteObserver | one handler per reaction, e.g. `ProgressionSuggestionHandler` (Training, week 3) |
| State passed to observers | the `DomainEvent` record (e.g. `WorkoutCompleted`) |

### Class diagram
Source: [`diagrams/pattern-observer.puml`](diagrams/pattern-observer.puml) · PNG: `diagrams/png/pattern-observer.png`

### Code
- [`DomainEventDispatcher`](../backend/src/main/java/com/fitsync/sharedkernel/DomainEventDispatcher.java)
- [`DomainEventHandler`](../backend/src/main/java/com/fitsync/sharedkernel/DomainEventHandler.java)
- [`SpringDomainEventDispatcher`](../backend/src/main/java/com/fitsync/sharedkernel/infrastructure/SpringDomainEventDispatcher.java)
- [`DomainEventRouter`](../backend/src/main/java/com/fitsync/sharedkernel/infrastructure/DomainEventRouter.java)

### Tests
- [`DomainEventRouterTest`](../backend/src/test/java/com/fitsync/sharedkernel/infrastructure/DomainEventRouterTest.java):
  every observer of a type receives the event, observers of other types do not, an event without observers is
  ignored, an observer of a supertype receives all subtypes. Plain Java, no Spring.
- [`DomainEventDispatcherIntegrationTest`](../backend/src/test/java/com/fitsync/sharedkernel/infrastructure/DomainEventDispatcherIntegrationTest.java):
  the full chain inside a Spring context, with observers discovered automatically.
