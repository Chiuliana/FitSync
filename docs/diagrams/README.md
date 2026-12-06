# Diagrams

Every FitSync diagram, rendered. Each image links to its PlantUML source.

## Contents

- [Architecture](#architecture)
- [Use cases](#use-cases)
- [Domain models](#domain-models)
- [Design patterns](#design-patterns)
- [Behaviour](#behaviour)

## Architecture

### Components: system overview

![components](png/components.png)

<sub>Source: [`components.puml`](components.puml)</sub>

### Components: module dependencies (contracts and events)

![components-dependencies](png/components-dependencies.png)

<sub>Source: [`components-dependencies.puml`](components-dependencies.puml)</sub>

### Deployment: the Docker containers started by `docker compose up` (NFR-09)

![deployment](png/deployment.png)

<sub>Source: [`deployment.puml`](deployment.puml)</sub>

## Use cases

### Use cases: overview (who uses which module)

![use-cases-overview](png/use-cases-overview.png)

<sub>Source: [`use-cases-overview.puml`](use-cases-overview.puml)</sub>

### Use cases: Identity & Access (FR-01 – FR-03, FR-29, FR-30)

![use-cases-identity](png/use-cases-identity.png)

<sub>Source: [`use-cases-identity.puml`](use-cases-identity.puml)</sub>

### Use cases: Training (FR-04, FR-05, FR-07 – FR-09)

![use-cases-training](png/use-cases-training.png)

<sub>Source: [`use-cases-training.puml`](use-cases-training.puml)</sub>

### Use cases: Nutrition and Body Metrics (FR-10 – FR-15)

![use-cases-nutrition-metrics](png/use-cases-nutrition-metrics.png)

<sub>Source: [`use-cases-nutrition-metrics.puml`](use-cases-nutrition-metrics.puml)</sub>

### Use cases: Coaching (FR-16 – FR-18)

![use-cases-coaching](png/use-cases-coaching.png)

<sub>Source: [`use-cases-coaching.puml`](use-cases-coaching.puml)</sub>

### Use cases: Social (FR-19 – FR-22)

![use-cases-social](png/use-cases-social.png)

<sub>Source: [`use-cases-social.puml`](use-cases-social.puml)</sub>

### Use cases: Reporting and Notification (FR-24 – FR-28)

![use-cases-reporting-notification](png/use-cases-reporting-notification.png)

<sub>Source: [`use-cases-reporting-notification.puml`](use-cases-reporting-notification.puml)</sub>

## Domain models

### Domain model of the Training module (training.domain)

![domain-training](png/domain-training.png)

<sub>Source: [`domain-training.puml`](domain-training.puml)</sub>

### Domain model of the Nutrition module (nutrition.domain)

![domain-nutrition](png/domain-nutrition.png)

<sub>Source: [`domain-nutrition.puml`](domain-nutrition.puml)</sub>

### Domain model of the Social module (social.domain)

![domain-social](png/domain-social.png)

<sub>Source: [`domain-social.puml`](domain-social.puml)</sub>

## Design patterns

### Pattern 1 – Builder (training.domain: workouts; coaching.domain: plan templates)

![pattern-builder](png/pattern-builder.png)

<sub>Source: [`pattern-builder.puml`](pattern-builder.puml)</sub>

### Pattern 2 – Prototype (coaching.domain): a personalised copy of a plan for each client (FR-17)

![pattern-prototype](png/pattern-prototype.png)

<sub>Source: [`pattern-prototype.puml`](pattern-prototype.puml)</sub>

### Pattern 3 – Factory Method (notification): each channel makes its own sender (FR-24, FR-25)

![pattern-factory-method](png/pattern-factory-method.png)

<sub>Source: [`pattern-factory-method.puml`](pattern-factory-method.puml)</sub>

### Pattern 4 – Abstract Factory (nutrition + training): one goal, one family, in two halves (FR-09, FR-12)

![pattern-abstract-factory](png/pattern-abstract-factory.png)

<sub>Source: [`pattern-abstract-factory.puml`](pattern-abstract-factory.puml)</sub>

### Pattern 5 – Composite (nutrition.domain): recipes made of foods and sub-recipes (FR-11)

![pattern-composite](png/pattern-composite.png)

<sub>Source: [`pattern-composite.puml`](pattern-composite.puml)</sub>

### Pattern 6 – Proxy, protection (social): a client's progress shown only as their privacy settings allow (FR-20, NFR-02)

![pattern-proxy](png/pattern-proxy.png)

<sub>Source: [`pattern-proxy.puml`](pattern-proxy.puml)</sub>

### Pattern 7 – Adapter (nutrition): Open Food Facts behind the FoodCatalog port (FR-10)

![pattern-adapter](png/pattern-adapter.png)

<sub>Source: [`pattern-adapter.puml`](pattern-adapter.puml)</sub>

### Pattern 8 – Facade (reporting): the dashboard from four modules in one call (FR-26)

![pattern-facade](png/pattern-facade.png)

<sub>Source: [`pattern-facade.puml`](pattern-facade.puml)</sub>

### Pattern 9 – Decorator (notification): logging, retries, a rate limit and "after commit" wrapped around the email sender (FR-24)

![pattern-decorator](png/pattern-decorator.png)

<sub>Source: [`pattern-decorator.puml`](pattern-decorator.puml)</sub>

### Pattern 10 – Strategy: progression strategies (training, FR-09) and BMR formulas (nutrition, FR-12)

![pattern-strategy](png/pattern-strategy.png)

<sub>Source: [`pattern-strategy.puml`](pattern-strategy.puml)</sub>

### Pattern 11 – Observer (sharedkernel + training)

![pattern-observer](png/pattern-observer.png)

<sub>Source: [`pattern-observer.puml`](pattern-observer.puml)</sub>

### Pattern 12 – State (social.domain): a challenge has different rules at each stage (FR-22)

![pattern-state](png/pattern-state.png)

<sub>Source: [`pattern-state.puml`](pattern-state.puml)</sub>

### Pattern 13 – Command (training.domain): undo / redo of set logging (FR-07)

![pattern-command](png/pattern-command.png)

<sub>Source: [`pattern-command.puml`](pattern-command.puml)</sub>

### Pattern 14 – Chain of Responsibility (training.domain): two chains

![pattern-chain-of-responsibility](png/pattern-chain-of-responsibility.png)

<sub>Source: [`pattern-chain-of-responsibility.puml`](pattern-chain-of-responsibility.puml)</sub>

### Pattern 15 – Template Method (reporting): weekly, monthly and coach reports on one skeleton (FR-27)

![pattern-template-method](png/pattern-template-method.png)

<sub>Source: [`pattern-template-method.puml`](pattern-template-method.puml)</sub>

## Behaviour

### Workout completion → progression → notification (FR-07, FR-09, FR-24, FR-25)

![seq-workout-notification](png/seq-workout-notification.png)

<sub>Source: [`seq-workout-notification.puml`](seq-workout-notification.puml)</sub>

### Viewing a friend's progress through the Proxy (FR-20, NFR-02)

![seq-friend-progress](png/seq-friend-progress.png)

<sub>Source: [`seq-friend-progress.puml`](seq-friend-progress.puml)</sub>

### Challenge life cycle (FR-22) – complements the State pattern class diagram

![state-challenge](png/state-challenge.png)

<sub>Source: [`state-challenge.puml`](state-challenge.puml)</sub>
