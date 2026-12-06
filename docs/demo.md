# Demo walk-through

A guided tour of FitSync using the demo data. Start the system with `docker compose up --build`, open
http://localhost:3000 and sign in with the accounts below (password `demo-2026`, see
[Demo accounts](../README.md#demo-accounts)). Use a phone-sized browser window for clients and a laptop-sized one for
the coach and the administrator.

**Client: Ana** (`ana@fitsync.test`, phone-sized window)
1. **Today:** the week strip, Maria's plan day with its first suggestion, calories and macros against the target,
   water, weight. **Start workout**: one exercise at a time, the next set prefilled from the suggestion; log sets,
   try **Undo** / **Redo**, change a logged set, open the **rest timer**, then **Complete workout**: totals, new
   records and the next targets chosen by the progression engine.
2. **Train:** the plan week by week; the **exercise library** → an exercise → its **history** (record, chart,
   strategy).
3. **Eat:** the day's meals and water (**+250 ml**); **Add food** → search "oat" → pick a portion → add; open
   **My recipes**, or build a new **recipe** with a sub-recipe (the Composite pattern).
4. **Weight card** → **Body metrics** → **Log weight**.
5. **Social:** compare four weeks with Dan, **View profile** (only what Dan shares with friends: the Proxy),
   answer Radu's request, open the active challenge (the workout just completed counts) or join Dan's open one.
6. **Me:** profile and goal, the weekly and monthly **reports** (open one, Export CSV), **Privacy** (set Workouts to
   Private, then open Ana's profile from Dan's account: the Proxy hides them), **Notifications**.

**Coach: Maria** (`maria@fitsync.test`, laptop window)
7. **Clients:** Ana's new suggestions are in the queue: **Approve**, **Modify** or **Block**; invite a client by
   email; click a client's name for their **progress report**.
8. **Plan templates:** open the template, **Duplicate** it or build a new one; **Clone & assign** to Radu with
   "Adjust sets and reps for this client": the client gets an adjusted copy, the template stays as it is (the
   Prototype pattern).

**Back to Ana:** the next workout starts with the weights Maria approved.

**A new account:** **Create account** → the profile setup asks for body data, formula and goal, then Today.
