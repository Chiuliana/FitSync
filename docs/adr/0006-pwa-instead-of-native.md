# ADR-0006: Progressive Web App instead of a native mobile app

- **Status:** Accepted
- **Date:** 2026-12-03 (decided in week 1, November 2026; recorded later)

## Context
Clients log sets on a phone at the gym, between sets, so logging must be mobile-first and take at most three taps
(NFR-05). Coaches mostly work on a desktop: plan templates, client progress, approving suggestions. The demo is shown
on both a phone and a desktop (specification, section 14). There is one developer and a fixed schedule; the
frontend is built in weeks 5 and 8.

## Decision
One React + TypeScript frontend (Vite), mobile-first, delivered as a **Progressive Web App**: installable on the
phone's home screen in Phase 1 (vite-plugin-pwa); offline logging with IndexedDB and sync on reconnect is Phase 2
(NFR-06).

## Alternatives considered
| Option | Pros | Cons | Why rejected |
|---|---|---|---|
| Native apps (Kotlin for Android, Swift for iOS) | Best performance and device access | Two codebases plus a web app for coaches; app store publishing | Three frontends for one developer |
| Cross-platform mobile (React Native, Flutter) | One mobile codebase | Still a separate web app for coaches; app store builds and signing | Two frontends instead of one |
| Plain responsive web app (no PWA) | Simplest | No home-screen icon or full-screen mode; no path to offline logging | Feels less like an app at the gym |
| PWA (chosen) | One codebase for phone and desktop; installable; no app store; offline possible later | Limited device access (no background sync guarantees on iOS); offline logging is extra work | — |

## Consequences
- Every screen is designed for a phone first and widened for desktop (coach views).
- The API stays the single backend for all clients; the frontend uses TanStack Query for server state.
- Offline logging (NFR-06) and its sync conflicts are deferred to Phase 2; Phase 1 needs a connection at the gym.
