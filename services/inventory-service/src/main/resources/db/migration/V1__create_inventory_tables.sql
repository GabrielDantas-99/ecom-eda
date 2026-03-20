-- ============================================================
-- V1__create_inventory_tables.sql
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ------------------------------------------------------------
-- TABELA: inventory_items
-- Um registro por produto. Controla totais agregados de estoque.
-- ------------------------------------------------------------
CREATE TABLE inventory_items (
                                 id                 UUID        NOT NULL DEFAULT gen_random_uuid(),
                                 product_id         UUID        NOT NULL,
                                 sku                VARCHAR(50) NOT NULL,
                                 total_quantity     INTEGER     NOT NULL,
                                 reserved_quantity  INTEGER     NOT NULL DEFAULT 0,
                                 updated_at         TIMESTAMP   NOT NULL DEFAULT NOW(),

                                 CONSTRAINT pk_inventory_items        PRIMARY KEY (id),
                                 CONSTRAINT uq_inventory_product_id   UNIQUE (product_id),
                                 CONSTRAINT uq_inventory_sku          UNIQUE (sku),
                                 CONSTRAINT chk_total_quantity        CHECK (total_quantity >= 0),
                                 CONSTRAINT chk_reserved_quantity     CHECK (reserved_quantity >= 0),
                                 CONSTRAINT chk_reserved_lte_total    CHECK (reserved_quantity <= total_quantity)
);

CREATE INDEX idx_inventory_product_id ON inventory_items(product_id);
CREATE INDEX idx_inventory_sku        ON inventory_items(sku);

-- ------------------------------------------------------------
-- TABELA: stock_reservations
-- Um registro por item reservado por pedido.
-- Permite rastrear e compensar reservas individuais.
-- ------------------------------------------------------------
CREATE TABLE stock_reservations (
                                    id          UUID        NOT NULL DEFAULT gen_random_uuid(),
                                    order_id    UUID        NOT NULL,
                                    product_id  UUID        NOT NULL,
                                    sku         VARCHAR(50) NOT NULL,
                                    quantity    INTEGER     NOT NULL,
                                    status      VARCHAR(20) NOT NULL DEFAULT 'RESERVED',
                                    created_at  TIMESTAMP   NOT NULL DEFAULT NOW(),
                                    updated_at  TIMESTAMP   NOT NULL DEFAULT NOW(),

                                    CONSTRAINT pk_stock_reservations  PRIMARY KEY (id),
                                    CONSTRAINT chk_reservation_status CHECK (
                                        status IN ('RESERVED', 'CONFIRMED', 'RELEASED')
                                        ),
                                    CONSTRAINT chk_reservation_qty    CHECK (quantity > 0)
);

CREATE INDEX idx_reservation_order_id ON stock_reservations(order_id);
CREATE INDEX idx_reservation_status   ON stock_reservations(status);