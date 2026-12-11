-- ==========================================
-- V2: Financial profile (account type onboarding + currency preferences).
-- ------------------------------------------
-- Additive migration. Creates one financial profile per user, holding the
-- PERSONAL / BUSINESS account type and the user's preferred currency.
-- The unique constraint on user_id enforces a single profile per user.
-- No existing table or record is modified.
-- ==========================================

CREATE TABLE IF NOT EXISTS public.financial_profiles (
    profile_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    default_currency VARCHAR(3) NOT NULL DEFAULT 'INR',

    -- Optional savings-planner targets (used by later phases).
    monthly_savings_target NUMERIC(18, 2),
    monthly_expense_budget NUMERIC(18, 2),
    emergency_fund_target NUMERIC(18, 2),

    created_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT financial_profiles_pkey
        PRIMARY KEY (profile_id),

    CONSTRAINT uq_financial_profiles_user
        UNIQUE (user_id),

    CONSTRAINT chk_financial_profiles_account_type
        CHECK (account_type IN ('PERSONAL', 'BUSINESS')),

    CONSTRAINT fk_financial_profiles_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE NO ACTION
);

-- Fast lookup by user (also covered by the unique constraint, kept explicit
-- for query-planning clarity on ownership checks).
CREATE INDEX IF NOT EXISTS idx_financial_profiles_user
    ON public.financial_profiles (user_id);
