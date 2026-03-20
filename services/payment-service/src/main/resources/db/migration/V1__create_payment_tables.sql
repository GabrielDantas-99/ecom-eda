-- ============================================================
-- V1__create_payment_tables.sql
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE payment_transactions (
                                      id                      UUID           NOT NULL DEFAULT gen_random_uuid(),
                                      order_id                UUID           NOT NULL,
                                      customer_id             UUID           NOT NULL,
                                      amount                  NUMERIC(10, 2) NOT NULL,
                                      currency                VARCHAR(3)     NOT NULL DEFAULT 'BRL',
                                      status                  VARCHAR(20)    NOT NULL,
                                      gateway_transaction_id  VARCHAR(100),
                                      gateway_response        TEXT,
                                      failure_reason          VARCHAR(500),
                                      created_at              TIMESTAMP      NOT NULL DEFAULT NOW(),
                                      updated_at              TIMESTAMP      NOT NULL DEFAULT NOW(),

                                      CONSTRAINT pk_payment_transactions    PRIMARY KEY (id),
    -- UNIQUE no order_id: garantia de idempotência a nível de banco
                                      CONSTRAINT uq_payment_order_id        UNIQUE (order_id),
                                      CONSTRAINT chk_payment_status         CHECK (
                                          status IN ('PENDING', 'PROCESSING', 'CONFIRMED', 'FAILED', 'REFUNDED')
                                          ),
                                      CONSTRAINT chk_payment_amount         CHECK (amount > 0)
);

CREATE INDEX idx_payment_order_id ON payment_transactions(order_id);
CREATE INDEX idx_payment_status   ON payment_transactions(status);