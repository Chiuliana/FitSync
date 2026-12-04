# ADR-0005: Java and Spring Boot instead of C# and .NET

- **Status:** Accepted
- **Date:** 2026-12-03 (decided in week 1, November 2026; recorded later)

## Context
Both Java with Spring Boot and C# with ASP.NET Core are mature, fast, statically typed platforms that could build
FitSync. The deciding needs are architectural: the modular monolith must have **module boundaries verified
automatically** ([ADR 0001](0001-modular-monolith.md)), the layers inside each module must be checked
([ADR 0002](0002-hexagonal-modules.md)), and the 15 patterns must be written in our own code, without a mediator
framework that hides Command and Observer (project rules; [ADR 0004](0004-custom-dispatcher.md)).

## Decision
Java 25 (LTS) with Spring Boot 4.1 and Spring Modulith 2.1, built with Maven (specification, section 5).

## Alternatives considered
| Option | Pros | Cons | Why rejected |
|---|---|---|---|
| C# / ASP.NET Core | Excellent tooling; one project per module/layer lets the **compiler** enforce dependencies; EF Core, MediatR, NetArchTest/ArchUnitNET | No equivalent of Spring Modulith (module model, `verify()`, generated module documentation); the usual mediator (MediatR) would hide Command and Observer behind a library | The verified-module story would have to be built by hand |
| Kotlin + Spring Boot | Same ecosystem, more concise | Language features (data classes, extension functions) partly hide the classic GoF structure that the report explains | Plain Java shows the patterns more directly |
| Java 25 + Spring Boot + Spring Modulith (chosen) | Spring Modulith checks module boundaries out of the box; ArchUnit for layers; Testcontainers; records and sealed interfaces make value objects and closed hierarchies (e.g. `LogCommand`, `Result`) concise | Boundaries are checked by tests rather than by the compiler; Spring's "magic" must be kept out of the domain | — |

## Consequences
- `ModularityTests` (Spring Modulith) and `LayerRulesTests` (ArchUnit) run in CI on every push (NFR-07).
- Modern Java features carry the domain: records for value objects and events, sealed interfaces with pattern
  matching for `Result` and `LogCommand`.
- The custom dispatcher in `sharedkernel` replaces a mediator library ([ADR 0004](0004-custom-dispatcher.md)).
- Because the compiler does not enforce the layers, every rule that matters must have an architecture test.
