ALTER TABLE firmware_versions ADD COLUMN board TEXT NOT NULL DEFAULT 'esp32dev';
ALTER TABLE firmware_versions ADD COLUMN file_size INTEGER NOT NULL DEFAULT 0;
CREATE INDEX firmware_versions_board_created ON firmware_versions(board, created_at DESC);
CREATE TABLE firmware_update_history (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  device_id TEXT NOT NULL REFERENCES devices(id) ON DELETE CASCADE,
  version TEXT NOT NULL,
  status TEXT NOT NULL CHECK(status IN ('started','downloading','downloaded','installed_pending_validation','validated','failed')),
  detail TEXT,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX firmware_update_history_device_created ON firmware_update_history(device_id, created_at DESC);
CREATE TABLE app_versions (
  version TEXT PRIMARY KEY,
  version_code INTEGER NOT NULL,
  url TEXT NOT NULL,
  sha256 TEXT NOT NULL,
  release_notes TEXT NOT NULL DEFAULT '',
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX app_versions_created ON app_versions(created_at DESC);
