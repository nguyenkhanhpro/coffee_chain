CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE users (
                       id            BIGSERIAL PRIMARY KEY,
                       zalo_id       VARCHAR(64) UNIQUE,
                       full_name     VARCHAR(150) NOT NULL,
                       phone         VARCHAR(20),
                       avatar_url    VARCHAR(500),
                       role          VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER',
                       branch_id     BIGINT,
                       active        BOOLEAN NOT NULL DEFAULT TRUE,
                       created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
                       updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE branches (
                          id          BIGSERIAL PRIMARY KEY,
                          name        VARCHAR(150) NOT NULL,
                          address     VARCHAR(300) NOT NULL,
                          latitude    DOUBLE PRECISION,
                          longitude   DOUBLE PRECISION,
                          open_time   TIME,
                          close_time  TIME,
                          active      BOOLEAN NOT NULL DEFAULT TRUE,
                          created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE users
    ADD CONSTRAINT fk_users_branch FOREIGN KEY (branch_id) REFERENCES branches(id);

CREATE TABLE categories (
                            id          BIGSERIAL PRIMARY KEY,
                            name        VARCHAR(100) NOT NULL,
                            sort_order  INT NOT NULL DEFAULT 0
);

CREATE TABLE products (
                          id           BIGSERIAL PRIMARY KEY,
                          category_id  BIGINT NOT NULL REFERENCES categories(id),
                          name         VARCHAR(150) NOT NULL,
                          description  TEXT,
                          image_url    VARCHAR(500),
                          base_price   BIGINT NOT NULL CHECK (base_price >= 0),
                          active       BOOLEAN NOT NULL DEFAULT TRUE,
                          created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_products_name_trgm ON products USING gin (name gin_trgm_ops);

CREATE TABLE branch_products (
                                 branch_id       BIGINT NOT NULL REFERENCES branches(id),
                                 product_id      BIGINT NOT NULL REFERENCES products(id),
                                 available       BOOLEAN NOT NULL DEFAULT TRUE,
                                 price_override  BIGINT CHECK (price_override >= 0),
                                 PRIMARY KEY (branch_id, product_id)
);