-- Normalize legacy reminder keys to structured obligation IDs so later runs can
-- refresh changed due dates without creating a second active reminder.
-- Exact joins only: ambiguous or missing source rows are deliberately untouched.
WITH exact_matches AS (
    SELECT r.reminder_id, s.statement_id,
           COUNT(*) OVER (PARTITION BY r.reminder_id) AS reminder_matches,
           COUNT(*) OVER (PARTITION BY s.statement_id) AS statement_matches
    FROM public.financial_reminders r
    JOIN public.credit_card_statements s
      ON r.reference_id = s.card_id
     AND r.user_id = s.user_id
     AND r.due_date = s.due_date
    WHERE r.category = 'CREDIT_CARD'
      AND r.reference_type = 'CREDIT_CARD'
), safe_matches AS (
    SELECT reminder_id, statement_id FROM exact_matches
    WHERE reminder_matches = 1 AND statement_matches = 1
)
UPDATE public.financial_reminders r
SET reference_type = 'CREDIT_CARD_STATEMENT',
    reference_id = m.statement_id,
    unique_key = 'CREDIT_CARD:' || m.statement_id,
    updated_at = CURRENT_TIMESTAMP
FROM safe_matches m
WHERE r.category = 'CREDIT_CARD'
  AND r.reference_type = 'CREDIT_CARD'
  AND r.reminder_id = m.reminder_id
  AND NOT EXISTS (
      SELECT 1 FROM public.financial_reminders existing
      WHERE existing.user_id = r.user_id AND existing.reminder_id <> r.reminder_id
        AND existing.unique_key = 'CREDIT_CARD:' || m.statement_id
  );

WITH legacy_goals AS (
    SELECT reminder_id, user_id, reference_id,
           COUNT(*) OVER (PARTITION BY user_id, reference_id) AS matching_rows
    FROM public.financial_reminders
    WHERE category = 'SAVINGS_GOAL' AND reminder_type = 'SAVINGS_GOAL_TARGET_DATE'
)
UPDATE public.financial_reminders r
SET unique_key = 'SAVINGS_GOAL_TARGET_DATE:' || r.reference_id,
    updated_at = CURRENT_TIMESTAMP
FROM legacy_goals g
WHERE g.reminder_id = r.reminder_id AND g.matching_rows = 1
  AND NOT EXISTS (
      SELECT 1 FROM public.financial_reminders existing
      WHERE existing.user_id = r.user_id
        AND existing.unique_key = 'SAVINGS_GOAL_TARGET_DATE:' || r.reference_id
        AND existing.reminder_id <> r.reminder_id
  );

WITH legacy_goals AS (
    SELECT reminder_id, user_id, reference_id,
           COUNT(*) OVER (PARTITION BY user_id, reference_id) AS matching_rows
    FROM public.financial_reminders
    WHERE category = 'SAVINGS_GOAL' AND reminder_type = 'SAVINGS_GOAL_OFF_TRACK'
)
UPDATE public.financial_reminders r
SET unique_key = 'SAVINGS_GOAL_OFF_TRACK:' || r.reference_id,
    updated_at = CURRENT_TIMESTAMP
FROM legacy_goals g
WHERE g.reminder_id = r.reminder_id AND g.matching_rows = 1
  AND NOT EXISTS (
      SELECT 1 FROM public.financial_reminders existing
      WHERE existing.user_id = r.user_id
        AND existing.unique_key = 'SAVINGS_GOAL_OFF_TRACK:' || r.reference_id
        AND existing.reminder_id <> r.reminder_id
  );
