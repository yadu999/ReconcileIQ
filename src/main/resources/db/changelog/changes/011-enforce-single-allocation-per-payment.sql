--liquibase formatted sql

--changeset reconcileiq:011-enforce-single-allocation-per-payment

CREATE UNIQUE INDEX uq_allocations_business_payment
    ON payment_allocations (
        business_account_id,
        payment_id
    );
