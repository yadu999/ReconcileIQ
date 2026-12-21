
--liquibase formatted sql

--changeset reconcileiq:002-core-financial-schema

-- ==========================================
-- 1. CUSTOMERS
-- ==========================================

CREATE TABLE customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(30),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_customers_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT uq_customers_business_id
        UNIQUE (business_account_id, id)
);

CREATE UNIQUE INDEX uq_customers_business_email
ON customers (business_account_id, LOWER(email))
WHERE email IS NOT NULL;


-- ==========================================
-- 2. ORDERS
-- ==========================================

CREATE TABLE orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    order_number VARCHAR(100) NOT NULL,
    total_amount NUMERIC(19,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    description TEXT,
    ordered_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_orders_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT fk_orders_customer
        FOREIGN KEY (business_account_id, customer_id)
        REFERENCES customers(business_account_id, id),

    CONSTRAINT uq_orders_business_id
        UNIQUE (business_account_id, id),

    CONSTRAINT uq_orders_business_number
        UNIQUE (business_account_id, order_number),

    CONSTRAINT chk_orders_amount
        CHECK (total_amount > 0),

    CONSTRAINT chk_orders_status
        CHECK (status IN (
            'PENDING', 'PARTIALLY_PAID', 'PAID',
            'CANCELLED', 'REFUNDED'
        ))
);

CREATE INDEX idx_orders_customer
ON orders (business_account_id, customer_id);

CREATE INDEX idx_orders_status
ON orders (business_account_id, status);


-- ==========================================
-- 3. PAYMENTS
-- ==========================================

CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    customer_id UUID,
    provider VARCHAR(30) NOT NULL DEFAULT 'RAZORPAY',
    razorpay_order_id VARCHAR(100),
    razorpay_payment_id VARCHAR(100),
    amount NUMERIC(19,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    method VARCHAR(50),
    captured_at TIMESTAMPTZ,
    refunded_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    provider_metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_payments_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT fk_payments_customer
        FOREIGN KEY (business_account_id, customer_id)
        REFERENCES customers(business_account_id, id),

    CONSTRAINT uq_payments_business_id
        UNIQUE (business_account_id, id),

    CONSTRAINT chk_payments_provider
        CHECK (provider IN ('RAZORPAY')),

    CONSTRAINT chk_payments_amount
        CHECK (amount > 0),

    CONSTRAINT chk_payments_refunded_amount
        CHECK (refunded_amount >= 0 AND refunded_amount <= amount),

    CONSTRAINT chk_payments_status
        CHECK (status IN (
            'CREATED', 'AUTHORIZED', 'CAPTURED',
            'FAILED', 'REFUNDED', 'PARTIALLY_REFUNDED'
        ))
);

CREATE UNIQUE INDEX uq_payments_razorpay_payment
ON payments (razorpay_payment_id)
WHERE razorpay_payment_id IS NOT NULL;

CREATE INDEX idx_payments_business_status
ON payments (business_account_id, status);

CREATE INDEX idx_payments_razorpay_order
ON payments (razorpay_order_id);


-- ==========================================
-- 4. PAYMENT ALLOCATIONS
-- Connect payments to orders.
-- Supports partial and split payments.
-- ==========================================

CREATE TABLE payment_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    payment_id UUID NOT NULL,
    order_id UUID NOT NULL,
    allocated_amount NUMERIC(19,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_allocations_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT fk_allocations_payment
        FOREIGN KEY (business_account_id, payment_id)
        REFERENCES payments(business_account_id, id),

    CONSTRAINT fk_allocations_order
        FOREIGN KEY (business_account_id, order_id)
        REFERENCES orders(business_account_id, id),

    CONSTRAINT chk_allocations_amount
        CHECK (allocated_amount > 0),

    CONSTRAINT uq_allocations_payment_order
        UNIQUE (payment_id, order_id)
);

CREATE INDEX idx_allocations_order
ON payment_allocations (business_account_id, order_id);


-- ==========================================
-- 5. RECONCILIATION RUNS
-- ==========================================

CREATE TABLE reconciliation_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    run_type VARCHAR(30) NOT NULL DEFAULT 'RAZORPAY',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    total_records INTEGER NOT NULL DEFAULT 0,
    matched_records INTEGER NOT NULL DEFAULT 0,
    unmatched_records INTEGER NOT NULL DEFAULT 0,
    summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_runs_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT uq_runs_business_id
        UNIQUE (business_account_id, id),

    CONSTRAINT chk_runs_type
        CHECK (run_type IN ('RAZORPAY', 'MANUAL')),

    CONSTRAINT chk_runs_status
        CHECK (status IN (
            'PENDING', 'RUNNING', 'COMPLETED', 'FAILED'
        )),

    CONSTRAINT chk_runs_counts
        CHECK (
            total_records >= 0
            AND matched_records >= 0
            AND unmatched_records >= 0
            AND matched_records + unmatched_records <= total_records
        )
);

CREATE INDEX idx_runs_business_created
ON reconciliation_runs (business_account_id, created_at DESC);


-- ==========================================
-- 6. RECONCILIATION EXCEPTIONS
-- ==========================================

CREATE TABLE reconciliation_exceptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    reconciliation_run_id UUID NOT NULL,
    payment_id UUID,
    order_id UUID,
    exception_type VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    expected_amount NUMERIC(19,2),
    actual_amount NUMERIC(19,2),
    description TEXT,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_exceptions_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT fk_exceptions_run
        FOREIGN KEY (business_account_id, reconciliation_run_id)
        REFERENCES reconciliation_runs(business_account_id, id),

    CONSTRAINT fk_exceptions_payment
        FOREIGN KEY (business_account_id, payment_id)
        REFERENCES payments(business_account_id, id),

    CONSTRAINT fk_exceptions_order
        FOREIGN KEY (business_account_id, order_id)
        REFERENCES orders(business_account_id, id),

    CONSTRAINT chk_exceptions_status
        CHECK (status IN ('OPEN', 'INVESTIGATING', 'RESOLVED', 'IGNORED')),

    CONSTRAINT chk_exceptions_type
        CHECK (exception_type IN (
            'UNMATCHED_PAYMENT',
            'UNPAID_ORDER',
            'AMOUNT_MISMATCH',
            'DUPLICATE_PAYMENT',
            'CURRENCY_MISMATCH',
            'REFUND_MISMATCH',
            'OTHER'
        ))
);

CREATE INDEX idx_exceptions_business_status
ON reconciliation_exceptions (business_account_id, status);


-- ==========================================
-- 7. RAZORPAY WEBHOOK EVENTS
-- Store events for reliable, idempotent processing.
-- ==========================================

CREATE TABLE razorpay_webhook_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    event_id VARCHAR(150) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    signature_verified BOOLEAN NOT NULL DEFAULT FALSE,
    processing_status VARCHAR(30) NOT NULL DEFAULT 'RECEIVED',
    payload JSONB NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ,
    error_message TEXT,

    CONSTRAINT fk_webhooks_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT uq_webhooks_business_event
        UNIQUE (business_account_id, event_id),

    CONSTRAINT chk_webhooks_processing_status
        CHECK (processing_status IN (
            'RECEIVED', 'PROCESSING', 'PROCESSED', 'FAILED'
        ))
);

CREATE INDEX idx_webhooks_processing
ON razorpay_webhook_events (processing_status, received_at);


-- ==========================================
-- 8. AUDIT LOGS
-- Append-only audit records at application level.
-- ==========================================

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    business_account_id UUID NOT NULL,
    actor_type VARCHAR(30) NOT NULL,
    actor_id VARCHAR(150),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id UUID,
    old_values JSONB,
    new_values JSONB,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_audit_business
        FOREIGN KEY (business_account_id)
        REFERENCES business_accounts(id),

    CONSTRAINT chk_audit_actor_type
        CHECK (actor_type IN ('USER', 'SYSTEM', 'WEBHOOK'))
);

CREATE INDEX idx_audit_business_entity
ON audit_logs (business_account_id, entity_type, entity_id);

CREATE INDEX idx_audit_business_created
ON audit_logs (business_account_id, created_at DESC);
