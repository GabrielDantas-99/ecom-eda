-- ============================================================
-- V1__create_catalog_tables.sql
--
-- Cria as tabelas do Catalog Service.
--============================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE categories (
                            id          UUID        NOT NULL DEFAULT gen_random_uuid(),
                            name        VARCHAR(100) NOT NULL,
                            slug        VARCHAR(100) NOT NULL,
                            created_at  TIMESTAMP   NOT NULL DEFAULT NOW(),

                            CONSTRAINT pk_categories PRIMARY KEY (id),
                            CONSTRAINT uq_categories_slug UNIQUE (slug),
                            CONSTRAINT uq_categories_name UNIQUE (name)
);

COMMENT ON TABLE categories IS 'Categorias de produtos do catálogo';
COMMENT ON COLUMN categories.slug IS 'Versão URL-friendly do nome. Ex: eletronicos';

CREATE TABLE products (
                          id           UUID            NOT NULL DEFAULT gen_random_uuid(),
                          sku          VARCHAR(50)     NOT NULL,
                          name         VARCHAR(200)    NOT NULL,
                          description  TEXT,
                          price        NUMERIC(10, 2)  NOT NULL,
                          image_url    VARCHAR(500),
                          category_id  UUID            NOT NULL,
                          active       BOOLEAN         NOT NULL DEFAULT TRUE,
                          created_at   TIMESTAMP       NOT NULL DEFAULT NOW(),
                          updated_at   TIMESTAMP       NOT NULL DEFAULT NOW(),

                          CONSTRAINT pk_products     PRIMARY KEY (id),
                          CONSTRAINT uq_products_sku UNIQUE (sku),
                          CONSTRAINT fk_products_category
                              FOREIGN KEY (category_id)
                                  REFERENCES categories(id)
                                  ON DELETE RESTRICT,
                          CONSTRAINT chk_products_price
                              CHECK (price > 0)
);

COMMENT ON TABLE products IS 'Produtos disponíveis no catálogo';
COMMENT ON COLUMN products.sku IS 'Stock Keeping Unit - identificador único do produto';
COMMENT ON COLUMN products.active IS 'Soft delete: false = produto desativado, não excluído';

CREATE INDEX idx_products_sku      ON products(sku);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_products_active   ON products(active);

CREATE INDEX idx_products_name ON products(name);

-- ------------------------------------------------------------
-- DADOS INICIAIS (seed)
-- Categorias padrão para facilitar testes durante desenvolvimento.
-- ------------------------------------------------------------
INSERT INTO categories (name, slug) VALUES
                                        ('Eletrônicos',    'eletronicos'),
                                        ('Informática',    'informatica'),
                                        ('Smartphones',    'smartphones'),
                                        ('Acessórios',     'acessorios'),
                                        ('Casa e Jardim',  'casa-e-jardim');