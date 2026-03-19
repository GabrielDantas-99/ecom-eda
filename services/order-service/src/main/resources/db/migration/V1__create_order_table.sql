-- ============================================================
-- V1__create_order_tables.sql
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ------------------------------------------------------------
-- TABELA: orders
-- ------------------------------------------------------------
CREATE TABLE orders (
                        id               UUID            NOT NULL DEFAULT gen_random_uuid(),
                        customer_id      UUID            NOT NULL,
                        customer_email   VARCHAR(255)    NOT NULL,
                        status           VARCHAR(50)     NOT NULL,
                        total_amount     NUMERIC(10, 2)  NOT NULL,
                        created_at       TIMESTAMP       NOT NULL DEFAULT NOW(),
                        updated_at       TIMESTAMP       NOT NULL DEFAULT NOW(),

                        CONSTRAINT pk_orders PRIMARY KEY (id),
                        CONSTRAINT chk_orders_status CHECK (
                            status IN ('PENDING', 'STOCK_RESERVED', 'PAID', 'CANCELED')
                            ),
                        CONSTRAINT chk_orders_total CHECK (total_amount > 0)
);

CREATE INDEX idx_orders_customer ON orders(customer_id);
CREATE INDEX idx_orders_status   ON orders(status);

COMMENT ON TABLE orders IS 'Pedidos dos clientes';
COMMENT ON COLUMN orders.status IS 'Estado atual do pedido na State Machine';

-- ------------------------------------------------------------
-- TABELA: order_items
-- Snapshot dos dados do produto no momento do pedido.
-- ------------------------------------------------------------
CREATE TABLE order_items (
                             id            UUID            NOT NULL DEFAULT gen_random_uuid(),
                             order_id      UUID            NOT NULL,
                             product_id    UUID            NOT NULL,
                             sku           VARCHAR(50)     NOT NULL,
                             product_name  VARCHAR(200)    NOT NULL,
                             quantity      INTEGER         NOT NULL,
                             unit_price    NUMERIC(10, 2)  NOT NULL,
                             subtotal      NUMERIC(10, 2)  NOT NULL,

                             CONSTRAINT pk_order_items PRIMARY KEY (id),
                             CONSTRAINT fk_order_items_order
                                 FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
                             CONSTRAINT chk_order_items_quantity CHECK (quantity > 0),
                             CONSTRAINT chk_order_items_price    CHECK (unit_price > 0)
);

CREATE INDEX idx_order_items_order ON order_items(order_id);

-- ------------------------------------------------------------
-- TABELA: order_status_history
-- Log imutável de transições de estado. Append-only.
-- ------------------------------------------------------------
CREATE TABLE order_status_history (
                                      id           UUID         NOT NULL DEFAULT gen_random_uuid(),
                                      order_id     UUID         NOT NULL,
                                      from_status  VARCHAR(50),
                                      to_status    VARCHAR(50)  NOT NULL,
                                      reason       VARCHAR(500),
                                      occurred_at  TIMESTAMP    NOT NULL DEFAULT NOW(),

                                      CONSTRAINT pk_order_status_history PRIMARY KEY (id),
                                      CONSTRAINT fk_history_order
                                          FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
);

CREATE INDEX idx_history_order_id ON order_status_history(order_id);

COMMENT ON TABLE order_status_history IS 'Log imutável de transições de status dos pedidos';