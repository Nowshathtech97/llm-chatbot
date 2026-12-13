-- Additive WP4 reminder state and preferences. This migration is prepared for
-- review only; it must be applied through the project's approved migration flow.
ALTER TABLE public.financial_reminders
    ADD COLUMN IF NOT EXISTS read_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE public.financial_reminders
    DROP CONSTRAINT IF EXISTS chk_financial_reminders_category;
ALTER TABLE public.financial_reminders
    ADD CONSTRAINT chk_financial_reminders_category
    CHECK (category IN ('CREDIT_CARD', 'LOAN', 'INVOICE', 'BILL', 'INVESTMENT', 'SAVINGS_GOAL'));

CREATE TABLE IF NOT EXISTS public.reminder_preferences (
    user_id VARCHAR(36) NOT NULL PRIMARY KEY,
    credit_cards BOOLEAN NOT NULL DEFAULT TRUE,
    loans BOOLEAN NOT NULL DEFAULT TRUE,
    business BOOLEAN NOT NULL DEFAULT TRUE,
    savings_goals BOOLEAN NOT NULL DEFAULT TRUE,
    investments BOOLEAN NOT NULL DEFAULT TRUE,
    lead_time_days INTEGER NOT NULL DEFAULT 7 CHECK (lead_time_days BETWEEN 0 AND 90),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reminder_preferences_user FOREIGN KEY (user_id)
        REFERENCES public.users (user_id) ON UPDATE NO ACTION ON DELETE CASCADE
);
