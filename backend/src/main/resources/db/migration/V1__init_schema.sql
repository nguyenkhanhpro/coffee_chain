-- =====================================================================
-- V1: Khoi tao day du 26 bang cua he thong coffee chain (DB trong).
-- Quy uoc:
--   * khoa chinh don = "id" (BIGSERIAL); khoa chinh kep giu nguyen
--   * co bat/tat = "active" BOOLEAN
--   * tien = BIGINT (VND), toa do = DOUBLE PRECISION, thoi gian = TIMESTAMPTZ
--   * branch_products: "available", "price_override" (NULL = dung products.base_price)
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. VAI TRO, HANG THANH VIEN
-- ---------------------------------------------------------------------

CREATE TABLE roles (
                       id   BIGSERIAL PRIMARY KEY,
                       name VARCHAR(30) NOT NULL UNIQUE
);

INSERT INTO roles (name) VALUES ('CUSTOMER'), ('STAFF'), ('MANAGER'), ('OWNER');

CREATE TABLE membership_tiers (
                                  id                 BIGSERIAL PRIMARY KEY,
                                  name               VARCHAR(50) NOT NULL UNIQUE,
                                  spending_threshold BIGINT NOT NULL CHECK (spending_threshold >= 0),
                                  point_multiplier   NUMERIC(4,2) NOT NULL DEFAULT 1.00 CHECK (point_multiplier > 0),
                                  benefits           TEXT
);

INSERT INTO membership_tiers (name, spending_threshold, point_multiplier, benefits) VALUES
                                                                                        ('Đồng',      0,        1.00, 'Hạng mặc định'),
                                                                                        ('Bạc',       2000000,  1.20, 'Hệ số điểm 1.2'),
                                                                                        ('Vàng',      5000000,  1.50, 'Hệ số điểm 1.5'),
                                                                                        ('Kim cương', 10000000, 2.00, 'Hệ số điểm 2.0');

-- ---------------------------------------------------------------------
-- 2. CHI NHANH, DANH MUC, SAN PHAM, NGUOI DUNG
-- ---------------------------------------------------------------------

CREATE TABLE branches (
                          id        BIGSERIAL PRIMARY KEY,
                          name      VARCHAR(150) NOT NULL,
                          address   VARCHAR(300),
                          latitude  DOUBLE PRECISION,
                          longitude DOUBLE PRECISION,
                          active    BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE categories (
                            id     BIGSERIAL PRIMARY KEY,
                            name   VARCHAR(100) NOT NULL,
                            active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE UNIQUE INDEX uq_categories_name ON categories (name);

CREATE TABLE products (
                          id          BIGSERIAL PRIMARY KEY,
                          category_id BIGINT NOT NULL REFERENCES categories (id),
                          name        VARCHAR(150) NOT NULL,
                          description TEXT,
                          base_price  BIGINT NOT NULL CHECK (base_price >= 0),
                          active      BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE INDEX idx_products_category ON products (category_id);

CREATE TABLE branch_products (
                                 branch_id      BIGINT NOT NULL REFERENCES branches (id),
                                 product_id     BIGINT NOT NULL REFERENCES products (id),
                                 available      BOOLEAN NOT NULL DEFAULT TRUE,
                                 price_override BIGINT CHECK (price_override IS NULL OR price_override >= 0),
                                 sold_out       BOOLEAN NOT NULL DEFAULT FALSE,
                                 PRIMARY KEY (branch_id, product_id)
);
CREATE INDEX idx_branch_products_product ON branch_products (product_id);

CREATE TABLE users (
                       id        BIGSERIAL PRIMARY KEY,
                       zalo_id   VARCHAR(100) UNIQUE,
                       phone     VARCHAR(20) UNIQUE,
                       full_name VARCHAR(150),
                       branch_id BIGINT REFERENCES branches (id),
                       role_id   BIGINT NOT NULL REFERENCES roles (id),
                       tier_id   BIGINT REFERENCES membership_tiers (id),
                       active    BOOLEAN NOT NULL DEFAULT TRUE,
                       CONSTRAINT chk_users_identity CHECK (zalo_id IS NOT NULL OR phone IS NOT NULL)
);
CREATE INDEX idx_users_role ON users (role_id);
CREATE INDEX idx_users_branch ON users (branch_id);

-- ---------------------------------------------------------------------
-- 3. NGUOI DUNG: DIA CHI, VI
-- ---------------------------------------------------------------------

CREATE TABLE delivery_addresses (
                                    id             BIGSERIAL PRIMARY KEY,
                                    user_id        BIGINT NOT NULL REFERENCES users (id),
                                    recipient_name VARCHAR(150) NOT NULL,
                                    phone          VARCHAR(20) NOT NULL,
                                    address_line   VARCHAR(300) NOT NULL,
                                    latitude       DOUBLE PRECISION,
                                    longitude      DOUBLE PRECISION,
                                    is_default     BOOLEAN NOT NULL DEFAULT FALSE,
                                    active         BOOLEAN NOT NULL DEFAULT TRUE
);
-- Moi khach chi co 1 dia chi mac dinh dang hoat dong
CREATE UNIQUE INDEX uq_delivery_addresses_default ON delivery_addresses (user_id)
    WHERE is_default AND active;
CREATE INDEX idx_delivery_addresses_user ON delivery_addresses (user_id);

CREATE TABLE wallets (
                         id      BIGSERIAL PRIMARY KEY,
                         user_id BIGINT NOT NULL UNIQUE REFERENCES users (id),
                         balance BIGINT NOT NULL DEFAULT 0,
                         CONSTRAINT chk_wallets_balance CHECK (balance >= 0)
);

-- ---------------------------------------------------------------------
-- 4. THUC DON: TUY CHON
-- ---------------------------------------------------------------------

CREATE TABLE option_groups (
                               id          BIGSERIAL PRIMARY KEY,
                               name        VARCHAR(50) NOT NULL,
                               is_required BOOLEAN NOT NULL DEFAULT FALSE,
                               max_choices INT NOT NULL DEFAULT 1 CHECK (max_choices >= 1)
);

CREATE TABLE options (
                         id          BIGSERIAL PRIMARY KEY,
                         group_id    BIGINT NOT NULL REFERENCES option_groups (id),
                         name        VARCHAR(50) NOT NULL,
                         extra_price BIGINT NOT NULL DEFAULT 0 CHECK (extra_price >= 0)
);
CREATE INDEX idx_options_group ON options (group_id);

CREATE TABLE product_option_groups (
                                       product_id BIGINT NOT NULL REFERENCES products (id),
                                       group_id   BIGINT NOT NULL REFERENCES option_groups (id),
                                       PRIMARY KEY (product_id, group_id)
);

-- ---------------------------------------------------------------------
-- 5. VOUCHER, CHIEN DICH, NHOM PHAN KHUC
-- ---------------------------------------------------------------------

CREATE TABLE vouchers (
                          id              BIGSERIAL PRIMARY KEY,
                          code            VARCHAR(50) NOT NULL UNIQUE,
                          discount_type   VARCHAR(20) NOT NULL,
                          discount_value  BIGINT NOT NULL,
                          min_order_value BIGINT NOT NULL DEFAULT 0,
                          max_discount    BIGINT,
                          min_tier_id     BIGINT REFERENCES membership_tiers (id),
                          redeem_points   INT,
                          max_uses        INT NOT NULL,
                          used_count      INT NOT NULL DEFAULT 0,
                          start_at        TIMESTAMPTZ NOT NULL,
                          end_at          TIMESTAMPTZ NOT NULL,
                          active          BOOLEAN NOT NULL DEFAULT TRUE,
                          CONSTRAINT chk_vouchers_type      CHECK (discount_type IN ('PERCENT','FIXED')),
                          CONSTRAINT chk_vouchers_value     CHECK (discount_value > 0),
                          CONSTRAINT chk_vouchers_min_order CHECK (min_order_value >= 0),
                          CONSTRAINT chk_vouchers_max_uses  CHECK (max_uses > 0),
                          CONSTRAINT chk_vouchers_used      CHECK (used_count >= 0 AND used_count <= max_uses),
                          CONSTRAINT chk_vouchers_dates     CHECK (end_at > start_at)
);

CREATE TABLE segment_groups (
                                id                BIGSERIAL PRIMARY KEY,
                                name              VARCHAR(50) NOT NULL UNIQUE,
                                description       TEXT,
                                suggested_voucher TEXT
);

INSERT INTO segment_groups (name, description, suggested_voucher) VALUES
                                                                      ('Khách giá trị cao', 'Mua gần đây, thường xuyên, chi nhiều',      'Ưu đãi riêng, tri ân'),
                                                                      ('Khách trung thành', 'Mua đều, chi vừa',                          'Voucher tích lũy'),
                                                                      ('Khách mới',         'Ít đơn, mới mua',                           'Voucher chào mừng, khuyến khích đơn thứ hai'),
                                                                      ('Khách sắp rời bỏ',  'Từng mua nhiều nhưng lâu chưa quay lại',    'Voucher "quay lại" có thời hạn'),
                                                                      ('Khách đã rời bỏ',   'Rất lâu không mua',                         'Voucher mạnh một lần hoặc không tác động');

CREATE TABLE voucher_campaigns (
                                   id               BIGSERIAL PRIMARY KEY,
                                   name             VARCHAR(150) NOT NULL,
                                   segment_group_id BIGINT NOT NULL REFERENCES segment_groups (id),
                                   voucher_id       BIGINT NOT NULL REFERENCES vouchers (id),
                                   created_by       BIGINT NOT NULL REFERENCES users (id),
                                   created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE user_vouchers (
                               id          BIGSERIAL PRIMARY KEY,
                               voucher_id  BIGINT NOT NULL REFERENCES vouchers (id),
                               user_id     BIGINT NOT NULL REFERENCES users (id),
                               source      VARCHAR(20) NOT NULL,
                               campaign_id BIGINT REFERENCES voucher_campaigns (id),
                               status      VARCHAR(20) NOT NULL DEFAULT 'UNUSED',
                               issued_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
                               used_at     TIMESTAMPTZ,
                               CONSTRAINT chk_user_vouchers_status CHECK (status IN ('UNUSED','USED','EXPIRED')),
                               CONSTRAINT chk_user_vouchers_source CHECK (source IN ('REDEEM_POINTS','CAMPAIGN','TIER','ADMIN'))
);
CREATE INDEX idx_user_vouchers_user_status ON user_vouchers (user_id, status);
CREATE INDEX idx_user_vouchers_campaign ON user_vouchers (campaign_id);

-- ---------------------------------------------------------------------
-- 6. DON HANG, THANH TOAN, LICH SU VI/DIEM
-- ---------------------------------------------------------------------

CREATE TABLE orders (
                        id               BIGSERIAL PRIMARY KEY,
                        user_id          BIGINT NOT NULL REFERENCES users (id),
                        branch_id        BIGINT NOT NULL REFERENCES branches (id),
                        fulfillment_type VARCHAR(20) NOT NULL,
                        address_id       BIGINT REFERENCES delivery_addresses (id),
                        subtotal         BIGINT NOT NULL,
                        shipping_fee     BIGINT NOT NULL DEFAULT 0,
                        voucher_discount BIGINT NOT NULL DEFAULT 0,
                        wallet_used      BIGINT NOT NULL DEFAULT 0,
    -- So tien khach phai tra qua Zalo Checkout. Cot tu tinh: KHONG insert/update truc tiep.
                        payable_amount   BIGINT GENERATED ALWAYS AS (subtotal + shipping_fee - voucher_discount - wallet_used) STORED,
                        user_voucher_id  BIGINT REFERENCES user_vouchers (id),
                        status           VARCHAR(30) NOT NULL DEFAULT 'PENDING_PAYMENT',
                        created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
                        paid_at          TIMESTAMPTZ,
                        completed_at     TIMESTAMPTZ,
                        cancelled_at     TIMESTAMPTZ,
                        CONSTRAINT chk_orders_status CHECK (status IN
                                                            ('PENDING_PAYMENT','PLACED','CONFIRMED','PREPARING','READY','DELIVERING','COMPLETED','CANCELLED','UNFULFILLABLE')),
                        CONSTRAINT chk_orders_fulfillment CHECK (fulfillment_type IN ('PICKUP','DELIVERY')
                            AND (fulfillment_type = 'PICKUP' OR address_id IS NOT NULL)),
                        CONSTRAINT chk_orders_amounts CHECK (subtotal >= 0 AND shipping_fee >= 0 AND voucher_discount >= 0
                            AND wallet_used >= 0 AND voucher_discount <= subtotal AND payable_amount >= 0)
);
-- Voucher chi bi rang buoc 1 lan tren don con hieu luc
CREATE UNIQUE INDEX uq_orders_user_voucher_active ON orders (user_voucher_id)
    WHERE user_voucher_id IS NOT NULL AND status NOT IN ('CANCELLED','UNFULFILLABLE');
CREATE INDEX idx_orders_branch_status_created ON orders (branch_id, status, created_at);
CREATE INDEX idx_orders_user_created ON orders (user_id, created_at);
CREATE INDEX idx_orders_pending ON orders (created_at) WHERE status = 'PENDING_PAYMENT';
CREATE INDEX idx_orders_completed ON orders (completed_at) WHERE status = 'COMPLETED';

CREATE TABLE order_status_history (
                                      id          BIGSERIAL PRIMARY KEY,
                                      order_id    BIGINT NOT NULL REFERENCES orders (id),
                                      from_status VARCHAR(30),
                                      to_status   VARCHAR(30) NOT NULL,
                                      changed_by  BIGINT REFERENCES users (id),   -- NULL = he thong
                                      changed_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
                                      CONSTRAINT chk_osh_to_status CHECK (to_status IN
                                                                          ('PENDING_PAYMENT','PLACED','CONFIRMED','PREPARING','READY','DELIVERING','COMPLETED','CANCELLED','UNFULFILLABLE'))
);
CREATE INDEX idx_order_status_history_order ON order_status_history (order_id, changed_at);

CREATE TABLE order_items (
                             id         BIGSERIAL PRIMARY KEY,
                             order_id   BIGINT NOT NULL REFERENCES orders (id),
                             product_id BIGINT NOT NULL REFERENCES products (id),
                             quantity   INT NOT NULL CHECK (quantity > 0),
                             unit_price BIGINT NOT NULL CHECK (unit_price >= 0),
                             note       VARCHAR(255)
);
CREATE INDEX idx_order_items_order ON order_items (order_id);
CREATE INDEX idx_order_items_product ON order_items (product_id);

CREATE TABLE order_item_options (
                                    order_item_id BIGINT NOT NULL REFERENCES order_items (id),
                                    option_id     BIGINT NOT NULL REFERENCES options (id),
                                    extra_price   BIGINT NOT NULL DEFAULT 0 CHECK (extra_price >= 0),
                                    PRIMARY KEY (order_item_id, option_id)
);

CREATE TABLE payments (
                          id                  BIGSERIAL PRIMARY KEY,
                          order_id            BIGINT NOT NULL REFERENCES orders (id),
                          zalo_transaction_id VARCHAR(100) NOT NULL UNIQUE,   -- chong xu ly trung callback
                          amount              BIGINT NOT NULL CHECK (amount >= 0),
                          status              VARCHAR(20) NOT NULL,
                          created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
                          CONSTRAINT chk_payments_status CHECK (status IN ('PENDING','SUCCESS','FAILED'))
);
CREATE INDEX idx_payments_order ON payments (order_id);

CREATE TABLE wallet_transactions (
                                     id            BIGSERIAL PRIMARY KEY,
                                     wallet_id     BIGINT NOT NULL REFERENCES wallets (id),
                                     order_id      BIGINT REFERENCES orders (id),
                                     type          VARCHAR(20) NOT NULL,                 -- REFUND (cong), PAYMENT (tru); amount luon > 0
                                     amount        BIGINT NOT NULL CHECK (amount > 0),
                                     balance_after BIGINT NOT NULL CHECK (balance_after >= 0),
                                     created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
                                     CONSTRAINT chk_wallet_txn_type CHECK (type IN ('REFUND','PAYMENT'))
);
CREATE INDEX idx_wallet_transactions_wallet ON wallet_transactions (wallet_id, created_at);

CREATE TABLE point_transactions (
                                    id         BIGSERIAL PRIMARY KEY,
                                    user_id    BIGINT NOT NULL REFERENCES users (id),
                                    order_id   BIGINT REFERENCES orders (id),
                                    type       VARCHAR(20) NOT NULL,                    -- EARN, REDEEM, REVERT
                                    points     INT NOT NULL,                            -- co dau: cong > 0, tru < 0
                                    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                                    CONSTRAINT chk_point_txn_type CHECK (type IN ('EARN','REDEEM','REVERT'))
);
CREATE INDEX idx_point_transactions_user ON point_transactions (user_id, created_at);

-- ---------------------------------------------------------------------
-- 7. PHAN KHUC KHACH HANG, AUDIT
-- ---------------------------------------------------------------------

CREATE TABLE segment_runs (
                              id             BIGSERIAL PRIMARY KEY,
                              run_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
                              n_clusters     INT,
                              silhouette     NUMERIC(5,4),
                              davies_bouldin NUMERIC(6,4)
);

CREATE TABLE customer_segments (
                                   id               BIGSERIAL PRIMARY KEY,
                                   user_id          BIGINT NOT NULL REFERENCES users (id),
                                   segment_group_id BIGINT NOT NULL REFERENCES segment_groups (id),
                                   run_id           BIGINT NOT NULL REFERENCES segment_runs (id),
                                   recency          INT NOT NULL,
                                   frequency        INT NOT NULL,
                                   monetary         BIGINT NOT NULL,
                                   UNIQUE (user_id, run_id)
);
CREATE INDEX idx_customer_segments_run_group ON customer_segments (run_id, segment_group_id);

CREATE TABLE audit_logs (
                            id          BIGSERIAL PRIMARY KEY,
                            actor_id    BIGINT REFERENCES users (id),           -- NULL = he thong
                            entity_type VARCHAR(50) NOT NULL,
                            entity_id   VARCHAR(64),
                            action      VARCHAR(30) NOT NULL,
                            old_value   TEXT,
                            new_value   TEXT,
                            created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
                            CONSTRAINT chk_audit_action CHECK (action IN ('CREATE','UPDATE','DELETE','STATUS_CHANGE'))
    );
CREATE INDEX idx_audit_entity ON audit_logs (entity_type, entity_id, created_at);