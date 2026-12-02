-- The Phase 1 exercise catalogue (FR-04, FR-29: seeded by Flyway, administered only in Phase 2).
-- Fixed, readable ids ("e" for exercise), so demo data and tests can refer to an exercise.
-- weight_step_kg = smallest possible increase: 2.5 kg for a barbell (2 × 1.25 kg plates), 2 kg or 1 kg for
-- dumbbells, one plate (5 kg) of a machine's weight stack, 2.5 kg for cables and for weight added to bodyweight moves.

INSERT INTO exercise (id, name, muscle_group, equipment, type, weight_step_kg) VALUES
    ('e0000000-0000-0000-0000-000000000001', 'Barbell Back Squat',     'QUADRICEPS', 'BARBELL',    'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000002', 'Barbell Bench Press',    'CHEST',      'BARBELL',    'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000003', 'Conventional Deadlift',  'HAMSTRINGS', 'BARBELL',    'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000004', 'Overhead Press',         'SHOULDERS',  'BARBELL',    'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000005', 'Barbell Row',            'BACK',       'BARBELL',    'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000006', 'Romanian Deadlift',      'HAMSTRINGS', 'BARBELL',    'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000007', 'Barbell Hip Thrust',     'GLUTES',     'BARBELL',    'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000008', 'Incline Dumbbell Press', 'CHEST',      'DUMBBELL',   'COMPOUND',  2.00),
    ('e0000000-0000-0000-0000-000000000009', 'Dumbbell Shoulder Press','SHOULDERS',  'DUMBBELL',   'COMPOUND',  2.00),
    ('e0000000-0000-0000-0000-000000000010', 'Bulgarian Split Squat',  'QUADRICEPS', 'DUMBBELL',   'COMPOUND',  2.00),
    ('e0000000-0000-0000-0000-000000000011', 'Dumbbell Lateral Raise', 'SHOULDERS',  'DUMBBELL',   'ISOLATION', 1.00),
    ('e0000000-0000-0000-0000-000000000012', 'Dumbbell Biceps Curl',   'BICEPS',     'DUMBBELL',   'ISOLATION', 1.00),
    ('e0000000-0000-0000-0000-000000000013', 'Pull-Up',                'BACK',       'BODYWEIGHT', 'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000014', 'Parallel Bar Dip',       'TRICEPS',    'BODYWEIGHT', 'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000015', 'Lat Pulldown',           'BACK',       'MACHINE',    'COMPOUND',  5.00),
    ('e0000000-0000-0000-0000-000000000016', 'Leg Press',              'QUADRICEPS', 'MACHINE',    'COMPOUND',  5.00),
    ('e0000000-0000-0000-0000-000000000017', 'Machine Chest Press',    'CHEST',      'MACHINE',    'COMPOUND',  5.00),
    ('e0000000-0000-0000-0000-000000000018', 'Leg Extension',          'QUADRICEPS', 'MACHINE',    'ISOLATION', 5.00),
    ('e0000000-0000-0000-0000-000000000019', 'Lying Leg Curl',         'HAMSTRINGS', 'MACHINE',    'ISOLATION', 5.00),
    ('e0000000-0000-0000-0000-000000000020', 'Standing Calf Raise',    'CALVES',     'MACHINE',    'ISOLATION', 5.00),
    ('e0000000-0000-0000-0000-000000000021', 'Seated Cable Row',       'BACK',       'CABLE',      'COMPOUND',  2.50),
    ('e0000000-0000-0000-0000-000000000022', 'Cable Fly',              'CHEST',      'CABLE',      'ISOLATION', 2.50),
    ('e0000000-0000-0000-0000-000000000023', 'Cable Triceps Pushdown', 'TRICEPS',    'CABLE',      'ISOLATION', 2.50),
    ('e0000000-0000-0000-0000-000000000024', 'Cable Crunch',           'CORE',       'CABLE',      'ISOLATION', 2.50);
