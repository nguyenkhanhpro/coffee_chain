-- =====================================================================
-- PostgreSQL schema v2: Coffee chain ordering and CRM system (Zalo Mini App)
-- 26 tables (24 cu + segment_runs + order_status_history).
-- Yeu cau PostgreSQL >= 12 (dung generated column).
-- Cac bang tao theo thu tu phu thuoc; CHECK va INDEX them o cuoi.
--
-- Thay doi so voi ban v1 (danh dau [v2]):
--   1. orders.user_voucher_id: bo UNIQUE cung, thay bang unique index co dieu kien
--   2. audit_logs: them entity_id, actor_id cho phep NULL (tac vu he thong)
--   3. customer_segments: tach segment_runs de dat 3NF (run_at phu thuoc run)
--   4. users.zalo_id cho phep NULL (nhan vien tao bang so dien thoai)
--   5. delivery_addresses: them is_active (xoa mem), 1 dia chi mac dinh/khach
--   6. orders: them payable_amount (generated), completed_at, cancelled_at
--   7. Them order_status_history
--   8. timestamp -> timestamptz
--   9. CHECK cho cac cot trang thai/loai, them chi muc cho khoa ngoai
-- =====================================================================

-- ---------------------------------------------------------------------
-- GROUP 1: USERS, ORGANIZATION
-- ---------------------------------------------------------------------

CREATE TABLE roles (
  role_id serial PRIMARY KEY,
  name varchar(30) NOT NULL UNIQUE
);

CREATE TABLE branches (
  branch_id serial PRIMARY KEY,
  name varchar(100) NOT NULL,
  address varchar(255) NOT NULL,
  longitude decimal(9,6),
  latitude decimal(9,6),
  phone varchar(20),
  open_time time,
  close_time time,
  status varchar(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE membership_tiers (
  tier_id serial PRIMARY KEY,
  name varchar(50) NOT NULL UNIQUE,
  spending_threshold decimal(14,0) NOT NULL,
  point_multiplier decimal(4,2) NOT NULL DEFAULT 1.00,
  benefits text
);

CREATE TABLE users (
  user_id bigserial PRIMARY KEY,
  zalo_id varchar(64) UNIQUE,                       -- [v2] cho phep NULL (nhan vien chua dang nhap Zalo)
  full_name varchar(100),
  phone varchar(20),
  avatar_url varchar(255),
  role_id int NOT NULL REFERENCES roles (role_id),
  branch_id int REFERENCES branches (branch_id),
  tier_id int REFERENCES membership_tiers (tier_id),
  status varchar(20) NOT NULL DEFAULT 'ACTIVE',
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE delivery_addresses (
  address_id bigserial PRIMARY KEY,
  user_id bigint NOT NULL REFERENCES users (user_id),
  recipient_name varchar(100) NOT NULL,
  phone varchar(20) NOT NULL,
  address_line varchar(255) NOT NULL,
  longitude decimal(9,6),
  latitude decimal(9,6),
  is_default boolean NOT NULL DEFAULT false,
  is_active boolean NOT NULL DEFAULT true           -- [v2] xoa mem, tranh loi FK voi don cu
);

CREATE TABLE wallets (
  wallet_id bigserial PRIMARY KEY,
  user_id bigint NOT NULL UNIQUE REFERENCES users (user_id),
  balance decimal(14,0) NOT NULL DEFAULT 0
);

-- ---------------------------------------------------------------------
-- GROUP 2: MENU
-- ---------------------------------------------------------------------

CREATE TABLE categories (
  category_id serial PRIMARY KEY,
  name varchar(100) NOT NULL UNIQUE
);

CREATE TABLE products (
  product_id bigserial PRIMARY KEY,
  category_id int NOT NULL REFERENCES categories (category_id),
  name varchar(150) NOT NULL,
  description text,
  image_url varchar(255),
  base_price decimal(14,0) NOT NULL,
  status varchar(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE option_groups (
  group_id serial PRIMARY KEY,
  name varchar(50) NOT NULL,
  is_required boolean NOT NULL DEFAULT false,
  max_choices int NOT NULL DEFAULT 1
);

CREATE TABLE options (
  option_id serial PRIMARY KEY,
  group_id int NOT NULL REFERENCES option_groups (group_id),
  name varchar(50) NOT NULL,
  extra_price decimal(14,0) NOT NULL DEFAULT 0
);

CREATE TABLE product_option_groups (
  product_id bigint NOT NULL REFERENCES products (product_id),
  group_id int NOT NULL REFERENCES option_groups (group_id),
  PRIMARY KEY (product_id, group_id)
);

CREATE TABLE branch_products (
  branch_id int NOT NULL REFERENCES branches (branch_id),
  product_id bigint NOT NULL REFERENCES products (product_id),
  branch_price decimal(14,0) NOT NULL,
  is_available boolean NOT NULL DEFAULT true,
  sold_out boolean NOT NULL DEFAULT false,
  PRIMARY KEY (branch_id, product_id)
);

-- ---------------------------------------------------------------------
-- GROUP 3: VOUCHERS, CAMPAIGNS, SEGMENT GROUPS (created before orders)
-- ---------------------------------------------------------------------

CREATE TABLE vouchers (
  voucher_id bigserial PRIMARY KEY,
  code varchar(50) NOT NULL UNIQUE,
  discount_type varchar(20) NOT NULL,
  discount_value decimal(14,2) NOT NULL,
  min_order_value decimal(14,0) NOT NULL DEFAULT 0,
  max_discount decimal(14,0),
  min_tier_id int REFERENCES membership_tiers (tier_id),
  redeem_points int,
  max_uses int NOT NULL,
  used_count int NOT NULL DEFAULT 0,
  start_at timestamptz NOT NULL,
  end_at timestamptz NOT NULL,
  status varchar(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE segment_groups (
  segment_group_id serial PRIMARY KEY,
  name varchar(50) NOT NULL UNIQUE,
  description text,
  suggested_voucher text
);

CREATE TABLE voucher_campaigns (
  campaign_id bigserial PRIMARY KEY,
  name varchar(150) NOT NULL,
  segment_group_id int NOT NULL REFERENCES segment_groups (segment_group_id),
  voucher_id bigint NOT NULL REFERENCES vouchers (voucher_id),
  created_by bigint NOT NULL REFERENCES users (user_id),
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE user_vouchers (
  user_voucher_id bigserial PRIMARY KEY,
  voucher_id bigint NOT NULL REFERENCES vouchers (voucher_id),
  user_id bigint NOT NULL REFERENCES users (user_id),
  source varchar(20) NOT NULL,
  campaign_id bigint REFERENCES voucher_campaigns (campaign_id),
  status varchar(20) NOT NULL DEFAULT 'UNUSED',
  issued_at timestamptz NOT NULL DEFAULT now(),
  used_at timestamptz
);

-- ---------------------------------------------------------------------
-- GROUP 4: ORDERS, PAYMENTS, WALLET AND POINT HISTORY
-- ---------------------------------------------------------------------

CREATE TABLE orders (
  order_id bigserial PRIMARY KEY,
  user_id bigint NOT NULL REFERENCES users (user_id),
  branch_id int NOT NULL REFERENCES branches (branch_id),
  fulfillment_type varchar(20) NOT NULL,
  address_id bigint REFERENCES delivery_addresses (address_id),
  subtotal decimal(14,0) NOT NULL,
  shipping_fee decimal(14,0) NOT NULL DEFAULT 0,
  voucher_discount decimal(14,0) NOT NULL DEFAULT 0,
  wallet_used decimal(14,0) NOT NULL DEFAULT 0,
  -- [v2] so tien khach phai tra qua Zalo Checkout; dung de doi soat callback (NF11)
  payable_amount decimal(14,0)
    GENERATED ALWAYS AS (subtotal + shipping_fee - voucher_discount - wallet_used) STORED,
  user_voucher_id bigint REFERENCES user_vouchers (user_voucher_id),  -- [v2] bo UNIQUE cung, xem uq_orders_user_voucher_active
  status varchar(30) NOT NULL DEFAULT 'PENDING_PAYMENT',
  created_at timestamptz NOT NULL DEFAULT now(),
  paid_at timestamptz,
  completed_at timestamptz,                         -- [v2] dung cho RFM, cong diem, xet hang
  cancelled_at timestamptz                          -- [v2]
);

CREATE TABLE order_status_history (                  -- [v2]
  history_id bigserial PRIMARY KEY,
  order_id bigint NOT NULL REFERENCES orders (order_id),
  from_status varchar(30),
  to_status varchar(30) NOT NULL,
  changed_by bigint REFERENCES users (user_id),      -- NULL = he thong (callback, tac vu tu huy)
  changed_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE order_items (
  order_item_id bigserial PRIMARY KEY,
  order_id bigint NOT NULL REFERENCES orders (order_id),
  product_id bigint NOT NULL REFERENCES products (product_id),
  quantity int NOT NULL,
  unit_price decimal(14,0) NOT NULL,
  note varchar(255)
);

CREATE TABLE order_item_options (
  order_item_id bigint NOT NULL REFERENCES order_items (order_item_id),
  option_id int NOT NULL REFERENCES options (option_id),
  extra_price decimal(14,0) NOT NULL DEFAULT 0,
  PRIMARY KEY (order_item_id, option_id)
);

CREATE TABLE payments (
  payment_id bigserial PRIMARY KEY,
  order_id bigint NOT NULL REFERENCES orders (order_id),
  zalo_transaction_id varchar(100) NOT NULL UNIQUE,  -- chong xu ly trung callback
  amount decimal(14,0) NOT NULL,
  status varchar(20) NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE wallet_transactions (
  wallet_txn_id bigserial PRIMARY KEY,
  wallet_id bigint NOT NULL REFERENCES wallets (wallet_id),
  order_id bigint REFERENCES orders (order_id),
  type varchar(20) NOT NULL,                         -- REFUND (cong), PAYMENT (tru); amount luon > 0
  amount decimal(14,0) NOT NULL,
  balance_after decimal(14,0) NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE point_transactions (
  point_txn_id bigserial PRIMARY KEY,
  user_id bigint NOT NULL REFERENCES users (user_id),
  order_id bigint REFERENCES orders (order_id),
  type varchar(20) NOT NULL,                         -- EARN, REDEEM, REVERT
  points int NOT NULL,                               -- co dau: cong > 0, tru < 0
  created_at timestamptz NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- GROUP 5: SEGMENTS AND AUDIT
-- ---------------------------------------------------------------------

CREATE TABLE segment_runs (                          -- [v2] tach tu customer_segments de dat 3NF
  run_id serial PRIMARY KEY,
  run_at timestamptz NOT NULL DEFAULT now(),
  n_clusters int,
  silhouette decimal(5,4),
  davies_bouldin decimal(6,4)
);

CREATE TABLE customer_segments (
  customer_segment_id bigserial PRIMARY KEY,
  user_id bigint NOT NULL REFERENCES users (user_id),
  segment_group_id int NOT NULL REFERENCES segment_groups (segment_group_id),
  run_id int NOT NULL REFERENCES segment_runs (run_id),   -- [v2] thay run_number, run_at
  recency int NOT NULL,
  frequency int NOT NULL,
  monetary decimal(14,0) NOT NULL,
  UNIQUE (user_id, run_id)
);

CREATE TABLE audit_logs (
  log_id bigserial PRIMARY KEY,
  actor_id bigint REFERENCES users (user_id),        -- [v2] NULL = he thong
  entity_type varchar(50) NOT NULL,
  entity_id varchar(64),                             -- [v2] dong bi thay doi
  action varchar(30) NOT NULL,
  old_value text,
  new_value text,
  created_at timestamptz NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- CHECK CONSTRAINTS
-- ---------------------------------------------------------------------

-- Toan ven ti le/so tien (NF12)
ALTER TABLE wallets ADD CONSTRAINT chk_wallets_balance CHECK (balance >= 0);
ALTER TABLE vouchers ADD CONSTRAINT chk_vouchers_used_count CHECK (used_count >= 0 AND used_count <= max_uses);
ALTER TABLE vouchers ADD CONSTRAINT chk_vouchers_max_uses CHECK (max_uses > 0);
ALTER TABLE vouchers ADD CONSTRAINT chk_vouchers_value CHECK (discount_value > 0);
ALTER TABLE vouchers ADD CONSTRAINT chk_vouchers_dates CHECK (end_at > start_at);
ALTER TABLE branch_products ADD CONSTRAINT chk_branch_products_price CHECK (branch_price >= 0);
ALTER TABLE products ADD CONSTRAINT chk_products_price CHECK (base_price >= 0);
ALTER TABLE order_items ADD CONSTRAINT chk_order_items_quantity CHECK (quantity > 0);
ALTER TABLE orders ADD CONSTRAINT chk_orders_subtotal CHECK (subtotal >= 0);
ALTER TABLE orders ADD CONSTRAINT chk_orders_amounts
  CHECK (shipping_fee >= 0 AND voucher_discount >= 0 AND wallet_used >= 0
         AND voucher_discount <= subtotal AND payable_amount >= 0);
ALTER TABLE wallet_transactions ADD CONSTRAINT chk_wallet_txn_amount CHECK (amount > 0 AND balance_after >= 0);
ALTER TABLE payments ADD CONSTRAINT chk_payments_amount CHECK (amount >= 0);

-- Gia tri hop le cua cac cot trang thai/loai
ALTER TABLE users ADD CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE','INACTIVE'));
ALTER TABLE users ADD CONSTRAINT chk_users_identity CHECK (zalo_id IS NOT NULL OR phone IS NOT NULL);
ALTER TABLE branches ADD CONSTRAINT chk_branches_status CHECK (status IN ('ACTIVE','INACTIVE'));
ALTER TABLE products ADD CONSTRAINT chk_products_status CHECK (status IN ('ACTIVE','INACTIVE'));
ALTER TABLE vouchers ADD CONSTRAINT chk_vouchers_status CHECK (status IN ('ACTIVE','INACTIVE'));
ALTER TABLE vouchers ADD CONSTRAINT chk_vouchers_type CHECK (discount_type IN ('PERCENT','FIXED'));
ALTER TABLE user_vouchers ADD CONSTRAINT chk_user_vouchers_status CHECK (status IN ('UNUSED','USED','EXPIRED'));
ALTER TABLE user_vouchers ADD CONSTRAINT chk_user_vouchers_source CHECK (source IN ('REDEEM_POINTS','CAMPAIGN','TIER','ADMIN'));
ALTER TABLE orders ADD CONSTRAINT chk_orders_status
  CHECK (status IN ('PENDING_PAYMENT','PLACED','CONFIRMED','PREPARING','READY','DELIVERING','COMPLETED','CANCELLED','UNFULFILLABLE'));
ALTER TABLE orders ADD CONSTRAINT chk_orders_fulfillment
  CHECK (fulfillment_type IN ('PICKUP','DELIVERY')
         AND (fulfillment_type = 'PICKUP' OR address_id IS NOT NULL));
ALTER TABLE order_status_history ADD CONSTRAINT chk_osh_to_status
  CHECK (to_status IN ('PENDING_PAYMENT','PLACED','CONFIRMED','PREPARING','READY','DELIVERING','COMPLETED','CANCELLED','UNFULFILLABLE'));
ALTER TABLE payments ADD CONSTRAINT chk_payments_status CHECK (status IN ('PENDING','SUCCESS','FAILED'));
ALTER TABLE wallet_transactions ADD CONSTRAINT chk_wallet_txn_type CHECK (type IN ('REFUND','PAYMENT'));
ALTER TABLE point_transactions ADD CONSTRAINT chk_point_txn_type CHECK (type IN ('EARN','REDEEM','REVERT'));
ALTER TABLE audit_logs ADD CONSTRAINT chk_audit_action CHECK (action IN ('CREATE','UPDATE','DELETE','STATUS_CHANGE'));

-- ---------------------------------------------------------------------
-- INDEXES (NF05)
-- ---------------------------------------------------------------------

-- [v2] Voucher chi bi rang buoc 1 lan tren don con hieu luc; don da huy duoc phep dung lai voucher
CREATE UNIQUE INDEX uq_orders_user_voucher_active ON orders (user_voucher_id)
  WHERE user_voucher_id IS NOT NULL AND status NOT IN ('CANCELLED','UNFULFILLABLE');

-- [v2] Moi khach chi co 1 dia chi mac dinh dang hoat dong
CREATE UNIQUE INDEX uq_delivery_addresses_default ON delivery_addresses (user_id)
  WHERE is_default AND is_active;

-- Don hang
CREATE INDEX idx_orders_branch_status_created ON orders (branch_id, status, created_at);
CREATE INDEX idx_orders_user_created ON orders (user_id, created_at);
CREATE INDEX idx_orders_pending ON orders (created_at) WHERE status = 'PENDING_PAYMENT';      -- tac vu tu huy don qua han (NF19)
CREATE INDEX idx_orders_completed ON orders (completed_at) WHERE status = 'COMPLETED';        -- RFM, thong ke
CREATE INDEX idx_order_status_history_order ON order_status_history (order_id, changed_at);
CREATE INDEX idx_order_items_order ON order_items (order_id);
CREATE INDEX idx_order_items_product ON order_items (product_id);                              -- goi y, mon ban chay
CREATE INDEX idx_payments_order ON payments (order_id);

-- Vi, diem, voucher
CREATE INDEX idx_wallet_transactions_wallet ON wallet_transactions (wallet_id, created_at);
CREATE INDEX idx_point_transactions_user ON point_transactions (user_id, created_at);
CREATE INDEX idx_user_vouchers_user_status ON user_vouchers (user_id, status);
CREATE INDEX idx_user_vouchers_campaign ON user_vouchers (campaign_id);

-- Phan khuc, audit
CREATE INDEX idx_customer_segments_run_group ON customer_segments (run_id, segment_group_id);
CREATE INDEX idx_audit_entity ON audit_logs (entity_type, entity_id, created_at);

-- ---------------------------------------------------------------------
-- DU LIEU KHOI TAO (gia tri mau - chinh lai cho phu hop de tai)
-- ---------------------------------------------------------------------

INSERT INTO roles (name) VALUES ('CUSTOMER'), ('STAFF'), ('MANAGER'), ('OWNER')
  ON CONFLICT (name) DO NOTHING;

INSERT INTO membership_tiers (name, spending_threshold, point_multiplier, benefits) VALUES
  ('Dong',     0,        1.00, 'Hang mac dinh'),
  ('Bac',      2000000,  1.20, 'He so diem 1.2'),
  ('Vang',     5000000,  1.50, 'He so diem 1.5'),
  ('Kim cuong',10000000, 2.00, 'He so diem 2.0')
  ON CONFLICT (name) DO NOTHING;

INSERT INTO segment_groups (name, description, suggested_voucher) VALUES
  ('Khach gia tri cao',  'Mua gan day, thuong xuyen, chi nhieu',          'Uu dai rieng, tri an'),
  ('Khach trung thanh',  'Mua deu, chi vua',                              'Voucher tich luy'),
  ('Khach moi',          'It don, moi mua',                               'Voucher chao mung, khuyen khich don thu hai'),
  ('Khach sap roi bo',   'Tung mua nhieu nhung lau chua quay lai',        'Voucher quay lai co thoi han'),
  ('Khach da roi bo',    'Rat lau khong mua',                             'Voucher manh mot lan hoac khong tac dong')
  ON CONFLICT (name) DO NOTHING;
