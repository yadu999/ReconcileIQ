
--liquibase formatted sql

--changeset reconcileiq:009-create-razorpay-recon-records

CREATE TABLE razorpay_settlement_recon_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    business_account_id UUID NOT NULL,

    entity_id VARCHAR(150) NOT NULL,
    entity_type VARCHAR(30) NOT NULL,

    payment_id VARCHAR(150),
    order_id VARCHAR(150),
    settlement_id VARCHAR(150),
    settlement_utr VARCHAR(150),

    amount_paise BIGINT,
    debit_paise BIGINT,
    credit_paise BIGINT,
    fee_paise BIGINT,
    tax_paise BIGINT,

    currency VARCHAR(3) NOT NULL,

    on_hold BOOLEAN,
    settled BOOLEAN,

    description TEXT,
    order_receipt VARCHAR(150),

    provider_created_at_epoch BIGINT,
    provider_settled_at_epoch BIGINT,

    raw_payload JSONB NOT NULL DEFAULT '{}'::jsonb,

    first_seen_run_id UUID NOT NULL,
    last_seen_run_id UUID NOT NULL,

    first_seen_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_recon_records_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT fk_recon_records_first_run
        FOREIGN KEY (business_account_id, first_seen_run_id)
        REFERENCES reconciliation_runs(business_account_id, id),

    CONSTRAINT fk_recon_records_last_run
        FOREIGN KEY (business_account_id, last_seen_run_id)
        REFERENCES reconciliation_runs(business_account_id, id),

    CONSTRAINT uq_recon_records_provider_entity
        UNIQUE (business_account_id, entity_type, entity_id),

    CONSTRAINT chk_recon_records_amounts
        CHECK (
            (amount_paise IS NULL OR amount_paise >= 0)
            AND (debit_paise IS NULL OR debit_paise >= 0)
            AND (credit_paise IS NULL OR credit_paise >= 0)
            AND (fee_paise IS NULL OR fee_paise >= 0)
            AND (tax_paise IS NULL OR tax_paise >= 0)
        ),

    CONSTRAINT chk_recon_records_entity_type
        CHECK (
            entity_type IN (
                'payment',
                'refund',
                'transfer',
                'adjustment'
            )
        ),

    CONSTRAINT chk_recon_records_currency
        CHECK (currency ~ '^[A-Z]{3}$')
);

CREATE INDEX idx_recon_records_business_settlement
    ON razorpay_settlement_recon_records (
        business_account_id,
        settlement_id
    );

CREATE INDEX idx_recon_records_business_payment
    ON razorpay_settlement_recon_records (
        business_account_id,
        payment_id
    );

CREATE INDEX idx_recon_records_business_order
    ON razorpay_settlement_recon_records (
        business_account_id,
        order_id
    );

CREATE INDEX idx_recon_records_business_created
    ON razorpay_settlement_recon_records (
        business_account_id,
        provider_created_at_epoch DESC
    );

CREATE INDEX idx_recon_records_business_last_seen
    ON razorpay_settlement_recon_records (
        business_account_id,
        last_seen_at DESC
    );
