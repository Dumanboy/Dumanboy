CREATE TABLE IF NOT EXISTS payment_orders (
  tx_hash TEXT PRIMARY KEY,
  device_id TEXT NOT NULL,
  amount_raw TEXT NOT NULL,
  token_contract TEXT NOT NULL,
  recipient TEXT NOT NULL,
  block_number INTEGER NOT NULL,
  created_at INTEGER NOT NULL,
  license_id TEXT NOT NULL UNIQUE,
  FOREIGN KEY (license_id) REFERENCES licenses(id)
);
CREATE INDEX IF NOT EXISTS idx_payment_orders_device ON payment_orders(device_id, created_at);
