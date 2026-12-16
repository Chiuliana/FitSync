-- FitSync demo data (week 9): five accounts and four weeks of their life, so every screen of the demo flow has
-- something to show right after `docker compose up`. Loaded once by DemoDataSeeder, only with the "demo" profile;
-- tests and production never see it.
--
-- Every date is counted back from the day the script runs (current_date), so the data always looks recent.
-- Ids are fixed or derived with md5(...) from a readable key, so the script is deterministic.
-- ${passwordHash} is replaced by DemoDataSeeder with a BCrypt hash of the demo password.
--
--   maria@fitsync.test  COACH   coaches Ana and Radu; has invited Dan
--   ana@fitsync.test    CLIENT  the demo's main client: plan, workouts, meals, weight, friends, challenges
--   dan@fitsync.test    CLIENT  Ana's friend: trains four times a week, shares his workouts with friends
--   radu@fitsync.test   CLIENT  Maria's second client, sent Ana a friend request
--   admin@fitsync.test  ADMIN   the administrator: users & roles, the exercise and food catalogues
--   lena@fitsync.test   CLIENT  a spam account: Ana blocked it and the administrator suspended it (it cannot sign in)

-- ---------------------------------------------------------------------------------------------------------------
-- Identity: accounts and profiles
-- ---------------------------------------------------------------------------------------------------------------
INSERT INTO identity.user_account (id, email, password_hash, role, registered_at) VALUES
    ('a0000000-0000-0000-0000-000000000001', 'maria@fitsync.test', '${passwordHash}', 'COACH',  now() - interval '60 days'),
    ('a0000000-0000-0000-0000-000000000002', 'ana@fitsync.test',   '${passwordHash}', 'CLIENT', now() - interval '45 days'),
    ('a0000000-0000-0000-0000-000000000003', 'dan@fitsync.test',   '${passwordHash}', 'CLIENT', now() - interval '44 days'),
    ('a0000000-0000-0000-0000-000000000004', 'radu@fitsync.test',  '${passwordHash}', 'CLIENT', now() - interval '20 days'),
    ('a0000000-0000-0000-0000-000000000005', 'admin@fitsync.test', '${passwordHash}', 'ADMIN',  now() - interval '90 days');

INSERT INTO identity.user_account (id, email, password_hash, role, registered_at, status) VALUES
    ('a0000000-0000-0000-0000-000000000006', 'lena@fitsync.test',  '${passwordHash}', 'CLIENT', now() - interval '6 days',
        'SUSPENDED');

INSERT INTO identity.profile (user_id, birth_date, sex, height_cm, activity_level, goal) VALUES
    ('a0000000-0000-0000-0000-000000000002', DATE '1996-05-14', 'FEMALE', 168, 'MODERATE', 'CUT'),
    ('a0000000-0000-0000-0000-000000000003', DATE '1993-09-02', 'MALE',   182, 'ACTIVE',   'BULK'),
    ('a0000000-0000-0000-0000-000000000004', DATE '1990-01-20', 'MALE',   176, 'LIGHT',    'MAINTAIN');

-- ---------------------------------------------------------------------------------------------------------------
-- Body metrics: Ana slowly loses weight (her goal is CUT), Dan slowly gains (BULK), Radu stays level.
-- Nobody has weighed in today, so the demo can log today's weight.
-- ---------------------------------------------------------------------------------------------------------------
INSERT INTO metrics.body_weight (id, owner_id, weigh_in_date, kg, logged_at)
SELECT md5('demo-weight-' || p.owner || '-' || d.n)::uuid, p.owner, current_date - d.n,
       round((p.today_kg + p.per_day_kg * d.n + p.wobble_kg * sin(d.n * 1.7))::numeric, 1),
       (current_date - d.n) + time '07:30'
FROM (VALUES ('a0000000-0000-0000-0000-000000000002'::uuid, 64.9,  0.045, 0.25, 1),
             ('a0000000-0000-0000-0000-000000000003'::uuid, 79.4, -0.030, 0.30, 2),
             ('a0000000-0000-0000-0000-000000000004'::uuid, 84.0,  0.000, 0.40, 3))
         AS p(owner, today_kg, per_day_kg, wobble_kg, every)
CROSS JOIN generate_series(1, 42) AS d(n)
WHERE d.n % p.every = 0 AND d.n % 5 <> 2;                     -- every day, 2nd or 3rd day, with a few gaps

-- Measurements once a week (Phase 2, FR-14): Ana's waist and thighs shrink a little, Dan's chest and arms grow.
INSERT INTO metrics.body_measurement (owner_id, measured_on, waist_cm, chest_cm, arm_cm, thigh_cm)
SELECT 'a0000000-0000-0000-0000-000000000002'::uuid, current_date - 7 * w.n - 1,
       72.0 + 0.6 * w.n, 88.0 + 0.2 * w.n, 27.5 + 0.1 * w.n, 55.0 + 0.4 * w.n
FROM generate_series(0, 3) AS w(n)
UNION ALL
SELECT 'a0000000-0000-0000-0000-000000000003'::uuid, current_date - 7 * w.n - 2,
       84.0, 104.0 - 0.5 * w.n, 37.0 - 0.2 * w.n, NULL
FROM generate_series(0, 3) AS w(n);

-- ---------------------------------------------------------------------------------------------------------------
-- Coaching: two templates of Maria's, a personalised copy of each assigned to Ana and Radu (Prototype), the links
-- ---------------------------------------------------------------------------------------------------------------
CREATE TEMP TABLE demo_template (id uuid, template text, name text, copied_from uuid, created_at timestamptz)
    ON COMMIT DROP;
INSERT INTO demo_template VALUES
    (md5('demo-template-strength')::uuid,      'strength', 'Strength basics · 3 days', NULL,
        now() - interval '50 days'),
    (md5('demo-template-machines')::uuid,      'machines', 'Machine starter · 2 days', NULL,
        now() - interval '46 days'),
    (md5('demo-template-strength-ana')::uuid,  'strength', 'Strength basics · 3 days',
        md5('demo-template-strength')::uuid, now() - interval '35 days'),
    (md5('demo-template-machines-radu')::uuid, 'machines', 'Machine starter · 2 days',
        md5('demo-template-machines')::uuid, now() - interval '14 days');

CREATE TEMP TABLE demo_plan (template text, day_pos int, day_name text, ex_pos int, exercise_id uuid, sets int,
                             min_reps int, max_reps int) ON COMMIT DROP;
INSERT INTO demo_plan VALUES
    ('strength', 0, 'Day A · Squat & bench',       0, 'e0000000-0000-0000-0000-000000000001', 3, 5, 8),
    ('strength', 0, 'Day A · Squat & bench',       1, 'e0000000-0000-0000-0000-000000000002', 3, 6, 8),
    ('strength', 0, 'Day A · Squat & bench',       2, 'e0000000-0000-0000-0000-000000000005', 3, 8, 10),
    ('strength', 1, 'Day B · Deadlift & press',    0, 'e0000000-0000-0000-0000-000000000003', 3, 5, 6),
    ('strength', 1, 'Day B · Deadlift & press',    1, 'e0000000-0000-0000-0000-000000000004', 3, 6, 8),
    ('strength', 1, 'Day B · Deadlift & press',    2, 'e0000000-0000-0000-0000-000000000015', 3, 10, 12),
    ('strength', 2, 'Day C · Squat & accessories', 0, 'e0000000-0000-0000-0000-000000000001', 3, 5, 8),
    ('strength', 2, 'Day C · Squat & accessories', 1, 'e0000000-0000-0000-0000-000000000008', 3, 8, 10),
    ('strength', 2, 'Day C · Squat & accessories', 2, 'e0000000-0000-0000-0000-000000000021', 3, 10, 12),
    ('machines', 0, 'Day 1 · Full body',           0, 'e0000000-0000-0000-0000-000000000016', 3, 10, 12),
    ('machines', 0, 'Day 1 · Full body',           1, 'e0000000-0000-0000-0000-000000000017', 3, 10, 12),
    ('machines', 0, 'Day 1 · Full body',           2, 'e0000000-0000-0000-0000-000000000015', 3, 10, 12),
    ('machines', 1, 'Day 2 · Full body',           0, 'e0000000-0000-0000-0000-000000000016', 3, 10, 12),
    ('machines', 1, 'Day 2 · Full body',           1, 'e0000000-0000-0000-0000-000000000017', 3, 10, 12),
    ('machines', 1, 'Day 2 · Full body',           2, 'e0000000-0000-0000-0000-000000000015', 3, 10, 12);

INSERT INTO coaching.plan_template (id, owner_id, name, created_at, copied_from)
SELECT id, 'a0000000-0000-0000-0000-000000000001', name, created_at, copied_from
FROM demo_template ORDER BY copied_from NULLS FIRST;

INSERT INTO coaching.plan_week (id, template_id, position)
SELECT md5('demo-week-' || t.id)::uuid, t.id, 0 FROM demo_template t;

INSERT INTO coaching.plan_day (id, week_id, position, name)
SELECT DISTINCT md5('demo-day-' || t.id || '-' || p.day_pos)::uuid, md5('demo-week-' || t.id)::uuid, p.day_pos,
       p.day_name
FROM demo_template t JOIN demo_plan p ON p.template = t.template;

INSERT INTO coaching.plan_exercise (id, day_id, position, exercise_id, sets, min_reps, max_reps)
SELECT md5('demo-plan-exercise-' || t.id || '-' || p.day_pos || '-' || p.ex_pos)::uuid,
       md5('demo-day-' || t.id || '-' || p.day_pos)::uuid, p.ex_pos, p.exercise_id, p.sets, p.min_reps, p.max_reps
FROM demo_template t JOIN demo_plan p ON p.template = t.template;

INSERT INTO coaching.coach_client (id, coach_id, client_id, status, invited_at, responded_at) VALUES
    (md5('demo-link-ana')::uuid,  'a0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000002',
        'ACTIVE',  now() - interval '40 days', now() - interval '39 days'),
    (md5('demo-link-radu')::uuid, 'a0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000004',
        'ACTIVE',  now() - interval '16 days', now() - interval '15 days'),
    (md5('demo-link-dan')::uuid,  'a0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000003',
        'PENDING', now() - interval '1 day',   NULL);

INSERT INTO coaching.plan_assignment (id, coach_id, client_id, template_copy_id, start_date, assigned_at, status) VALUES
    (md5('demo-assignment-ana')::uuid,  'a0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000002',
        md5('demo-template-strength-ana')::uuid,  current_date - 35, now() - interval '35 days', 'ACTIVE'),
    (md5('demo-assignment-radu')::uuid, 'a0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000004',
        md5('demo-template-machines-radu')::uuid, current_date - 14, now() - interval '14 days', 'ACTIVE');

-- ---------------------------------------------------------------------------------------------------------------
-- Training: what each client does on each weekday, the weight of the first week and how much it rises each week.
-- Ana follows her plan (Mon A, Wed B, Fri C), Dan an upper/lower split (Mon, Tue, Thu, Sat), Radu his machine plan
-- (Tue, Fri) for the last two weeks. Nobody has trained today, so the demo can complete today's workout.
-- ---------------------------------------------------------------------------------------------------------------
CREATE TEMP TABLE demo_program (client_id uuid, isodow int, position int, exercise_id uuid, start_kg numeric,
                                weekly_kg numeric, reps int) ON COMMIT DROP;
INSERT INTO demo_program VALUES
    ('a0000000-0000-0000-0000-000000000002', 1, 0, 'e0000000-0000-0000-0000-000000000001',  50.0, 2.5,  6),
    ('a0000000-0000-0000-0000-000000000002', 1, 1, 'e0000000-0000-0000-0000-000000000002',  32.5, 2.5,  8),
    ('a0000000-0000-0000-0000-000000000002', 1, 2, 'e0000000-0000-0000-0000-000000000005',  35.0, 2.5, 10),
    ('a0000000-0000-0000-0000-000000000002', 3, 0, 'e0000000-0000-0000-0000-000000000003',  65.0, 5.0,  5),
    ('a0000000-0000-0000-0000-000000000002', 3, 1, 'e0000000-0000-0000-0000-000000000004',  25.0, 0.0,  7),
    ('a0000000-0000-0000-0000-000000000002', 3, 2, 'e0000000-0000-0000-0000-000000000015',  35.0, 5.0, 12),
    ('a0000000-0000-0000-0000-000000000002', 5, 0, 'e0000000-0000-0000-0000-000000000001',  50.0, 2.5,  6),
    ('a0000000-0000-0000-0000-000000000002', 5, 1, 'e0000000-0000-0000-0000-000000000008',  10.0, 2.0, 10),
    ('a0000000-0000-0000-0000-000000000002', 5, 2, 'e0000000-0000-0000-0000-000000000021',  30.0, 2.5, 12),
    ('a0000000-0000-0000-0000-000000000003', 1, 0, 'e0000000-0000-0000-0000-000000000002',  80.0, 2.5,  6),
    ('a0000000-0000-0000-0000-000000000003', 1, 1, 'e0000000-0000-0000-0000-000000000005',  70.0, 2.5,  8),
    ('a0000000-0000-0000-0000-000000000003', 1, 2, 'e0000000-0000-0000-0000-000000000004',  50.0, 2.5,  6),
    ('a0000000-0000-0000-0000-000000000003', 2, 0, 'e0000000-0000-0000-0000-000000000001', 100.0, 5.0,  5),
    ('a0000000-0000-0000-0000-000000000003', 2, 1, 'e0000000-0000-0000-0000-000000000006',  90.0, 2.5,  8),
    ('a0000000-0000-0000-0000-000000000003', 2, 2, 'e0000000-0000-0000-0000-000000000016', 160.0, 10.0, 10),
    ('a0000000-0000-0000-0000-000000000003', 4, 0, 'e0000000-0000-0000-0000-000000000002',  80.0, 2.5,  6),
    ('a0000000-0000-0000-0000-000000000003', 4, 1, 'e0000000-0000-0000-0000-000000000005',  70.0, 2.5,  8),
    ('a0000000-0000-0000-0000-000000000003', 4, 2, 'e0000000-0000-0000-0000-000000000004',  50.0, 2.5,  6),
    ('a0000000-0000-0000-0000-000000000003', 6, 0, 'e0000000-0000-0000-0000-000000000001', 100.0, 5.0,  5),
    ('a0000000-0000-0000-0000-000000000003', 6, 1, 'e0000000-0000-0000-0000-000000000006',  90.0, 2.5,  8),
    ('a0000000-0000-0000-0000-000000000003', 6, 2, 'e0000000-0000-0000-0000-000000000016', 160.0, 10.0, 10),
    ('a0000000-0000-0000-0000-000000000004', 2, 0, 'e0000000-0000-0000-0000-000000000016', 120.0, 5.0, 12),
    ('a0000000-0000-0000-0000-000000000004', 2, 1, 'e0000000-0000-0000-0000-000000000017',  50.0, 5.0, 10),
    ('a0000000-0000-0000-0000-000000000004', 2, 2, 'e0000000-0000-0000-0000-000000000015',  55.0, 5.0, 10),
    ('a0000000-0000-0000-0000-000000000004', 5, 0, 'e0000000-0000-0000-0000-000000000016', 120.0, 5.0, 12),
    ('a0000000-0000-0000-0000-000000000004', 5, 1, 'e0000000-0000-0000-0000-000000000017',  50.0, 5.0, 10),
    ('a0000000-0000-0000-0000-000000000004', 5, 2, 'e0000000-0000-0000-0000-000000000015',  55.0, 5.0, 10);

-- One workout per client and training day over the last four weeks; week 0 is the oldest.
CREATE TEMP TABLE demo_session ON COMMIT DROP AS
SELECT DISTINCT md5('demo-session-' || p.client_id || '-' || d.n)::uuid AS id, p.client_id, d.n AS days_ago,
       p.isodow, (27 - d.n) / 7 AS week
FROM demo_program p
CROSS JOIN generate_series(1, 27) AS d(n)
WHERE extract(isodow FROM current_date - d.n) = p.isodow
  AND (p.client_id <> 'a0000000-0000-0000-0000-000000000004' OR d.n <= 14);

INSERT INTO training.workout_session (id, client_id, started_at, completed_at, notes)
SELECT id, client_id, (current_date - days_ago) + time '17:30', (current_date - days_ago) + time '18:35', NULL
FROM demo_session;

CREATE TEMP TABLE demo_work ON COMMIT DROP AS
SELECT s.id AS session_id, s.client_id, s.days_ago, md5('demo-session-exercise-' || s.id || '-' || p.position)::uuid
           AS session_exercise_id,
       p.position, p.exercise_id, p.reps, p.start_kg + p.weekly_kg * s.week AS kg
FROM demo_session s JOIN demo_program p ON p.client_id = s.client_id AND p.isodow = s.isodow;

INSERT INTO training.session_exercise (id, session_id, exercise_id, position)
SELECT session_exercise_id, session_id, exercise_id, position FROM demo_work;

-- One warm-up set at about half the weight, then three working sets that get harder (RPE 7.5, 8, 8.5).
INSERT INTO training.set_entry (id, session_exercise_id, position, reps, weight_kg, rpe, warmup)
SELECT md5('demo-set-' || w.session_exercise_id || '-' || k.n)::uuid, w.session_exercise_id, k.n,
       CASE WHEN k.n = 0 THEN 10 ELSE w.reps END,
       CASE WHEN k.n = 0 THEN round(w.kg / 2 / e.weight_step_kg) * e.weight_step_kg ELSE w.kg END,
       CASE WHEN k.n = 0 THEN NULL ELSE 7.0 + 0.5 * k.n END,
       k.n = 0
FROM demo_work w
JOIN training.exercise e ON e.id = w.exercise_id
CROSS JOIN generate_series(0, 3) AS k(n);

-- The maximum-weight record of each exercise: the heaviest working set, in the first workout that reached it.
INSERT INTO training.personal_record (client_id, exercise_id, kind, value_kg, session_id, achieved_at)
SELECT DISTINCT ON (w.client_id, w.exercise_id) w.client_id, w.exercise_id, 'MAX_WEIGHT', w.kg, w.session_id,
       ws.completed_at
FROM demo_work w JOIN training.workout_session ws ON ws.id = w.session_id
ORDER BY w.client_id, w.exercise_id, w.kg DESC, ws.completed_at;

-- The two other record kinds (Phase 2, FR-08), measured as RecordKind does: the estimated one-rep max of the best
-- working set (Epley: weight x (1 + reps / 30), rounded to 0.1 kg) and the volume of the best workout (the three
-- working sets: weight x reps), each in the first workout that reached it.
INSERT INTO training.personal_record (client_id, exercise_id, kind, value_kg, session_id, achieved_at)
SELECT DISTINCT ON (w.client_id, w.exercise_id) w.client_id, w.exercise_id, 'ESTIMATED_1RM',
       round(w.kg * (1 + w.reps / 30.0), 1), w.session_id, ws.completed_at
FROM demo_work w JOIN training.workout_session ws ON ws.id = w.session_id
ORDER BY w.client_id, w.exercise_id, w.kg * (1 + w.reps / 30.0) DESC, ws.completed_at;

INSERT INTO training.personal_record (client_id, exercise_id, kind, value_kg, session_id, achieved_at)
SELECT DISTINCT ON (w.client_id, w.exercise_id) w.client_id, w.exercise_id, 'VOLUME', 3 * w.kg * w.reps,
       w.session_id, ws.completed_at
FROM demo_work w JOIN training.workout_session ws ON ws.id = w.session_id
ORDER BY w.client_id, w.exercise_id, w.kg * w.reps DESC, ws.completed_at;

-- The latest suggestion of each exercise, computed from its last workout: one step more for the same reps.
INSERT INTO training.progression_suggestion (id, client_id, exercise_id, weight_kg, target_reps, reason, status,
                                             session_id, created_at)
SELECT DISTINCT ON (w.client_id, w.exercise_id) md5('demo-suggestion-' || w.client_id || '-' || w.exercise_id)::uuid,
       w.client_id, w.exercise_id, w.kg + e.weight_step_kg, w.reps, 'INCREASE', 'PROPOSED', w.session_id,
       ws.completed_at + interval '1 second'
FROM demo_work w
JOIN training.workout_session ws ON ws.id = w.session_id
JOIN training.exercise e ON e.id = w.exercise_id
ORDER BY w.client_id, w.exercise_id, ws.completed_at DESC;

-- Ana's overhead press stalled: hold the weight. Maria already approved Ana's squat and changed her row; the bench
-- press, deadlift and the rest wait in Maria's queue, and so do Radu's.
UPDATE training.progression_suggestion s SET reason = 'HOLD', weight_kg = s.weight_kg - e.weight_step_kg
FROM training.exercise e
WHERE e.id = s.exercise_id AND s.client_id = 'a0000000-0000-0000-0000-000000000002'
  AND s.exercise_id = 'e0000000-0000-0000-0000-000000000004';
UPDATE training.progression_suggestion SET status = 'APPROVED', reviewed_at = created_at + interval '3 hours'
WHERE client_id = 'a0000000-0000-0000-0000-000000000002' AND exercise_id = 'e0000000-0000-0000-0000-000000000001';
UPDATE training.progression_suggestion
SET status = 'MODIFIED', coach_weight_kg = weight_kg - 2.5, coach_target_reps = target_reps + 2,
    reviewed_at = created_at + interval '3 hours'
WHERE client_id = 'a0000000-0000-0000-0000-000000000002' AND exercise_id = 'e0000000-0000-0000-0000-000000000005';

-- ---------------------------------------------------------------------------------------------------------------
-- Nutrition: Ana's target (Mifflin-St Jeor, CUT) and Dan's (BULK), two weeks of Ana's meals and water, her recipes.
-- Today only breakfast, lunch and two glasses of water are logged, so the ring has room for the demo.
-- ---------------------------------------------------------------------------------------------------------------
INSERT INTO nutrition.daily_target (owner_id, formula, body_fat_percent, goal, weight_kg, bmr_kcal, tdee_kcal, kcal,
                                    protein_g, carbs_g, fat_g, water_ml, calculated_at) VALUES
    ('a0000000-0000-0000-0000-000000000002', 'MIFFLIN_ST_JEOR', NULL, 'CUT',  64.90, 1388, 2151, 1721, 130, 189, 48,
        2300, now() - interval '20 days'),
    ('a0000000-0000-0000-0000-000000000003', 'MIFFLIN_ST_JEOR', NULL, 'BULK', 78.80, 1765, 3045, 3350, 158, 470, 93,
        3200, now() - interval '30 days');

INSERT INTO nutrition.meal_entry (id, owner_id, log_date, meal_type, source, food_id, recipe_id, name, grams, kcal,
                                  protein_g, carbs_g, fat_g, logged_at)
SELECT md5('demo-meal-' || d.n || '-' || m.meal_type || '-' || m.food_id)::uuid,
       'a0000000-0000-0000-0000-000000000002', current_date - d.n, m.meal_type, 'FOOD', f.id, NULL, f.name, g.grams,
       round(f.kcal_per_100g * g.grams / 100, 2), round(f.protein_g_per_100g * g.grams / 100, 2),
       round(f.carbs_g_per_100g * g.grams / 100, 2), round(f.fat_g_per_100g * g.grams / 100, 2),
       (current_date - d.n) + m.eaten_at
FROM generate_series(0, 13) AS d(n)
CROSS JOIN (VALUES ('BREAKFAST', 'f0000000-0000-0000-0000-000000000019'::uuid,  60, time '08:00'),   -- oats
                   ('BREAKFAST', 'f0000000-0000-0000-0000-000000000012'::uuid, 150, time '08:00'),   -- Greek yogurt
                   ('BREAKFAST', 'f0000000-0000-0000-0000-000000000034'::uuid,  80, time '08:00'),   -- blueberries
                   ('LUNCH',     'f0000000-0000-0000-0000-000000000002'::uuid, 150, time '13:00'),   -- chicken
                   ('LUNCH',     'f0000000-0000-0000-0000-000000000021'::uuid, 180, time '13:00'),   -- rice
                   ('LUNCH',     'f0000000-0000-0000-0000-000000000035'::uuid, 100, time '13:00'),   -- broccoli
                   ('LUNCH',     'f0000000-0000-0000-0000-000000000045'::uuid,  10, time '13:00'),   -- olive oil
                   ('SNACK',     'f0000000-0000-0000-0000-000000000031'::uuid, 150, time '16:30'),   -- apple
                   ('SNACK',     'f0000000-0000-0000-0000-000000000047'::uuid,  20, time '16:30'),   -- almonds
                   ('DINNER',    'f0000000-0000-0000-0000-000000000006'::uuid, 150, time '19:30'),   -- salmon
                   ('DINNER',    'f0000000-0000-0000-0000-000000000028'::uuid, 250, time '19:30'),   -- sweet potato
                   ('DINNER',    'f0000000-0000-0000-0000-000000000036'::uuid,  60, time '19:30'))   -- spinach
         AS m(meal_type, food_id, grams, eaten_at)
JOIN nutrition.food f ON f.id = m.food_id
CROSS JOIN LATERAL (SELECT round((m.grams * (1 + 0.08 * sin(d.n + m.grams)))::numeric) AS grams) g
WHERE d.n > 0 OR m.meal_type IN ('BREAKFAST', 'LUNCH');

INSERT INTO nutrition.water_entry (id, owner_id, log_date, ml, logged_at)
SELECT md5('demo-water-' || d.n || '-' || w.at)::uuid, 'a0000000-0000-0000-0000-000000000002', current_date - d.n,
       w.ml, (current_date - d.n) + w.at
FROM generate_series(0, 13) AS d(n)
CROSS JOIN (VALUES (time '09:00', 500), (time '12:00', 500), (time '15:00', 500), (time '18:00', 500),
                   (time '20:30', 400)) AS w(at, ml)
WHERE (d.n > 0 AND (w.at < time '20:00' OR d.n % 2 = 0)) OR (d.n = 0 AND w.at <= time '12:00');

-- Two recipes, and a lunch box that contains one of them as a sub-recipe (Composite).
INSERT INTO nutrition.recipe (id, owner_id, name) VALUES
    ('b0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000002', 'Overnight oats'),
    ('b0000000-0000-0000-0000-000000000002', 'a0000000-0000-0000-0000-000000000002', 'Chicken rice bowl'),
    ('b0000000-0000-0000-0000-000000000003', 'a0000000-0000-0000-0000-000000000002', 'Meal-prep lunch box');
INSERT INTO nutrition.recipe_item (recipe_id, line_no, food_id, sub_recipe_id, grams) VALUES
    ('b0000000-0000-0000-0000-000000000001', 0, 'f0000000-0000-0000-0000-000000000019', NULL, 60),
    ('b0000000-0000-0000-0000-000000000001', 1, 'f0000000-0000-0000-0000-000000000014', NULL, 200),
    ('b0000000-0000-0000-0000-000000000001', 2, 'f0000000-0000-0000-0000-000000000034', NULL, 80),
    ('b0000000-0000-0000-0000-000000000001', 3, 'f0000000-0000-0000-0000-000000000051', NULL, 10),
    ('b0000000-0000-0000-0000-000000000002', 0, 'f0000000-0000-0000-0000-000000000002', NULL, 150),
    ('b0000000-0000-0000-0000-000000000002', 1, 'f0000000-0000-0000-0000-000000000021', NULL, 180),
    ('b0000000-0000-0000-0000-000000000002', 2, 'f0000000-0000-0000-0000-000000000035', NULL, 100),
    ('b0000000-0000-0000-0000-000000000002', 3, 'f0000000-0000-0000-0000-000000000045', NULL, 10),
    ('b0000000-0000-0000-0000-000000000003', 0, NULL, 'b0000000-0000-0000-0000-000000000002', 440),
    ('b0000000-0000-0000-0000-000000000003', 1, 'f0000000-0000-0000-0000-000000000038', NULL, 100);

-- ---------------------------------------------------------------------------------------------------------------
-- Social: Ana and Dan are friends, Radu asked Ana to be friends; privacy; a finished, an active and an open challenge
-- ---------------------------------------------------------------------------------------------------------------
INSERT INTO social.friendship (id, requester_id, addressee_id, status, requested_at, responded_at) VALUES
    (md5('demo-friendship-ana-dan')::uuid,  'a0000000-0000-0000-0000-000000000002',
        'a0000000-0000-0000-0000-000000000003', 'ACCEPTED', now() - interval '42 days', now() - interval '41 days'),
    (md5('demo-friendship-radu-ana')::uuid, 'a0000000-0000-0000-0000-000000000004',
        'a0000000-0000-0000-0000-000000000002', 'PENDING',  now() - interval '1 day',   NULL);

-- Ana shares her weight and nutrition with her coach and her workouts with friends; Dan shares both with friends.
-- Anything not listed is PRIVATE, the default.
INSERT INTO social.privacy_setting (user_id, data_type, visibility) VALUES
    ('a0000000-0000-0000-0000-000000000002', 'WEIGHT',    'COACH'),
    ('a0000000-0000-0000-0000-000000000002', 'NUTRITION', 'COACH'),
    ('a0000000-0000-0000-0000-000000000002', 'WORKOUTS',  'FRIENDS'),
    ('a0000000-0000-0000-0000-000000000003', 'WEIGHT',    'FRIENDS'),
    ('a0000000-0000-0000-0000-000000000003', 'WORKOUTS',  'FRIENDS');

INSERT INTO social.challenge (id, creator_id, type, target_workouts, days, start_date, status, created_at) VALUES
    (md5('demo-challenge-finished')::uuid, 'a0000000-0000-0000-0000-000000000003', 'WORKOUT_COUNT', 6, 14,
        current_date - 45, 'FINISHED', now() - interval '47 days'),
    (md5('demo-challenge-active')::uuid,   'a0000000-0000-0000-0000-000000000002', 'WORKOUT_COUNT', 12, 30,
        current_date - 10, 'ACTIVE',   now() - interval '12 days'),
    (md5('demo-challenge-open')::uuid,     'a0000000-0000-0000-0000-000000000003', 'WORKOUT_COUNT', 8, 14,
        current_date + 3,  'INVITING', now() - interval '1 day');

-- The active challenge counts the workouts done since it started, as Social does from Training's events.
INSERT INTO social.challenge_participant (challenge_id, position, user_id, status, workouts)
SELECT md5('demo-challenge-finished')::uuid, 0, 'a0000000-0000-0000-0000-000000000003'::uuid, 'JOINED', 6
UNION ALL SELECT md5('demo-challenge-finished')::uuid, 1, 'a0000000-0000-0000-0000-000000000002', 'JOINED', 5
UNION ALL SELECT md5('demo-challenge-active')::uuid, 0, 'a0000000-0000-0000-0000-000000000002', 'JOINED',
          (SELECT count(*)::int FROM demo_session
           WHERE client_id = 'a0000000-0000-0000-0000-000000000002' AND days_ago <= 10)
UNION ALL SELECT md5('demo-challenge-active')::uuid, 1, 'a0000000-0000-0000-0000-000000000003', 'JOINED',
          (SELECT count(*)::int FROM demo_session
           WHERE client_id = 'a0000000-0000-0000-0000-000000000003' AND days_ago <= 10)
UNION ALL SELECT md5('demo-challenge-open')::uuid, 0, 'a0000000-0000-0000-0000-000000000003', 'JOINED', 0
UNION ALL SELECT md5('demo-challenge-open')::uuid, 1, 'a0000000-0000-0000-0000-000000000002', 'INVITED', 0;

-- ---------------------------------------------------------------------------------------------------------------
-- Notification: what Ana's events would have produced (the same titles as NotificationListeners)
-- ---------------------------------------------------------------------------------------------------------------
INSERT INTO notification.notification (id, recipient_id, type, title, body, created_at, read_at,
                                       mentioned_user_id)
SELECT md5('demo-notification-plan')::uuid, 'a0000000-0000-0000-0000-000000000002'::uuid, 'NEW_PLAN',
       'New plan from your coach',
       'maria@fitsync.test assigned you a new plan, starting on ' || (current_date - 35) || '. Open FitSync to see it.',
       now() - interval '35 days', now() - interval '35 days' + interval '2 hours', 'a0000000-0000-0000-0000-000000000001'::uuid
UNION ALL
SELECT md5('demo-notification-finished')::uuid, 'a0000000-0000-0000-0000-000000000002', 'CHALLENGE_FINISHED',
       'Your challenge has finished',
       'Your challenge has ended. You did not reach the goal this time; maybe next one!',
       now() - interval '31 days', now() - interval '31 days' + interval '5 hours', NULL
UNION ALL
SELECT md5('demo-notification-record')::uuid, 'a0000000-0000-0000-0000-000000000002', 'PERSONAL_RECORD',
       'New personal record: Barbell Bench Press',
       'You lifted ' || r.value_kg || ' kg on Barbell Bench Press, beating your record of ' || (r.value_kg - 2.5)
           || ' kg. Well done!',
       r.achieved_at + interval '1 second', NULL, NULL
FROM training.personal_record r
WHERE r.client_id = 'a0000000-0000-0000-0000-000000000002'
  AND r.exercise_id = 'e0000000-0000-0000-0000-000000000002'
  AND r.kind = 'MAX_WEIGHT'
UNION ALL
SELECT md5('demo-notification-invitation')::uuid, 'a0000000-0000-0000-0000-000000000002', 'CHALLENGE_INVITATION',
       'Challenge invitation from dan@fitsync.test',
       'dan@fitsync.test invited you to a challenge: 8 workouts in 14 days, starting on ' || (current_date + 3)
           || '. Join it in FitSync.',
       now() - interval '1 day', NULL, 'a0000000-0000-0000-0000-000000000003';

-- Ana does not want progression suggestions by email (Phase 2, FR-25): only the switches that are off are stored.
INSERT INTO notification.notification_preference (user_id, type, channel) VALUES
    ('a0000000-0000-0000-0000-000000000002', 'PROGRESSION_SUGGESTION', 'EMAIL');

-- ---------------------------------------------------------------------------------------------------------------
-- Phase 2: Maria's comments on her clients' latest workouts (FR-18); Ana blocked the spam account (FR-19)
-- ---------------------------------------------------------------------------------------------------------------
INSERT INTO coaching.session_comment (id, coach_id, client_id, workout_id, text, created_at)
SELECT md5('demo-comment-' || s.id)::uuid, 'a0000000-0000-0000-0000-000000000001'::uuid, s.client_id, s.id,
       c.text, (current_date - s.days_ago) + time '20:15'
FROM (SELECT id, client_id, days_ago,
             row_number() OVER (PARTITION BY client_id ORDER BY days_ago) AS latest
      FROM demo_session
      WHERE client_id IN ('a0000000-0000-0000-0000-000000000002', 'a0000000-0000-0000-0000-000000000004')) s
JOIN (VALUES ('a0000000-0000-0000-0000-000000000002'::uuid, 1,
              'Great session! The last bench set looked solid, so we add 2.5 kg next time. Keep the elbows tucked.'),
             ('a0000000-0000-0000-0000-000000000002'::uuid, 2,
              'Overhead press stalled at RPE 8.5: same weight next week, and focus on a full lockout.'),
             ('a0000000-0000-0000-0000-000000000004'::uuid, 1,
              'Good start, Radu. Leg press depth was better today; rest a full two minutes between sets.'))
     AS c(client_id, latest, text) ON c.client_id = s.client_id AND c.latest = s.latest;

INSERT INTO social.user_block (blocker_id, blocked_id, blocked_at) VALUES
    ('a0000000-0000-0000-0000-000000000002', 'a0000000-0000-0000-0000-000000000006', now() - interval '5 days');
