--liquibase formatted sql

--changeset reconcileiq:010-enforce-active-exception-uniqueness

CREATE UNIQUE INDEX uq_exceptions_active_payment_type
    ON reconciliation_exceptions (
        business_account_id,
        payment_id,
        exception_type
    )
    WHERE payment_id IS NOT NULL
      AND status IN ('OPEN', 'INVESTIGATING');
