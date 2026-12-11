-- ==========================================
-- V1: Baseline of the EXISTING CashFlow schema.
-- ------------------------------------------
-- This migration is intentionally idempotent (CREATE ... IF NOT EXISTS) and
-- additive only. It mirrors the tables that already ship in db/init/01-init.sql
-- so that:
--   * a database that already contains users/conversations is left untouched,
--   * a brand-new empty database is provisioned correctly.
-- It never drops, truncates or overwrites existing data.
-- ==========================================

-- ==========================================
-- USERS TABLE
-- ==========================================

CREATE TABLE IF NOT EXISTS public.users (
    user_id VARCHAR(36) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT users_pkey PRIMARY KEY (user_id)
);

-- Case-insensitive unique email index
CREATE UNIQUE INDEX IF NOT EXISTS idx_users_email_unique
    ON public.users (LOWER(email));


-- ==========================================
-- CONVERSATIONS TABLE
-- ==========================================

CREATE TABLE IF NOT EXISTS public.conversations (
    conversation_id VARCHAR(36) NOT NULL,
    title VARCHAR(255) NOT NULL DEFAULT 'New Conversation',
    created_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_id VARCHAR(36) NOT NULL,

    CONSTRAINT conversations_pkey
        PRIMARY KEY (conversation_id),

    CONSTRAINT fk_conversations_user
        FOREIGN KEY (user_id)
        REFERENCES public.users (user_id)
        ON UPDATE NO ACTION
        ON DELETE NO ACTION
);

-- User conversation lookup index
CREATE INDEX IF NOT EXISTS idx_conversations_user_updated
    ON public.conversations (user_id, updated_at DESC);
