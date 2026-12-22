CREATE TABLE IF NOT EXISTS payment_orders (
  id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL,
  amount_atomic TEXT NOT NULL,
  currency TEXT NOT NULL DEFAULT 'USDT',
  network TEXT NOT NULL DEFAULT 'TRON',
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'paid', 'expired')),
  created_at INTEGER NOT NULL,
  expires_at INTEGER NOT NULL,
  tx_hash TEXT UNIQUE,
  license_id TEXT,
  processed_at INTEGER
);
CREATE INDEX IF NOT EXISTS idx_payment_orders_device ON payment_orders(device_id, created_at);
CREATE INDEX IF NOT EXISTS idx_payment_orders_status_expiry ON payment_orders(status, expires_at);
