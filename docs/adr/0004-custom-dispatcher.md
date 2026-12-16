# ADR-0004: Custom command and event dispatcher instead of using Spring events directly

- **Status:** Accepted
- **Date:** 2026-12-01

## Context
Modules must communicate without depending on each other's internals (specification, section 4), and use cases
need a single entry point from the web layer. The domain and application layers must not depend on Spring
(specification, section 6, rules 1 and 2), and the Observer pattern must be visible and testable in our own code
(specification, section 8, pattern 11). The project rules also exclude a mediator framework.

## Decision
Define framework-free interfaces in `sharedkernel` (`DomainEvent`, `DomainEventDispatcher`, `DomainEventHandler`,
`Command`, `CommandHandler`, `CommandDispatcher`) and implement them in `sharedkernel.infrastructure`, using
Spring's event bus only as the transport for events.

Events that other modules may react to are records in the publishing module's `contracts` package.
Because the application layer may depend only on its own domain and `sharedkernel`, a module that reacts to
another module's event does so in its `infrastructure` layer: a `DomainEventHandler` there (an adapter on the
driving side) translates the event into a command of its own module.

## Alternatives considered
| Option | Pros | Cons | Why rejected |
|---|---|---|---|
| Direct calls between modules | Simplest; easy to follow | Couples modules, creates cycles, breaks `ApplicationModules.verify()` | Violates the module boundaries |
| Spring `ApplicationEventPublisher` and `@EventListener` in the modules | No custom code; transactional listeners for free | Spring in domain and application; the Observer pattern is hidden inside the framework | Violates rules 1 and 2; pattern not demonstrable |
| A mediator library (e.g. a MediatR-style port for Java) | Ready-made command dispatch | Extra dependency; hides the patterns; excluded by the project rules | Excluded |
| Custom interfaces + Spring as transport (chosen) | Framework-free modules; Observer visible; can later use transactional delivery and the Spring Modulith event publication registry without changing modules | About 100 lines of our own code to maintain and test | — |

## Consequences
- Modules depend only on `sharedkernel` interfaces; the Spring-based classes are internal to `sharedkernel`.
- An ArchUnit rule (`LayerRulesTests.sharedKernelIsFrameworkFree`) keeps the `sharedkernel` base package framework-free.
- Each command type has exactly one handler; a duplicate stops the application at startup.
- **Internal events** are delivered at once, in the publisher's transaction: a module's own changes are saved together
  or not at all, and an exception reaches the publisher.
- **Public events** (records in `contracts`, marked `PublicEvent`) are delivered after that transaction commits, in the
  same thread, each observer in a transaction of its own (since 2026-12-16). A failed save never triggers a
  reaction in another module, and a module that fails to react is logged and never undoes the publisher's work.
  `LayerRulesTests.eventsInContractsArePublic` keeps every event in `contracts` a `PublicEvent`. The change stayed
  inside `sharedkernel`: no publisher or observer was rewritten.
- The price: between modules the data is consistent a moment later, not atomically. A public event whose observer fails,
  or that is waiting when the application stops, is not delivered again. The Spring Modulith event publication
  registry would add that behind the same interfaces. An observer also needs a second database connection while
  the publisher's is being released.
- Application-layer handlers carry no Spring annotations, so each module registers its handlers as beans
  from its `infrastructure` layer.
