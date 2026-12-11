-- ==========================================
-- V3: Income & expense transaction management.
-- ------------------------------------------
-- Additive migration. Creates two new tables:
--   * transaction_categories — the catalogue of income/expense categories.
--                              Rows with user_id NULL are system-defined and
--                              shared by every user; rows with a user_id are
--                              custom categories owned by that user.
--   * transactions           — one income/expense record per user.
--
-- No existing table or record is created, dropped, truncated or modified.
-- Everything below is idempotent so it is safe on an existing database.
-- ==========================================

-- ==========================================
-- TRANSACTION CATEGORIES
-- ==========================================

CREATE TABLE IF NOT EXISTS public.transaction_categories (
    category_id VARCHAR(36) NOT NULL,
    -- NULL => system-defined category shared by all users.
    user_id VARCHAR(36),
    account_type VARCHAR(20) NOT NULL,
    category_name VARCHAR(80) NOT NULL,
    transaction_type VARCHAR(10) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT transaction_categories_pkey
        PRIMARY KEY (category_id),

    CONSTRAINT chk_transaction_categories_account_type
        CHECK (account_type IN ('PERSONAL', 'BUSINESS')),

    CONSTRAINT chk_transaction_categories_type
        CHECK (transaction_type IN ('INCOME', 'EXPENSE')),

    CONSTRAINT fk_transaction_categories_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

-- A user cannot define the same custom category twice for the same account
-- type and transaction type (case-insensitive on the name).
CREATE UNIQUE INDEX IF NOT EXISTS uq_transaction_categories_user
    ON public.transaction_categories (
        user_id,
        account_type,
        transaction_type,
        LOWER(category_name)
    )
    WHERE user_id IS NOT NULL;

-- System categories must also be unique per account type / type / name.
CREATE UNIQUE INDEX IF NOT EXISTS uq_transaction_categories_system
    ON public.transaction_categories (
        account_type,
        transaction_type,
        LOWER(category_name)
    )
    WHERE user_id IS NULL;

-- Category lookup by owner + account type (the common read path).
CREATE INDEX IF NOT EXISTS idx_transaction_categories_owner
    ON public.transaction_categories (user_id, account_type);


-- ==========================================
-- TRANSACTIONS
-- ==========================================

CREATE TABLE IF NOT EXISTS public.transactions (
    transaction_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    transaction_type VARCHAR(10) NOT NULL,

    amount NUMERIC(18, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',

    -- Optional link to the category catalogue. On category deletion the link is
    -- cleared but the historical name below is preserved on the transaction.
    category_id VARCHAR(36),
    -- Denormalised category name snapshot (always present).
    category VARCHAR(80) NOT NULL,

    description VARCHAR(255) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    transaction_date DATE NOT NULL,
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT transactions_pkey
        PRIMARY KEY (transaction_id),

    CONSTRAINT chk_transactions_type
        CHECK (transaction_type IN ('INCOME', 'EXPENSE')),

    CONSTRAINT chk_transactions_amount_positive
        CHECK (amount > 0),

    CONSTRAINT chk_transactions_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT chk_transactions_payment_method
        CHECK (payment_method IN (
            'UPI', 'CASH', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'OTHER'
        )),

    CONSTRAINT fk_transactions_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_transactions_category
        FOREIGN KEY (category_id)
        REFERENCES public.transaction_categories (category_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL
);

-- Primary listing / date-range filter: user + newest first.
CREATE INDEX IF NOT EXISTS idx_transactions_user_date
    ON public.transactions (user_id, transaction_date DESC, created_at DESC);

-- Type filter (income vs expense).
CREATE INDEX IF NOT EXISTS idx_transactions_user_type
    ON public.transactions (user_id, transaction_type);

-- Category filter.
CREATE INDEX IF NOT EXISTS idx_transactions_category
    ON public.transactions (category_id);

-- Currency-aware aggregation.
CREATE INDEX IF NOT EXISTS idx_transactions_user_currency
    ON public.transactions (user_id, currency);


-- ==========================================
-- SYSTEM CATEGORY SEED (shared, user_id IS NULL)
-- ------------------------------------------
-- Idempotent: only inserts a category when an identical system category does
-- not already exist, so re-running never duplicates or overwrites anything.
-- "Other" is seeded for both INCOME and EXPENSE so it is usable in either
-- direction. Credit-card bill settlement is intentionally NOT a category here
-- (only credit-card fees/interest are); settlement is handled by the later
-- credit-card module.
-- ==========================================

INSERT INTO public.transaction_categories
    (category_id, user_id, account_type, transaction_type, category_name)
SELECT gen_random_uuid(),
       NULL,
       seed.account_type,
       seed.transaction_type,
       seed.category_name
FROM (
    VALUES
        -- PERSONAL
        ('PERSONAL', 'INCOME',  'Salary'),
        ('PERSONAL', 'INCOME',  'Freelance'),
        ('PERSONAL', 'INCOME',  'Business income'),
        ('PERSONAL', 'INCOME',  'Other'),
        ('PERSONAL', 'EXPENSE', 'Food'),
        ('PERSONAL', 'EXPENSE', 'Food delivery'),
        ('PERSONAL', 'EXPENSE', 'Travel'),
        ('PERSONAL', 'EXPENSE', 'Petrol / Fuel'),
        ('PERSONAL', 'EXPENSE', 'Shopping'),
        ('PERSONAL', 'EXPENSE', 'Rent'),
        ('PERSONAL', 'EXPENSE', 'Utilities'),
        ('PERSONAL', 'EXPENSE', 'Loan / EMI'),
        ('PERSONAL', 'EXPENSE', 'Credit card fees and interest'),
        ('PERSONAL', 'EXPENSE', 'Other'),
        -- BUSINESS
        ('BUSINESS', 'INCOME',  'Sales income'),
        ('BUSINESS', 'INCOME',  'Service income'),
        ('BUSINESS', 'INCOME',  'Other'),
        ('BUSINESS', 'EXPENSE', 'Salaries'),
        ('BUSINESS', 'EXPENSE', 'Rent'),
        ('BUSINESS', 'EXPENSE', 'Marketing'),
        ('BUSINESS', 'EXPENSE', 'Inventory'),
        ('BUSINESS', 'EXPENSE', 'Software'),
        ('BUSINESS', 'EXPENSE', 'Suppliers'),
        ('BUSINESS', 'EXPENSE', 'Taxes'),
        ('BUSINESS', 'EXPENSE', 'Travel'),
        ('BUSINESS', 'EXPENSE', 'Utilities'),
        ('BUSINESS', 'EXPENSE', 'Other')
) AS seed (account_type, transaction_type, category_name)
WHERE NOT EXISTS (
    SELECT 1
    FROM public.transaction_categories existing
    WHERE existing.user_id IS NULL
      AND existing.account_type = seed.account_type
      AND existing.transaction_type = seed.transaction_type
      AND LOWER(existing.category_name) = LOWER(seed.category_name)
);
