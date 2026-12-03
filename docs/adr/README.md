# Architecture Decision Records

Each significant architectural decision is recorded as a short, immutable document.
To add a new one, copy `0000-template.md` to the next free number.
Numbers below are reserved; link each one here once its file is written.
A decision that changes is never edited: write a new ADR and mark the old one as superseded.

| ADR | Decision | Status |
|---|---|---|
| [0001](0001-modular-monolith.md) | Modular monolith instead of microservices | Accepted |
| [0002](0002-hexagonal-modules.md) | Hexagonal architecture (ports and adapters) per module | Accepted |
| [0003](0003-postgresql-schema-per-module.md) | PostgreSQL with one schema per module | Accepted |
| [0004](0004-custom-dispatcher.md) | Custom command and event dispatcher instead of using Spring events directly | Accepted |
| [0005](0005-java-spring-instead-of-dotnet.md) | Java and Spring Boot instead of C# and .NET | Accepted |
| [0006](0006-pwa-instead-of-native.md) | Progressive Web App instead of a native mobile app | Accepted |
