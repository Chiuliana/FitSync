# Architecture Decision Records

Each significant architectural decision is recorded as a short, immutable document.
To add a new one, copy `0000-template.md` to the next free number.
Numbers below are reserved; link each one here once its file is written.
A decision that changes is never edited: write a new ADR and mark the old one as superseded.

| ADR | Decision | Status |
|---|---|---|
| 0001 | Modular monolith instead of microservices | Planned |
| 0002 | Hexagonal architecture (ports and adapters) per module | Planned |
| 0003 | PostgreSQL with one schema per module | Planned |
| [0004](0004-custom-dispatcher.md) | Custom command and event dispatcher instead of using Spring events directly | Accepted |
| 0005 | Java and Spring Boot instead of C# and .NET | Planned |
| 0006 | Progressive Web App instead of a native mobile app | Planned |
