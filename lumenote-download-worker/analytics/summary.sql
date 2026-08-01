SELECT 'download_starts_total' AS metric, COUNT(*) AS value
FROM download_events
UNION ALL
SELECT 'install_activations_total', COUNT(*)
FROM app_installs
UNION ALL
SELECT 'active_devices_24h', COUNT(*)
FROM app_installs
WHERE last_seen_ms >= unixepoch('now', '-1 day') * 1000
UNION ALL
SELECT 'active_devices_30d', COUNT(*)
FROM app_installs
WHERE last_seen_ms >= unixepoch('now', '-30 days') * 1000;

SELECT
  current_version_name AS version,
  current_version_code AS version_code,
  COUNT(*) AS installations,
  SUM(last_seen_ms >= unixepoch('now', '-30 days') * 1000) AS active_30d
FROM app_installs
GROUP BY current_version_name, current_version_code
ORDER BY current_version_code DESC;
