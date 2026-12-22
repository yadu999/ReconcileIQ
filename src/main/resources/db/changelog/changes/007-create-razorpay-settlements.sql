
--liquibase formatted sql

--changeset reconcileiq:007-create-razorpay-settlements

-- ==========================================
-- 1. RAZORPAY SETTLEMENTS
-- ==========================================

CREATE TABLE razorpay_settlements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    business_account_id UUID NOT NULL,

    razorpay_settlement_id VARCHAR(150) NOT NULL,

    gross_amount NUMERIC(19,2) NOT NULL,
    fee_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    net_amount NUMERIC(19,2) NOT NULL,

    currency VARCHAR(3) NOT NULL DEFAULT 'INR',

    source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',

    status VARCHAR(30) NOT NULL DEFAULT 'RECEIVED',

    settled_at TIMESTAMPTZ,

    provider_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_settlements_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT uq_settlements_business_id
        UNIQUE (business_account_id, id),

    CONSTRAINT uq_settlements_provider_id
        UNIQUE (business_account_id, razorpay_settlement_id),

    CONSTRAINT chk_settlements_amounts
        CHECK (
            gross_amount > 0
            AND fee_amount >= 0
            AND tax_amount >= 0
            AND net_amount >= 0
            AND net_amount = gross_amount - fee_amount - tax_amount
        ),

    CONSTRAINT chk_settlements_source
        CHECK (source IN ('MANUAL', 'API')),

    CONSTRAINT chk_settlements_status
        CHECK (
            status IN (
                'RECEIVED',
                'RECONCILED',
                'POSTED',
                'FAILED'
            )
        )
);

CREATE INDEX idx_settlements_business_status
ON razorpay_settlements (
    business_account_id,
    status
);

CREATE INDEX idx_settlements_settled_at
ON razorpay_settlements (
    business_account_id,
    settled_at DESC
);


-- ==========================================
-- 2. RAZORPAY SETTLEMENT ITEMS
-- ==========================================

CREATE TABLE razorpay_settlement_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    business_account_id UUID NOT NULL,

    settlement_id UUID NOT NULL,

    payment_id UUID NOT NULL,

    gross_amount NUMERIC(19,2) NOT NULL,
    fee_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    net_amount NUMERIC(19,2) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_settlement_items_settlement
        FOREIGN KEY (business_account_id, settlement_id)
        REFERENCES razorpay_settlements(business_account_id, id),

    CONSTRAINT fk_settlement_items_payment
        FOREIGN KEY (business_account_id, payment_id)
        REFERENCES payments(business_account_id, id),

    CONSTRAINT uq_settlement_item_payment
        UNIQUE (business_account_id, payment_id),

    CONSTRAINT chk_settlement_item_amounts
        CHECK (
            gross_amount > 0
            AND fee_amount >= 0
            AND tax_amount >= 0
            AND net_amount >= 0
            AND net_amount = gross_amount - fee_amount - tax_amount
        )
);

CREATE INDEX idx_settlement_items_settlement
ON razorpay_settlement_items (
    business_account_id,
    settlement_id
);

CREATE INDEX idx_settlement_items_payment
ON razorpay_settlement_items (
    business_account_id,
    payment_id
);


-- ==========================================
-- 3. PREVENT DUPLICATE SETTLEMENT JOURNALS
-- ==========================================

CREATE UNIQUE INDEX uq_journal_settlement_reference
ON journal_entries (
    business_account_id,
    reference_id
)
WHERE reference_type = 'SETTLEMENT'
  AND reference_id IS NOT NULL;
