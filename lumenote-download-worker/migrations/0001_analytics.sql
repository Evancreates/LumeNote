CREATE TABLE IF NOT EXISTS app_installs (
  install_id TEXT PRIMARY KEY,
  first_seen_ms INTEGER NOT NULL,
  last_seen_ms INTEGER NOT NULL,
  first_version_name TEXT NOT NULL,
  first_version_code INTEGER NOT NULL,
  current_version_name TEXT NOT NULL,
  current_version_code INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_app_installs_last_seen
  ON app_installs(last_seen_ms);

CREATE INDEX IF NOT EXISTS idx_app_installs_current_version
  ON app_installs(current_version_code);

CREATE TABLE IF NOT EXISTS download_events (
  event_id TEXT PRIMARY KEY,
  created_at_ms INTEGER NOT NULL,
  apk_name TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_download_events_created_at
  ON download_events(created_at_ms);

CREATE INDEX IF NOT EXISTS idx_download_events_apk
  ON download_events(apk_name);
