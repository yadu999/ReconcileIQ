
--liquibase formatted sql

--changeset reconcileiq:005-add-razorpay-order-id-to-orders

ALTER TABLE orders
    ADD COLUMN razorpay_order_id VARCHAR(100);

CREATE UNIQUE INDEX uq_orders_business_razorpay_order
    ON orders (business_account_id, razorpay_order_id)
    WHERE razorpay_order_id IS NOT NULL;
