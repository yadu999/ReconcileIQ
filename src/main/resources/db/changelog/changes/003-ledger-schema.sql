
--liquibase formatted sql

--changeset reconcileiq:003-ledger-schema

-- ==========================================
-- 1. LEDGER ACCOUNTS
-- ==========================================

CREATE TABLE ledger_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    account_code VARCHAR(50) NOT NULL,
    account_name VARCHAR(150) NOT NULL,
    account_type VARCHAR(30) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_ledger_accounts_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT uq_ledger_account_code
        UNIQUE (business_account_id, account_code),

    CONSTRAINT uq_ledger_account_id
        UNIQUE (business_account_id, id),

    CONSTRAINT chk_ledger_account_type
        CHECK (account_type IN (
            'ASSET', 'LIABILITY', 'EQUITY',
            'REVENUE', 'EXPENSE'
        ))
);

-- ==========================================
-- 2. JOURNAL ENTRIES
-- ==========================================

CREATE TABLE journal_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    entry_number VARCHAR(100) NOT NULL,
    reference_type VARCHAR(50) NOT NULL,
    reference_id UUID,
    description TEXT,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED',
    entry_date TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_journal_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT uq_journal_entry_id
        UNIQUE (business_account_id, id),

    CONSTRAINT uq_journal_entry_number
        UNIQUE (business_account_id, entry_number),

    CONSTRAINT chk_journal_status
        CHECK (status IN ('DRAFT', 'POSTED', 'REVERSED'))
);

CREATE INDEX idx_journal_reference
ON journal_entries (
    business_account_id,
    reference_type,
    reference_id
);

-- ==========================================
-- 3. JOURNAL LINES
-- ==========================================

CREATE TABLE journal_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    journal_entry_id UUID NOT NULL,
    ledger_account_id UUID NOT NULL,
    line_number INTEGER NOT NULL,
    debit_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    credit_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_journal_lines_entry
        FOREIGN KEY (business_account_id, journal_entry_id)
        REFERENCES journal_entries(business_account_id, id),

    CONSTRAINT fk_journal_lines_account
        FOREIGN KEY (business_account_id, ledger_account_id)
        REFERENCES ledger_accounts(business_account_id, id),

    CONSTRAINT uq_journal_line_number
        UNIQUE (journal_entry_id, line_number),

    CONSTRAINT chk_journal_line_amount
        CHECK (
            debit_amount >= 0
            AND credit_amount >= 0
            AND (
                (debit_amount > 0 AND credit_amount = 0)
                OR
                (credit_amount > 0 AND debit_amount = 0)
            )
        )
);

CREATE INDEX idx_journal_lines_entry
ON journal_lines (business_account_id, journal_entry_id);

CREATE INDEX idx_journal_lines_account
ON journal_lines (business_account_id, ledger_account_id);
