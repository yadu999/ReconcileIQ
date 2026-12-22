
--liquibase formatted sql

--changeset reconcileiq:006-enforce-payment-journal-uniqueness

-- Ensure one payment can have only one journal entry
-- per business account.

CREATE UNIQUE INDEX uq_journal_payment_reference
ON journal_entries (
    business_account_id,
    reference_id
)
WHERE reference_type = 'PAYMENT'
  AND reference_id IS NOT NULL;
