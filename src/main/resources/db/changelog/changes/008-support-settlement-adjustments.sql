
-- Add settlement item classification and debit/credit direction.
ALTER TABLE razorpay_settlement_items
    ADD COLUMN item_type VARCHAR(20) NOT NULL DEFAULT 'PAYMENT',
    ADD COLUMN direction VARCHAR(10) NOT NULL DEFAULT 'CREDIT',
    ADD COLUMN provider_reference VARCHAR(150);

-- Refunds and adjustments do not always map directly to a payment.
ALTER TABLE razorpay_settlement_items
    ALTER COLUMN payment_id DROP NOT NULL;

-- Replace the old uniqueness rule.
-- A payment can only be included once as a PAYMENT item,
-- but it can have multiple partial REFUND items.
ALTER TABLE razorpay_settlement_items
    DROP CONSTRAINT uq_settlement_item_payment;

CREATE UNIQUE INDEX uq_settlement_payment_item
    ON razorpay_settlement_items (business_account_id, payment_id)
    WHERE item_type = 'PAYMENT' AND payment_id IS NOT NULL;

-- Prevent duplicate provider references within a business and item type.
CREATE UNIQUE INDEX uq_settlement_provider_reference
    ON razorpay_settlement_items (
        business_account_id,
        item_type,
        provider_reference
    )
    WHERE provider_reference IS NOT NULL;

-- Validate supported item types.
ALTER TABLE razorpay_settlement_items
    ADD CONSTRAINT chk_settlement_item_type
    CHECK (item_type IN ('PAYMENT', 'REFUND', 'ADJUSTMENT'));

-- Validate debit/credit direction.
ALTER TABLE razorpay_settlement_items
    ADD CONSTRAINT chk_settlement_item_direction
    CHECK (direction IN ('CREDIT', 'DEBIT'));

-- Payments must be credits and must reference a payment.
-- Refunds must be debits.
-- Adjustments can be either debit or credit.
ALTER TABLE razorpay_settlement_items
    ADD CONSTRAINT chk_settlement_item_type_direction
    CHECK (
        (item_type = 'PAYMENT'
            AND direction = 'CREDIT'
            AND payment_id IS NOT NULL)
        OR
        (item_type = 'REFUND'
            AND direction = 'DEBIT'
            AND provider_reference IS NOT NULL)
        OR
        (item_type = 'ADJUSTMENT')
    );
