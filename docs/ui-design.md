# FitSync – UI Design

Nov 11, 2026 · Design canvas: an interactive prototype with one artboard per screen

> **Status, 4 December 2026.** Every backend feature has its screen, built from the canvas (decision of
> 4 December 2026). Where the backend has nothing for a part of an artboard, the screen leaves it out or shows a
> placeholder; section 8 lists what was adapted. The colour `pulse` (#58F670) is **not used** in the app: lime and
> chalk take its places.

This document records the agreed UI design for FitSync. The canvas is the source of truth for visuals; this doc is the reference for building the React + TypeScript PWA (Tailwind; no component or chart library) and for the report and presentation. All UI copy is in English.

## 1. Design principles

- **Dark, focused, mobile-first.** Client screens are designed for 390×844 phones and one-handed use at the gym (NFR-05: log a set in ≤ 3 taps).
- **Greens only.** No orange anywhere. Lime is the primary accent, green marks active training and records, olive marks deload/hold states. Red is used only for destructive actions (delete account, suspend, block).
- **Pill shapes and large rounded cards** (radius 20–36 px), big tap targets (≥ 44 px), large numbers for weight/reps.
- **Illustration first, photo optional.** Every exercise and food has a default line-art illustration; users can add their own photos (machine settings, food), which then appear alongside or instead of it.
- **Visual inspiration:** the attached fitness app reference (dark ground, lime accent, option rows, weight picker with neighbouring values, vertical progress bars).

## 2. Design tokens

### Colors

| Token | Hex | Use |
| --- | --- | --- |
| `ground` | `#0F1012` | App background |
| `surface` | `#1B1C1F` | Cards, inputs, tab bar |
| `surface-2` | `#17181B` / `#1E1F23` | Nested cards, table rows, sidebar `#141517` |
| `line` | `#2A2B30` | Borders, inactive chips, chart tracks |
| `chalk` | `#FCFCFC` | Primary text, secondary buttons (dark text on it) |
| `muted` | `#A3A39B` | Secondary text (≥ 4.5:1 on ground) |
| `lime` (primary) | `#B2EE37` | Primary buttons, active tab, selection, suggestions "Increase" |
| ~~`pulse`~~ | ~~`#58F670`~~ | Not used in the app (decision of 4 Dec 2026): what the canvas shows in it is lime, or chalk where a second colour is needed |
| `moss` | `#1F3311` / `#22301A` | Tinted surfaces, illustration tiles, gradients (`#2A4A0E`) |
| `olive-text` | `#C6E07A` | Deload / hold chip text, secondary accent text |
| `danger` | `#FF4D6D` / `#FF6B85` | Destructive actions only |

Chip backgrounds: lime tint `rgba(178,238,55,0.10–0.14)`. Text on lime/chalk is always `#0F1012`.

### Typography

- Headings and big numbers: **Inter Tight** 600–800, tight letter-spacing (−0.02 to −0.04 em).
- Body and UI: **Inter** 400–700.
- Scale: Display 40–92 (timer, weight), Title 24–36, Body 14–16, Caption 11–13. Uppercase section labels at 12 px, letter-spacing 0.08 em.

### Shape and spacing

- Radius: chips 13–18, inputs/buttons 24–29 (fully round), cards 20–28, hero cards/sheets 32–36.
- Heights: chips 26–36, buttons 48–58, set rows 44, tab bar 68.
- Mobile padding 16–24 px, gaps 8–14 px. Desktop: sidebar ≈ 220 px + fluid content with `max-width` sections.

### Tailwind theme sketch

```ts
// tailwind.config.ts (excerpt)
theme: {
  extend: {
    colors: {
      ground: '#0F1012', surface: '#1B1C1F', line: '#2A2B30',
      chalk: '#FCFCFC', muted: '#A3A39B',
      lime: '#B2EE37', moss: '#22301A', olive: '#C6E07A',
      danger: '#FF4D6D',
    },
    fontFamily: { display: ['"Inter Tight"', 'Inter', 'sans-serif'], sans: ['Inter', 'system-ui', 'sans-serif'] },
    borderRadius: { pill: '9999px', card: '28px', sheet: '36px' },
  },
}
```

## 3. Core components

| Component | Description | Where |
| --- | --- | --- |
| Bottom tab bar | Floating pill, 5 tabs (Today, Train, Eat, Social, Me); active tab is a lime pill with label | All main client screens |
| Option row | 64–72 px pill with icon circle, title/subtitle, chevron; selected = lime border or fill | Onboarding goal, formula, register role |
| Set row | Set number, weight pill, reps pill, RPE, green check | Active workout |
| Value picker | − / value / + with neighbouring values faded above/below | Active workout (weight, reps) |
| Stepper card | Large number with − / + (44–56 px buttons) | Profile setup, food grams, log weight, challenge goal |
| Segmented control | Pill track with white active segment | Tabs, durations, privacy levels, strategies |
| Status chips | Increase (lime), Hold (grey), Deload (olive), New PR (lime), visibility | Suggestions, records, privacy |
| Illustration tile | Moss radial gradient + line-art SVG; optional "My photo" badge | Exercise/food lists, detail screens, rest timer |
| Ring timer | 300 px progress ring with large countdown | Rest timer |
| Desktop sidebar | Logo, role badge, nav items (active = lime pill) | Coach and admin pages |

## 4. Screen inventory and requirement coverage

### Client · Access & Today (mobile)

| Screen (canvas file) | Purpose | Requirements |
| --- | --- | --- |
| Sign in (`Login`) | Email/password, keep signed in, link to register | FR-01, FR-02 |
| Create account (`Register`) | Role Client/Coach, credentials, health-data consent | FR-01, FR-02, FR-30 |
| Onboarding · Body data (`ProfileSetup`) | Sex, age, height, weight; BMR by Mifflin–St Jeor / Harris–Benedict / Katch–McArdle | FR-03, FR-12 (Strategy) |
| Onboarding · Goal (`Onboarding`) | Cut / bulk / maintain + activity level; goal picks calorie target and default progression | FR-03, FR-12 (Abstract Factory) |
| Today (`Dashboard`) | Weekly goal, today's workout card with suggestion, calories ring, macros, water, 7-day weight | FR-26 (Facade) |
| Notifications (`Notifications`) | PR, progression suggestion, challenge invite, new plan | FR-24 |

### Client · Training & progression (mobile)

| Screen | Purpose | Requirements |
| --- | --- | --- |
| Workouts · Plan (`Workouts`) | Assigned plan, week selector, day cards | FR-16, FR-17 |
| Exercise library (`ExerciseLibrary`) | Search, muscle filter, illustrated cards, "My photo" badge | FR-04 |
| Exercise detail (`ExerciseDetail`) | Default illustration ↔ "My machine" photos + Add photo, machine settings, cues | FR-04, FR-06, FR-23 |
| Active workout (`ActiveWorkout`) | Illustration header, prefilled suggestion, set rows, value pickers, RPE, undo/redo, offline queue indicator | FR-05, FR-07 (Command), FR-09, NFR-05, NFR-06 |
| Rest timer (`RestTimer`) | Full-screen ring countdown, pause, ±15 s, next set preview, skip | FR-05 |
| Workout complete (`WorkoutComplete`) | Summary, PRs, next-session suggestions (Increase / Hold / Deload), share toggle | FR-08, FR-09, FR-20 |
| Exercise history (`ExerciseHistory`) | Max weight, est. 1RM, volume PRs, chart, strategy selector | FR-08, FR-09 (Strategy) |

### Client · Nutrition & body (mobile)

| Screen | Purpose | Requirements |
| --- | --- | --- |
| Nutrition · Day (`Nutrition`) | Calorie target card, macros, water +250 ml, meals | FR-10, FR-12, FR-13 |
| Add food (`FoodSearch`) | Search local + Open Food Facts, thumbnails, quick-add sheet | FR-10 (Adapter) |
| Food detail (`FoodDetail`) | Default illustration ↔ your photo, grams stepper, macros, meal type | FR-10, FR-23 |
| Recipe builder (`RecipeBuilder`) | Foods + nested sub-recipe, macros computed recursively | FR-11 (Composite) |
| Body metrics (`BodyMetrics`) | 7-day average, daily dots + moving average chart, measurements | FR-14, FR-15 |
| Log body data (`LogBodyMetrics`) | Weight stepper, measurements, progress photo, visibility note | FR-14, FR-23, FR-20 |

### Client · Social & account (mobile)

| Screen | Purpose | Requirements |
| --- | --- | --- |
| Friends · Compare (`Social`) | Pick friend + metric (volume / PRs / consistency), 6-week bars, locked state when data is private | FR-19, FR-21 (Proxy) |
| Friend profile (`FriendProfile`) | Shared items vs "Not shared" placeholders | FR-20, FR-21 (Proxy) |
| Challenge (`Challenge`) | State stepper Draft → Inviting → Active → Finished, progress grid, leaderboard | FR-22 (State) |
| Create challenge (`CreateChallenge`) | Type, goal, duration, invite friends | FR-22 |
| Privacy (`Privacy`) | Per data type: Private / Coach / Friends / Public, live preview | FR-20 |
| Profile (`Profile`) | Profile data, reports + CSV/PDF, notification preferences, export/delete data | FR-25, FR-27, FR-28, FR-30 |
| Weekly report (`WeeklyReport`) | Volume, adherence, nutrition, weight, PRs, export | FR-27, FR-28 (Template Method) |

### Coach (desktop, fluid pages)

| Screen | Purpose | Requirements |
| --- | --- | --- |
| Clients & suggestions (`CoachClients`) | KPIs, suggestion queue with Approve / Modify (inline editor) / Block, client table | FR-18 |
| Plan template builder (`PlanBuilder`) | Weeks → days → exercises with target sets/reps and strategy; clone & assign panel | FR-16, FR-17 (Builder, Prototype) |
| Client progress (`CoachClientReport`) | KPIs, 12-week volume, sessions with coach comments, export | FR-18, FR-27, FR-28 |

### Administrator (desktop, fluid pages)

| Screen | Purpose | Requirements |
| --- | --- | --- |
| Users & roles (`AdminUsers`) | Role filters, user table, change role, suspend | FR-02, FR-29 |
| Catalog (`AdminCatalog`) | Exercises / foods tabs with illustrations, edit panel (muscle, equipment, type, weight step), replace illustration / upload photo | FR-04, FR-29 |
| Moderation & GDPR (`AdminModeration`) | Reported content (keep / remove), GDPR export & delete requests | FR-29, FR-30 |

All 30 functional requirements have at least one screen. The style guide is the `Main` artboard.

## 5. Main flows (prototype links)

1. **Onboarding:** Sign in → Create account → Body data → Goal → Today.
2. **Training:** Today / Workouts → Active workout → Rest timer → Active workout → Workout complete → Today. Exercise library → Exercise detail → Start now.
3. **Nutrition:** Nutrition → Add food → Food detail → Nutrition; Add food → Recipe builder.
4. **Body:** Today → Body metrics → Log body data.
5. **Social:** Social → Friend profile / Create challenge → Challenge; Social → Privacy.
6. **Coach:** Clients → Client progress; Clients → Plan builder (clone & assign).
7. **Admin:** Users ↔ Catalog ↔ Moderation & GDPR.

## 6. Illustrations and photos

- 11 line-art SVG illustrations (lime figure `#B2EE37`, equipment `#D9D9D2`, motion arrows in lime, transparent background): bench press, squat, lat pulldown, lateral raise, leg press, deadlift; salmon, oats, yogurt, rice bowl, protein bar. They are uploaded as assets on the canvas; for the codebase, store them in `web/public/illustrations/` and reference them from `Exercise.illustrationKey` / `Food.illustrationKey`.
- Rule: show the default illustration until the user adds a photo; a "My photo" badge marks items with user photos. Machine photos attach to the exercise (and optionally a session) via the Media module (`PhotoUploaded`, FR-06, FR-23).
- Photo visibility follows the user's privacy setting for "Photos" (default Private).

## 7. Implementation notes

- **Data-model impact:** add `illustration_key` to `training.exercise` and `nutrition.food`; user photos stay in `media.photo` and are linked via `SessionExercise.PhotoId?` (already in the spec) and a new optional `ExercisePhoto(UserId, ExerciseId, PhotoId, Label)` / `FoodPhoto` link.
- **Offline (NFR-06):** the Active workout header shows "Offline · N sets queued"; queued `LogCommand`s sync on reconnect (Command pattern).
- **Rest timer** runs client-side; default rest per exercise comes from the plan template (e.g. 2:30 for compounds).
- **Privacy (Proxy):** UI never renders hidden data; the API returns explicit "not shared" markers that map to the dashed locked placeholders.
- **Accessibility:** real buttons/links/inputs, `aria-label` on icon buttons, text contrast ≥ 4.5:1, tap targets ≥ 44 px.
- **Charts:** small hand-written SVG charts (no chart library), lime (you / primary) vs grey (comparison), grid `#2A2B30`.

## 8. What was built, and what was adapted (4 December 2026)

Every client and coach artboard has its screen. The rules followed:

- **Only what the backend has.** A part of an artboard with no endpoint behind it is left out, or shown disabled with
  "later" when the user would look for it. Nothing is faked.
- **Photos are future work** (Media, FR-06, FR-23): exercises and foods show a default illustration; "Photos later"
  marks where a photo would go.
- **PDF export is future work** (FR-28): a disabled "PDF later" button next to Export CSV.
- **No `pulse` green:** lime, or chalk for a second series.

| Artboard | Adapted |
|---|---|
| Dashboard | The week strip shows the days trained (no weekly target in the API) |
| ExerciseDetail, ExerciseHistory | No estimated 1RM or volume records (Phase 2, FR-08), no cues or machine settings |
| ActiveWorkout | No offline queue indicator (NFR-06, Phase 2) |
| FoodSearch, FoodDetail | No barcode, "Recent" list or thumbnails; Open Food Facts results come through the backend's search |
| RecipeBuilder | No portions: the totals are for the whole recipe, and logging it takes the grams eaten |
| BodyMetrics, LogBodyMetrics | Weight only; measurements and progress photos are Phase 2 |
| Social, FriendProfile | The comparison has volume and workouts (no records or consistency); no "friends since", streak, remove or block |
| CreateChallenge | Workout challenges only (no volume or streak types) |
| Profile | Notification preferences (FR-25) and GDPR export / delete (FR-30) shown disabled |
| WeeklyReport | Days on target and the report's notes instead of the protein average, planned workouts and records |
| PlanBuilder | Templates are not edited once saved (Duplicate instead); per-client changes are sets and reps; no 1RMs, machine swap or approval switch |
| CoachClientReport | 8 weeks of volume; the report's rows and notes instead of session details; no coach comments (Phase 2) |
| AdminUsers, AdminCatalog | The admin frame (sidebar with the Admin badge) with a **read-only Catalog** over `GET /exercises`; Users & roles, Moderation and GDPR requests are in the sidebar marked "later". Editing users, roles and the catalogue is Phase 2 (FR-29) |
| AdminModeration | Not built: moderation and GDPR requests are future work (FR-29, FR-30) |

### Phase 2 additions (December 2026)
- **Dashboard:** every day of the week strip can be selected; the cards then show that day. The Water card has +250 ml.
- **Workouts:** a Workout history screen (`/train/history`) lists every completed workout; each opens its summary
  with the exercises, sets and the coach's comments.
- **ExerciseHistory:** the three tiles of the artboard (Max weight, Est. 1RM, Best volume) and the chart's three
  measures are now all real.
- **LogBodyMetrics / BodyMetrics:** measurements (waist, chest, arm, thigh) are logged and shown; photos stay Media.
- **Profile, CoachClients:** "End" coaching with a confirmation dialog, for the client and the coach (not on the canvas).
- **Profile:** notification switches per type and channel, Export my data, Delete account (password dialog).
- **FriendProfile / Social:** Block (confirmation dialog), the Blocked list on Privacy; the comparison's PRs and
  Consistency tabs.
- **CoachClientReport:** the Sessions card with comments.
- **AdminUsers / AdminCatalog:** built. Left out (no backend): "last active", "Invite user", exercise photos.
  Moderation stays future work.
