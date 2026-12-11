-- ==========================================
-- V5: Phase 5 financial modules.
-- ------------------------------------------
-- Additive migration. Creates the tables for the four Phase 5 modules:
--   A. Credit card management
--   B. Loans & EMI management
--   C. Investment portfolio management
--   D. Business sales, invoices and payables
-- plus a shared in-app reminders table.
--
-- Every table is owned by a user (user_id) and every money column is
-- NUMERIC(18,2). No existing table is dropped or truncated; the only change to
-- an existing table is a relaxed CHECK on transactions.amount so that a credit
-- card refund can be stored as a negative EXPENSE (which nets it against the
-- original purchase in expense reporting without inventing a new type).
-- Everything below is idempotent (IF NOT EXISTS / IF EXISTS) so it is safe to
-- run against a database that already contains Phase 1-4 data.
-- ==========================================

-- ==========================================
-- Relax transactions.amount so credit card refunds can be negative expenses.
-- A refund is still an EXPENSE row (negative), which nets against the original
-- purchase in SUM() based reporting. User-facing transaction APIs still reject
-- zero/negative amounts at validation time; only the credit-card module writes
-- a negative row.
-- ==========================================

ALTER TABLE public.transactions
    DROP CONSTRAINT IF EXISTS chk_transactions_amount_positive;

ALTER TABLE public.transactions
    DROP CONSTRAINT IF EXISTS chk_transactions_amount_nonzero;

ALTER TABLE public.transactions
    ADD CONSTRAINT chk_transactions_amount_nonzero
        CHECK (amount <> 0);


-- ==========================================
-- MODULE A — CREDIT CARDS
-- ==========================================

CREATE TABLE IF NOT EXISTS public.credit_cards (
    card_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    card_name VARCHAR(80) NOT NULL,
    bank_name VARCHAR(80) NOT NULL,
    nickname VARCHAR(80),
    -- Only the last four digits are ever stored. Full numbers / CVV / PIN are
    -- never persisted.
    last4 VARCHAR(4) NOT NULL,
    network VARCHAR(20) NOT NULL,

    credit_limit NUMERIC(18, 2) NOT NULL,
    billing_day INTEGER NOT NULL,
    payment_due_day INTEGER NOT NULL,
    min_due_percent NUMERIC(5, 2) NOT NULL DEFAULT 5.00,

    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT credit_cards_pkey PRIMARY KEY (card_id),

    CONSTRAINT chk_credit_cards_last4
        CHECK (last4 ~ '^[0-9]{4}$'),

    CONSTRAINT chk_credit_cards_network
        CHECK (network IN ('VISA', 'MASTERCARD', 'RUPAY', 'AMEX', 'OTHER')),

    CONSTRAINT chk_credit_cards_limit
        CHECK (credit_limit > 0),

    CONSTRAINT chk_credit_cards_billing_day
        CHECK (billing_day BETWEEN 1 AND 28),

    CONSTRAINT chk_credit_cards_due_day
        CHECK (payment_due_day BETWEEN 1 AND 28),

    CONSTRAINT chk_credit_cards_min_due
        CHECK (min_due_percent >= 0 AND min_due_percent <= 100),

    CONSTRAINT chk_credit_cards_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT chk_credit_cards_status
        CHECK (status IN ('ACTIVE', 'INACTIVE')),

    CONSTRAINT fk_credit_cards_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_credit_cards_user
    ON public.credit_cards (user_id, status);


CREATE TABLE IF NOT EXISTS public.credit_card_statements (
    statement_id VARCHAR(36) NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    statement_date DATE NOT NULL,
    due_date DATE NOT NULL,

    opening_balance NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_purchases NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_refunds NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_fees NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_payments NUMERIC(18, 2) NOT NULL DEFAULT 0,
    closing_balance NUMERIC(18, 2) NOT NULL DEFAULT 0,
    minimum_due NUMERIC(18, 2) NOT NULL DEFAULT 0,
    amount_paid NUMERIC(18, 2) NOT NULL DEFAULT 0,

    status VARCHAR(16) NOT NULL DEFAULT 'UNPAID',
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT credit_card_statements_pkey PRIMARY KEY (statement_id),

    CONSTRAINT chk_cc_statements_status
        CHECK (status IN ('UNPAID', 'PARTIALLY_PAID', 'FULLY_PAID', 'OVERDUE')),

    CONSTRAINT chk_cc_statements_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT fk_cc_statements_card
        FOREIGN KEY (card_id)
        REFERENCES public.credit_cards (card_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_cc_statements_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_cc_statements_card
    ON public.credit_card_statements (card_id, statement_date DESC);

CREATE INDEX IF NOT EXISTS idx_cc_statements_user_due
    ON public.credit_card_statements (user_id, due_date);


CREATE TABLE IF NOT EXISTS public.credit_card_transactions (
    cc_transaction_id VARCHAR(36) NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    transaction_type VARCHAR(12) NOT NULL,
    description VARCHAR(255) NOT NULL,
    amount NUMERIC(18, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    category VARCHAR(80),
    transaction_date DATE NOT NULL,
    notes TEXT,

    statement_id VARCHAR(36),
    -- Optional link to the income/expense ledger row this card event produced
    -- (a purchase / fee / interest = expense; a refund = negative expense).
    -- Bill payments and balance adjustments produce no ledger row.
    ledger_transaction_id VARCHAR(36),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT credit_card_transactions_pkey PRIMARY KEY (cc_transaction_id),

    CONSTRAINT chk_cc_transactions_type
        CHECK (transaction_type IN (
            'PURCHASE', 'REFUND', 'FEE', 'INTEREST', 'ADJUSTMENT', 'BILL_PAYMENT'
        )),

    CONSTRAINT chk_cc_transactions_amount
        CHECK (amount > 0),

    CONSTRAINT chk_cc_transactions_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT fk_cc_transactions_card
        FOREIGN KEY (card_id)
        REFERENCES public.credit_cards (card_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_cc_transactions_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_cc_transactions_statement
        FOREIGN KEY (statement_id)
        REFERENCES public.credit_card_statements (statement_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL,

    CONSTRAINT fk_cc_transactions_ledger
        FOREIGN KEY (ledger_transaction_id)
        REFERENCES public.transactions (transaction_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_cc_transactions_card_date
    ON public.credit_card_transactions (card_id, transaction_date DESC);

CREATE INDEX IF NOT EXISTS idx_cc_transactions_user
    ON public.credit_card_transactions (user_id, transaction_date DESC);


CREATE TABLE IF NOT EXISTS public.credit_card_payments (
    payment_id VARCHAR(36) NOT NULL,
    card_id VARCHAR(36) NOT NULL,
    statement_id VARCHAR(36),
    user_id VARCHAR(36) NOT NULL,

    amount NUMERIC(18, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    payment_date DATE NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    reference VARCHAR(120),
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT credit_card_payments_pkey PRIMARY KEY (payment_id),

    CONSTRAINT chk_cc_payments_amount
        CHECK (amount > 0),

    CONSTRAINT chk_cc_payments_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT chk_cc_payments_method
        CHECK (payment_method IN (
            'UPI', 'CASH', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'OTHER'
        )),

    CONSTRAINT fk_cc_payments_card
        FOREIGN KEY (card_id)
        REFERENCES public.credit_cards (card_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_cc_payments_statement
        FOREIGN KEY (statement_id)
        REFERENCES public.credit_card_statements (statement_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL,

    CONSTRAINT fk_cc_payments_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_cc_payments_card_date
    ON public.credit_card_payments (card_id, payment_date DESC);

CREATE INDEX IF NOT EXISTS idx_cc_payments_user
    ON public.credit_card_payments (user_id, payment_date DESC);


-- ==========================================
-- MODULE B — LOANS AND EMIs
-- ==========================================

CREATE TABLE IF NOT EXISTS public.loans (
    loan_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    loan_name VARCHAR(120) NOT NULL,
    lender VARCHAR(120) NOT NULL,
    loan_type VARCHAR(20) NOT NULL,

    principal_amount NUMERIC(18, 2) NOT NULL,
    -- Annual interest rate as a percentage (e.g. 8.500 for 8.5%).
    interest_rate NUMERIC(7, 4) NOT NULL,
    interest_type VARCHAR(20) NOT NULL DEFAULT 'REDUCING',

    start_date DATE NOT NULL,
    tenure_months INTEGER NOT NULL,
    emi_amount NUMERIC(18, 2) NOT NULL,
    emi_due_day INTEGER NOT NULL,

    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',

    outstanding_principal NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_principal_paid NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_interest_paid NUMERIC(18, 2) NOT NULL DEFAULT 0,

    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT loans_pkey PRIMARY KEY (loan_id),

    CONSTRAINT chk_loans_type
        CHECK (loan_type IN (
            'PERSONAL', 'HOME', 'VEHICLE', 'EDUCATION', 'BUSINESS', 'OTHER'
        )),

    CONSTRAINT chk_loans_interest_type
        CHECK (interest_type IN ('REDUCING', 'FLAT')),

    CONSTRAINT chk_loans_principal
        CHECK (principal_amount > 0),

    CONSTRAINT chk_loans_interest_rate
        CHECK (interest_rate >= 0),

    CONSTRAINT chk_loans_tenure
        CHECK (tenure_months > 0),

    CONSTRAINT chk_loans_emi
        CHECK (emi_amount > 0),

    CONSTRAINT chk_loans_due_day
        CHECK (emi_due_day BETWEEN 1 AND 28),

    CONSTRAINT chk_loans_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT chk_loans_status
        CHECK (status IN ('ACTIVE', 'CLOSED', 'FORECLOSED')),

    CONSTRAINT fk_loans_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_loans_user
    ON public.loans (user_id, status);


CREATE TABLE IF NOT EXISTS public.loan_installments (
    installment_id VARCHAR(36) NOT NULL,
    loan_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    installment_number INTEGER NOT NULL,
    due_date DATE NOT NULL,

    opening_principal NUMERIC(18, 2) NOT NULL,
    principal_component NUMERIC(18, 2) NOT NULL,
    interest_component NUMERIC(18, 2) NOT NULL,
    total_amount NUMERIC(18, 2) NOT NULL,
    closing_principal NUMERIC(18, 2) NOT NULL,

    amount_paid NUMERIC(18, 2) NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    paid_date DATE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT loan_installments_pkey PRIMARY KEY (installment_id),

    CONSTRAINT uq_loan_installments_number
        UNIQUE (loan_id, installment_number),

    CONSTRAINT chk_loan_installments_status
        CHECK (status IN ('PENDING', 'PAID', 'PARTIALLY_PAID', 'OVERDUE', 'MISSED')),

    CONSTRAINT fk_loan_installments_loan
        FOREIGN KEY (loan_id)
        REFERENCES public.loans (loan_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_loan_installments_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_loan_installments_loan_due
    ON public.loan_installments (loan_id, due_date);

CREATE INDEX IF NOT EXISTS idx_loan_installments_user_due
    ON public.loan_installments (user_id, due_date);


CREATE TABLE IF NOT EXISTS public.loan_payments (
    payment_id VARCHAR(36) NOT NULL,
    loan_id VARCHAR(36) NOT NULL,
    installment_id VARCHAR(36),
    user_id VARCHAR(36) NOT NULL,

    payment_type VARCHAR(16) NOT NULL DEFAULT 'EMI',
    amount NUMERIC(18, 2) NOT NULL,
    principal_component NUMERIC(18, 2) NOT NULL DEFAULT 0,
    interest_component NUMERIC(18, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    payment_date DATE NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    reference VARCHAR(120),
    notes TEXT,

    -- Ledger row created for the interest (expense) portion of the payment.
    ledger_transaction_id VARCHAR(36),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT loan_payments_pkey PRIMARY KEY (payment_id),

    CONSTRAINT chk_loan_payments_type
        CHECK (payment_type IN ('EMI', 'PREPAYMENT', 'FORECLOSURE')),

    CONSTRAINT chk_loan_payments_amount
        CHECK (amount > 0),

    CONSTRAINT chk_loan_payments_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT chk_loan_payments_method
        CHECK (payment_method IN (
            'UPI', 'CASH', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'OTHER'
        )),

    CONSTRAINT fk_loan_payments_loan
        FOREIGN KEY (loan_id)
        REFERENCES public.loans (loan_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_loan_payments_installment
        FOREIGN KEY (installment_id)
        REFERENCES public.loan_installments (installment_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL,

    CONSTRAINT fk_loan_payments_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_loan_payments_ledger
        FOREIGN KEY (ledger_transaction_id)
        REFERENCES public.transactions (transaction_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_loan_payments_loan_date
    ON public.loan_payments (loan_id, payment_date DESC);

CREATE INDEX IF NOT EXISTS idx_loan_payments_user
    ON public.loan_payments (user_id, payment_date DESC);


-- ==========================================
-- MODULE C — INVESTMENTS
-- ==========================================

CREATE TABLE IF NOT EXISTS public.investments (
    investment_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    name VARCHAR(120) NOT NULL,
    asset_type VARCHAR(20) NOT NULL,
    platform VARCHAR(120),
    symbol VARCHAR(40),
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',

    -- Weighted-average cost basis. quantity is the units currently held,
    -- avg_cost the weighted average cost per unit, invested_amount the total
    -- cost basis of the units currently held.
    quantity NUMERIC(20, 6) NOT NULL DEFAULT 0,
    avg_cost NUMERIC(20, 6) NOT NULL DEFAULT 0,
    invested_amount NUMERIC(18, 2) NOT NULL DEFAULT 0,
    realized_pnl NUMERIC(18, 2) NOT NULL DEFAULT 0,

    -- Latest manually entered valuation (never fabricated market data).
    current_price NUMERIC(20, 6),
    current_value NUMERIC(18, 2),
    valuation_date TIMESTAMP WITH TIME ZONE,
    valuation_source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',

    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT investments_pkey PRIMARY KEY (investment_id),

    CONSTRAINT chk_investments_asset_type
        CHECK (asset_type IN (
            'IN_STOCK', 'US_STOCK', 'MUTUAL_FUND', 'ETF',
            'FIXED_DEPOSIT', 'GOLD', 'OTHER'
        )),

    CONSTRAINT chk_investments_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT chk_investments_valuation_source
        CHECK (valuation_source IN ('MANUAL')),

    CONSTRAINT fk_investments_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_investments_user
    ON public.investments (user_id, asset_type);


CREATE TABLE IF NOT EXISTS public.investment_transactions (
    investment_transaction_id VARCHAR(36) NOT NULL,
    investment_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    transaction_type VARCHAR(16) NOT NULL,
    quantity NUMERIC(20, 6),
    price NUMERIC(20, 6),
    amount NUMERIC(18, 2) NOT NULL,
    fees NUMERIC(18, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    realized_pnl NUMERIC(18, 2),
    transaction_date DATE NOT NULL,
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT investment_transactions_pkey
        PRIMARY KEY (investment_transaction_id),

    CONSTRAINT chk_investment_transactions_type
        CHECK (transaction_type IN (
            'BUY', 'SELL', 'DIVIDEND', 'INTEREST', 'FEE',
            'CONTRIBUTION', 'WITHDRAWAL'
        )),

    CONSTRAINT chk_investment_transactions_amount
        CHECK (amount > 0),

    CONSTRAINT chk_investment_transactions_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT fk_investment_transactions_investment
        FOREIGN KEY (investment_id)
        REFERENCES public.investments (investment_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_investment_transactions_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_investment_transactions_investment
    ON public.investment_transactions (investment_id, transaction_date DESC);

CREATE INDEX IF NOT EXISTS idx_investment_transactions_user
    ON public.investment_transactions (user_id, transaction_date DESC);


CREATE TABLE IF NOT EXISTS public.investment_valuations (
    valuation_id VARCHAR(36) NOT NULL,
    investment_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    price NUMERIC(20, 6) NOT NULL,
    value NUMERIC(18, 2) NOT NULL,
    valuation_date TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT investment_valuations_pkey PRIMARY KEY (valuation_id),

    CONSTRAINT chk_investment_valuations_price
        CHECK (price >= 0),

    CONSTRAINT chk_investment_valuations_value
        CHECK (value >= 0),

    CONSTRAINT chk_investment_valuations_source
        CHECK (source IN ('MANUAL')),

    CONSTRAINT fk_investment_valuations_investment
        FOREIGN KEY (investment_id)
        REFERENCES public.investments (investment_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_investment_valuations_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_investment_valuations_investment
    ON public.investment_valuations (investment_id, valuation_date DESC);


-- ==========================================
-- MODULE D — BUSINESS SALES, INVOICES AND PAYABLES
-- ==========================================

CREATE TABLE IF NOT EXISTS public.business_customers (
    customer_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    name VARCHAR(120) NOT NULL,
    company_name VARCHAR(160),
    email VARCHAR(255),
    phone VARCHAR(40),
    billing_address TEXT,
    tax_identifier VARCHAR(60),
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT business_customers_pkey PRIMARY KEY (customer_id),

    CONSTRAINT fk_business_customers_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_business_customers_user
    ON public.business_customers (user_id, LOWER(name));


CREATE TABLE IF NOT EXISTS public.business_invoices (
    invoice_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    customer_id VARCHAR(36),

    invoice_number VARCHAR(60) NOT NULL,
    invoice_date DATE NOT NULL,
    due_date DATE NOT NULL,

    subtotal NUMERIC(18, 2) NOT NULL DEFAULT 0,
    discount_total NUMERIC(18, 2) NOT NULL DEFAULT 0,
    tax_total NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(18, 2) NOT NULL DEFAULT 0,
    amount_paid NUMERIC(18, 2) NOT NULL DEFAULT 0,

    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    payment_terms VARCHAR(120),
    notes TEXT,

    -- Income (revenue) row created when the invoice is issued. Revenue earned
    -- and cash collected are separate: customer payments reduce the receivable
    -- and never create revenue a second time.
    ledger_transaction_id VARCHAR(36),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT business_invoices_pkey PRIMARY KEY (invoice_id),

    CONSTRAINT fk_business_invoices_ledger
        FOREIGN KEY (ledger_transaction_id)
        REFERENCES public.transactions (transaction_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL,

    -- Invoice numbers are unique per user (the business scope).
    CONSTRAINT uq_business_invoices_user_number
        UNIQUE (user_id, invoice_number),

    CONSTRAINT chk_business_invoices_status
        CHECK (status IN (
            'DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'CANCELLED'
        )),

    CONSTRAINT chk_business_invoices_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT fk_business_invoices_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_business_invoices_customer
        FOREIGN KEY (customer_id)
        REFERENCES public.business_customers (customer_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_business_invoices_user_date
    ON public.business_invoices (user_id, invoice_date DESC);

CREATE INDEX IF NOT EXISTS idx_business_invoices_user_status
    ON public.business_invoices (user_id, status);


CREATE TABLE IF NOT EXISTS public.business_invoice_items (
    item_id VARCHAR(36) NOT NULL,
    invoice_id VARCHAR(36) NOT NULL,

    position INTEGER NOT NULL DEFAULT 0,
    description VARCHAR(255) NOT NULL,
    quantity NUMERIC(18, 3) NOT NULL,
    unit_price NUMERIC(18, 2) NOT NULL,
    discount NUMERIC(18, 2) NOT NULL DEFAULT 0,
    tax_percent NUMERIC(5, 2) NOT NULL DEFAULT 0,
    line_total NUMERIC(18, 2) NOT NULL DEFAULT 0,

    CONSTRAINT business_invoice_items_pkey PRIMARY KEY (item_id),

    CONSTRAINT chk_business_invoice_items_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_business_invoice_items_unit_price
        CHECK (unit_price >= 0),

    CONSTRAINT chk_business_invoice_items_discount
        CHECK (discount >= 0),

    CONSTRAINT chk_business_invoice_items_tax
        CHECK (tax_percent >= 0 AND tax_percent <= 100),

    CONSTRAINT fk_business_invoice_items_invoice
        FOREIGN KEY (invoice_id)
        REFERENCES public.business_invoices (invoice_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_business_invoice_items_invoice
    ON public.business_invoice_items (invoice_id, position);


CREATE TABLE IF NOT EXISTS public.business_invoice_payments (
    payment_id VARCHAR(36) NOT NULL,
    invoice_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    amount NUMERIC(18, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    payment_date DATE NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    reference VARCHAR(120),
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT business_invoice_payments_pkey PRIMARY KEY (payment_id),

    CONSTRAINT chk_business_invoice_payments_amount
        CHECK (amount > 0),

    CONSTRAINT chk_business_invoice_payments_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT chk_business_invoice_payments_method
        CHECK (payment_method IN (
            'UPI', 'CASH', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'OTHER'
        )),

    CONSTRAINT fk_business_invoice_payments_invoice
        FOREIGN KEY (invoice_id)
        REFERENCES public.business_invoices (invoice_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_business_invoice_payments_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_business_invoice_payments_invoice
    ON public.business_invoice_payments (invoice_id, payment_date DESC);

CREATE INDEX IF NOT EXISTS idx_business_invoice_payments_user
    ON public.business_invoice_payments (user_id, payment_date DESC);


CREATE TABLE IF NOT EXISTS public.business_suppliers (
    supplier_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    name VARCHAR(120) NOT NULL,
    company_name VARCHAR(160),
    email VARCHAR(255),
    phone VARCHAR(40),
    billing_address TEXT,
    tax_identifier VARCHAR(60),
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT business_suppliers_pkey PRIMARY KEY (supplier_id),

    CONSTRAINT fk_business_suppliers_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_business_suppliers_user
    ON public.business_suppliers (user_id, LOWER(name));


CREATE TABLE IF NOT EXISTS public.business_bills (
    bill_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,
    supplier_id VARCHAR(36),

    bill_number VARCHAR(60),
    bill_date DATE NOT NULL,
    due_date DATE NOT NULL,

    amount NUMERIC(18, 2) NOT NULL,
    amount_paid NUMERIC(18, 2) NOT NULL DEFAULT 0,

    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    category VARCHAR(80),
    status VARCHAR(16) NOT NULL DEFAULT 'UNPAID',
    notes TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT business_bills_pkey PRIMARY KEY (bill_id),

    CONSTRAINT chk_business_bills_amount
        CHECK (amount > 0),

    CONSTRAINT chk_business_bills_status
        CHECK (status IN ('UNPAID', 'PARTIALLY_PAID', 'PAID', 'OVERDUE')),

    CONSTRAINT chk_business_bills_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT fk_business_bills_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_business_bills_supplier
        FOREIGN KEY (supplier_id)
        REFERENCES public.business_suppliers (supplier_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_business_bills_user_due
    ON public.business_bills (user_id, due_date);


CREATE TABLE IF NOT EXISTS public.business_bill_payments (
    payment_id VARCHAR(36) NOT NULL,
    bill_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    amount NUMERIC(18, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'INR',
    payment_date DATE NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    reference VARCHAR(120),
    notes TEXT,

    -- Ledger row created for the cost (expense) when the supplier bill is paid.
    ledger_transaction_id VARCHAR(36),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT business_bill_payments_pkey PRIMARY KEY (payment_id),

    CONSTRAINT chk_business_bill_payments_amount
        CHECK (amount > 0),

    CONSTRAINT chk_business_bill_payments_currency
        CHECK (currency IN ('INR', 'USD', 'SAR', 'AED', 'GBP', 'EUR')),

    CONSTRAINT chk_business_bill_payments_method
        CHECK (payment_method IN (
            'UPI', 'CASH', 'DEBIT_CARD', 'CREDIT_CARD', 'BANK_TRANSFER', 'OTHER'
        )),

    CONSTRAINT fk_business_bill_payments_bill
        FOREIGN KEY (bill_id)
        REFERENCES public.business_bills (bill_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_business_bill_payments_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE,

    CONSTRAINT fk_business_bill_payments_ledger
        FOREIGN KEY (ledger_transaction_id)
        REFERENCES public.transactions (transaction_id)
        ON UPDATE NO ACTION
        ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_business_bill_payments_bill
    ON public.business_bill_payments (bill_id, payment_date DESC);


-- ==========================================
-- IN-APP REMINDERS (shared by every module)
-- ==========================================

CREATE TABLE IF NOT EXISTS public.financial_reminders (
    reminder_id VARCHAR(36) NOT NULL,
    user_id VARCHAR(36) NOT NULL,

    category VARCHAR(24) NOT NULL,
    reminder_type VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500),

    reference_type VARCHAR(24),
    reference_id VARCHAR(36),
    due_date DATE,
    amount NUMERIC(18, 2),
    currency VARCHAR(3),

    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',

    -- De-duplication key: one active reminder per (user, kind, reference, due
    -- date). Re-generating reminders never creates duplicates.
    unique_key VARCHAR(200) NOT NULL,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT financial_reminders_pkey PRIMARY KEY (reminder_id),

    CONSTRAINT uq_financial_reminders_key
        UNIQUE (user_id, unique_key),

    CONSTRAINT chk_financial_reminders_category
        CHECK (category IN ('CREDIT_CARD', 'LOAN', 'INVOICE', 'BILL', 'INVESTMENT')),

    CONSTRAINT chk_financial_reminders_status
        CHECK (status IN ('PENDING', 'COMPLETED', 'DISMISSED')),

    CONSTRAINT fk_financial_reminders_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_financial_reminders_user
    ON public.financial_reminders (user_id, status, due_date);
