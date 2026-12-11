-- ==========================================
-- V4: Indexes supporting the Phase 4 dashboards and analytics.
-- ------------------------------------------
-- Additive and idempotent: no table is created, altered, dropped or
-- truncated, and no existing row is touched.
--
-- Every dashboard aggregate filters by the owning user, a single currency and
-- a date range (monthly totals, category breakdown, period totals), so one
-- composite index covers all of them.
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_transactions_user_currency_date
    ON public.transactions (user_id, currency, transaction_date DESC);

COMMENT ON INDEX public.idx_transactions_user_currency_date IS
    'Phase 4 dashboard aggregates: user + currency + date range.';
