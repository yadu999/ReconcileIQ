
--liquibase formatted sql

--changeset reconcileiq:001-create-business-accounts

CREATE TABLE business_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    business_name VARCHAR(150) NOT NULL,
    legal_name VARCHAR(200),

    email VARCHAR(255) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_business_accounts_email
ON business_accounts(email);
