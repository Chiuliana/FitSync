# Requirements

Functional requirements (FR) and non-functional requirements (NFR) of FitSync.
IDs are stable: they are used in tests, commit messages and the report.

**Priority (MoSCoW):** Must = required for the core flow or hosts a design pattern;
Should = important but the system works without it; Could = only if time allows.

## Functional requirements

### Identity & Access
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-01 | Register, log in with JWT and refresh the session with a refresh token | All | Must | |
| FR-02 | Three roles (Client, Coach, Admin) with distinct permissions | All | Must | |
| FR-03 | Profile: age, sex, height, activity level, goal (cut, bulk, maintain) | All | Must | |

### Training
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-04 | Exercise catalogue: muscle group, equipment, type (compound or isolation), minimum weight step | All | Must | |
| FR-05 | Workout session: exercises, sets, reps, weight, RPE, notes | Client | Must | Builder, Chain of Responsibility (set validation) |
| FR-06 | Machine photos attached to an exercise or a session (machine settings, seat position) | Client | Should | |
| FR-07 | Undo/redo for the latest logging actions | Client | Must | Command |
| FR-08 | Per-exercise history and automatic personal record detection (max weight, estimated 1RM, volume) | Client | Must | Observer |
| FR-09 | Progression suggestion: after each session, propose weight and reps for the next workout | Client | Must | Strategy, Chain of Responsibility, Observer, Abstract Factory |

### Nutrition
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-10 | Log meals from the food database (local + external API) or manual entry | Client | Must | Adapter |
| FR-11 | Recipes made of foods and sub-recipes, with automatically calculated macros | Client | Must | Composite |
| FR-12 | Calorie and macro target calculated from the chosen formula and goal | Client | Must | Strategy, Abstract Factory |
| FR-13 | Water logging with a daily target | Client | Should | |

### Body Metrics
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-14 | Log body weight and measurements (waist, arm, chest, etc.) | Client | Must | |
| FR-15 | Progress charts and 7-day moving average of body weight | Client | Should | |

### Coaching
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-16 | Coach creates plan templates (weeks → days → exercises → target sets) | Coach | Must | Builder |
| FR-17 | Assign a cloned and personalised copy of a plan to each client | Coach | Must | Prototype |
| FR-18 | Coach views client progress, comments on sessions and approves, edits or blocks progression suggestions | Coach | Must | |

### Social
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-19 | Friend requests (send, accept, reject, block) | Client | Must | |
| FR-20 | Separate visibility per data type (weight, photos, workouts, nutrition): Private, Coach, Friends, Public | Client | Must | Proxy |
| FR-21 | Compare with friends on permitted metrics (weekly volume, records, consistency) | Client | Should | Proxy |
| FR-22 | Challenges (e.g. "12 workouts in 30 days") with invitations, leaderboard and automatic closing | Client | Must | State |

### Media
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-23 | Photo upload (resizing, thumbnails), local or cloud storage | Client | Should | Adapter |

### Notification
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-24 | In-app and email notifications: new plan, personal record, progression suggestion, challenge invitation, challenge finished | All | Must | Factory Method, Decorator, Observer |
| FR-25 | Notification preferences per type and channel | All | Should | |

### Reporting
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-26 | Daily dashboard (calories, water, workout, weight) on a single screen | Client | Must | Facade |
| FR-27 | Weekly and monthly report for the client; per-client report for the coach | Client, Coach | Must | Template Method |
| FR-28 | CSV and PDF export | Client, Coach | Should | |

### Administration
| ID | Requirement | Actor | Priority | Patterns |
|---|---|---|---|---|
| FR-29 | Manage users and roles; manage the exercise and food catalogues | Admin | Should | |
| FR-30 | Export and delete personal data on request (GDPR) | All | Should | |

## Non-functional requirements

| ID | Category | Requirement | Verification |
|---|---|---|---|
| NFR-01 | Security | Passwords hashed with BCrypt; JWT expires after 15 min, plus refresh token; HTTPS | Integration test on protected endpoints |
| NFR-02 | Security | Resource-level authorisation: nobody sees another user's data without permission | Tests on the privacy proxy |
| NFR-03 | Privacy | GDPR compliance: data export and deletion | Dedicated endpoint + test |
| NFR-04 | Performance | Logging a set < 300 ms; dashboard < 500 ms | Measurements in logs |
| NFR-05 | Usability | Mobile-first; logging a set takes at most 3 taps | Demo on a phone |
| NFR-06 | Availability | Offline logging in the PWA, sync on reconnect | Demo in airplane mode |
| NFR-07 | Maintainability | Decoupled modules; domain has no Spring or JPA dependencies | Spring Modulith `verify()` + ArchUnit in CI |
| NFR-08 | Testability | ≥ 70% coverage on the domain and application layers | JaCoCo report in CI |
| NFR-09 | Portability | Full startup with `docker compose up` | README |
| NFR-10 | Observability | Structured JSON logs (SLF4J + Logback), health checks | `/actuator/health` endpoint |
| NFR-11 | Documentation | API documented automatically (springdoc-openapi) | Swagger UI page |

## Traceability

Filled in during implementation: each requirement links to its main classes and the tests that prove it.

| ID | Main classes | Tests |
|---|---|---|
| FR-09 | | |
