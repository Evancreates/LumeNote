import assert from "node:assert/strict";
import test from "node:test";
import { dashboardHeaders, renderDashboard } from "../src/index.js";

const metrics = {
  download_total: 321,
  download_24h: 12,
  download_30d: 210,
  install_total: 88,
  installs_24h: 3,
  installs_30d: 52,
  active_24h: 19,
  active_30d: 61,
};

test("renders all aggregate metrics and version rows", () => {
  const html = renderDashboard(
    metrics,
    [{
      version_name: "1.0.25",
      version_code: 27,
      installations: 88,
      new_24h: 3,
      new_30d: 52,
      active_24h: 19,
      active_30d: 61,
      last_seen_ms: 1_785_585_600_000,
    }],
    1_785_585_600_000,
  );

  assert.match(html, /累计下载开始/);
  assert.match(html, />321</);
  assert.match(html, /累计安装激活/);
  assert.match(html, />88</);
  assert.match(html, /1\.0\.25/);
  assert.match(html, /每 5 分钟自动刷新/);
});

test("escapes database-backed version labels", () => {
  const html = renderDashboard(
    metrics,
    [{
      version_name: "<script>alert(1)</script>",
      version_code: 27,
      installations: 1,
      new_24h: 1,
      new_30d: 1,
      active_24h: 1,
      active_30d: 1,
      last_seen_ms: 1,
    }],
    1,
  );
  assert.doesNotMatch(html, /<script>alert/);
  assert.match(html, /&lt;script&gt;/);
});

test("sets private no-store and indexing protection headers", () => {
  const headers = dashboardHeaders("text/html; charset=utf-8");
  assert.equal(headers["Cache-Control"], "private, no-store, max-age=0");
  assert.match(headers["X-Robots-Tag"], /noindex/);
  assert.match(headers["Content-Security-Policy"], /default-src 'none'/);
  assert.equal(headers["Referrer-Policy"], "no-referrer");
});
