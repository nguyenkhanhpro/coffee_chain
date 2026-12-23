CREATE UNIQUE INDEX IF NOT EXISTS uq_wallet_txn_order_type
    ON wallet_transactions (order_id, type) WHERE order_id IS NOT NULL;