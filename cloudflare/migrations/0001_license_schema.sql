CREATE TABLE IF NOT EXISTS licenses (
  id TEXT PRIMARY KEY,
  key_hash TEXT NOT NULL UNIQUE,
  plan TEXT NOT NULL DEFAULT 'standard',
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'revoked')),
  created_at INTEGER NOT NULL,
  expires_at INTEGER,
  revoked_at INTEGER,
  bound_device_id TEXT,
  label TEXT,
  last_used_at INTEGER
);
CREATE INDEX IF NOT EXISTS idx_licenses_status_expiry ON licenses(status, expires_at);
CREATE INDEX IF NOT EXISTS idx_licenses_created ON licenses(created_at);

CREATE TABLE IF NOT EXISTS admin_access (
  id TEXT PRIMARY KEY,
  secret_hash TEXT NOT NULL,
  created_at INTEGER NOT NULL
);
