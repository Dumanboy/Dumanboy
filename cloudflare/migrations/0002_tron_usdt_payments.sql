-- One payment transaction may issue one 30-day BULLX license for one device only.
CREATE TABLE IF NOT EXISTS payments (
  tx_id TEXT PRIMARY KEY,
  device_id TEXT NOT NULL,
  license_id TEXT NOT NULL UNIQUE,
  encrypted_activation_key TEXT NOT NULL,
  amount_base_units TEXT NOT NULL CHECK (amount_base_units = '100000000'),
  token_contract TEXT NOT NULL,
  recipient TEXT NOT NULL,
  created_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_payments_device_created
  ON payments(device_id, created_at);
