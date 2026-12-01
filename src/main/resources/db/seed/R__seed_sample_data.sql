INSERT INTO time_deposits (id, plan_type, days, balance)
VALUES (1, 'basic', 30, 1000.00),   -- day 30: no interest yet
       (2, 'basic', 31, 1000.00),   -- day 31: first earning day for basic
       (3, 'premium', 45, 1000.00), -- day 45: premium still earns nothing
       (4, 'premium', 46, 1000.00), -- day 46: first earning day for premium
       (5, 'student', 365, 1000.00), -- day 365: last earning day for student
       (6, 'student', 366, 1000.00), -- day 366: student stops earning
       (7, 'gold', 100, 1000.00),   -- unknown plan: 0% interest, no withdrawals
       (8, 'basic', 31, 18.00)      -- legacy Double rounding: 18.01, not 18.02
ON CONFLICT (id) DO NOTHING;

INSERT INTO withdrawals (id, time_deposit_id, amount, date)
VALUES (1, 2, 100.00, '2026-10-15'),
       (2, 2, 50.00, '2026-11-02'),
       (3, 4, 250.00, '2026-11-20')
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('time_deposits', 'id'), (SELECT max(id) FROM time_deposits));
SELECT setval(pg_get_serial_sequence('withdrawals', 'id'), (SELECT max(id) FROM withdrawals));
