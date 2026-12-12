-- Additive Phase 6 savings goals. Existing financial data is untouched.
CREATE TABLE IF NOT EXISTS public.savings_goals (
    goal_id VARCHAR(36) NOT NULL PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    name VARCHAR(120) NOT NULL,
    target_amount NUMERIC(18, 2) NOT NULL,
    saved_amount NUMERIC(18, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL,
    target_date DATE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_savings_goals_target_positive CHECK (target_amount > 0),
    CONSTRAINT chk_savings_goals_saved_nonnegative CHECK (saved_amount >= 0),
    CONSTRAINT chk_savings_goals_currency CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),
    CONSTRAINT fk_savings_goals_user FOREIGN KEY (user_id)
        REFERENCES public.users (user_id) ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_savings_goals_user_currency_date
    ON public.savings_goals (user_id, currency, target_date);
