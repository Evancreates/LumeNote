const DAY_MILLIS = 86_400_000;

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method !== "GET" && request.method !== "HEAD") {
      return new Response("Method Not Allowed", {
        status: 405,
        headers: { Allow: "GET, HEAD" },
      });
    }

    if (url.pathname === "/robots.txt") {
      return new Response("User-agent: *\nDisallow: /\n", {
        headers: dashboardHeaders("text/plain; charset=utf-8"),
      });
    }
    if (url.pathname === "/favicon.ico") {
      return new Response(null, {
        status: 204,
        headers: dashboardHeaders("image/x-icon"),
      });
    }
    if (url.pathname !== "/") {
      return new Response("Not Found", {
        status: 404,
        headers: dashboardHeaders("text/plain; charset=utf-8"),
      });
    }

    try {
      const [metrics, versions] = await loadDashboardData(env.ANALYTICS);
      const html = renderDashboard(metrics, versions, Date.now());
      return new Response(request.method === "HEAD" ? null : html, {
        headers: dashboardHeaders("text/html; charset=utf-8"),
      });
    } catch {
      return new Response(
        request.method === "HEAD"
          ? null
          : renderErrorPage(Date.now()),
        {
          status: 503,
          headers: dashboardHeaders("text/html; charset=utf-8"),
        },
      );
    }
  },
};

async function loadDashboardData(database) {
  if (!database) throw new Error("D1 binding unavailable");
  const oneDayAgo = Date.now() - DAY_MILLIS;
  const thirtyDaysAgo = Date.now() - 30 * DAY_MILLIS;

  const [metrics, versions] = await Promise.all([
    database.prepare(
      `SELECT
         (SELECT COUNT(*) FROM download_events) AS download_total,
         (SELECT COUNT(*) FROM download_events WHERE created_at_ms >= ?) AS download_24h,
         (SELECT COUNT(*) FROM download_events WHERE created_at_ms >= ?) AS download_30d,
         (SELECT COUNT(*) FROM app_installs) AS install_total,
         (SELECT COUNT(*) FROM app_installs WHERE first_seen_ms >= ?) AS installs_24h,
         (SELECT COUNT(*) FROM app_installs WHERE first_seen_ms >= ?) AS installs_30d,
         (SELECT COUNT(*) FROM app_installs WHERE last_seen_ms >= ?) AS active_24h,
         (SELECT COUNT(*) FROM app_installs WHERE last_seen_ms >= ?) AS active_30d`,
    )
      .bind(
        oneDayAgo,
        thirtyDaysAgo,
        oneDayAgo,
        thirtyDaysAgo,
        oneDayAgo,
        thirtyDaysAgo,
      )
      .first(),
    database.prepare(
      `SELECT
         current_version_name AS version_name,
         current_version_code AS version_code,
         COUNT(*) AS installations,
         SUM(first_seen_ms >= ?) AS new_24h,
         SUM(first_seen_ms >= ?) AS new_30d,
         SUM(last_seen_ms >= ?) AS active_24h,
         SUM(last_seen_ms >= ?) AS active_30d,
         MAX(last_seen_ms) AS last_seen_ms
       FROM app_installs
       GROUP BY current_version_name, current_version_code
       ORDER BY current_version_code DESC`,
    )
      .bind(oneDayAgo, thirtyDaysAgo, oneDayAgo, thirtyDaysAgo)
      .all(),
  ]);

  return [metrics || emptyMetrics(), versions.results || []];
}

export function renderDashboard(metrics, versions, generatedAt) {
  const cards = [
    ["累计下载开始", metrics.download_total, "有效完整 GET 或从 byte 0 开始的下载"],
    ["最近 24 小时下载", metrics.download_24h, "不包含 HEAD、验收探针和续传片段"],
    ["最近 30 日下载", metrics.download_30d, "同一用户重复下载可能重复计数"],
    ["累计安装激活", metrics.install_total, "安装后首次成功打开并上报"],
    ["最近 24 小时新增", metrics.installs_24h, "首次激活发生在最近 24 小时"],
    ["最近 30 日新增", metrics.installs_30d, "首次激活发生在最近 30 日"],
    ["最近 24 小时活跃", metrics.active_24h, "最近 24 小时内成功上报的安装实例"],
    ["最近 30 日活跃", metrics.active_30d, "当前活跃安装量的主要参考口径"],
  ];

  const cardHtml = cards.map(([label, value, note]) => `
    <article class="metric-card">
      <p>${escapeHtml(label)}</p>
      <strong>${formatNumber(value)}</strong>
      <small>${escapeHtml(note)}</small>
    </article>`).join("");

  const versionRows = versions.length === 0
    ? `<tr><td colspan="8" class="empty">暂时还没有安装激活数据</td></tr>`
    : versions.map((version) => `
      <tr>
        <td><strong>${escapeHtml(version.version_name)}</strong></td>
        <td>${formatNumber(version.version_code)}</td>
        <td>${formatNumber(version.installations)}</td>
        <td>${formatNumber(version.new_24h)}</td>
        <td>${formatNumber(version.new_30d)}</td>
        <td>${formatNumber(version.active_24h)}</td>
        <td>${formatNumber(version.active_30d)}</td>
        <td>${formatDateTime(version.last_seen_ms)}</td>
      </tr>`).join("");

  return `<!doctype html>
<html lang="zh-CN">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1" />
    <meta name="robots" content="noindex,nofollow,noarchive,nosnippet" />
    <meta http-equiv="refresh" content="300" />
    <meta name="theme-color" content="#090d1b" />
    <title>LumeNote 数据概览</title>
    <style>${dashboardStyles()}</style>
  </head>
  <body>
    <main>
      <header>
        <div>
          <p class="eyebrow">LUMENOTE · PRIVATE ANALYTICS</p>
          <h1>发布数据概览</h1>
          <p class="subtitle">匿名聚合数据 · 每 5 分钟自动刷新</p>
        </div>
        <div class="status"><i></i>服务正常</div>
      </header>

      <section class="metrics" aria-label="核心指标">${cardHtml}</section>

      <section class="panel">
        <div class="panel-heading">
          <div>
            <p class="eyebrow">VERSION BREAKDOWN</p>
            <h2>各版本安装与活跃</h2>
          </div>
          <span>更新时间：${formatDateTime(generatedAt)}</span>
        </div>
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>版本</th>
                <th>Code</th>
                <th>安装量</th>
                <th>24h 新增</th>
                <th>30d 新增</th>
                <th>24h 活跃</th>
                <th>30d 活跃</th>
                <th>最近活跃</th>
              </tr>
            </thead>
            <tbody>${versionRows}</tbody>
          </table>
        </div>
      </section>

      <footer>
        <span>统计仅包含随机安装实例、版本和服务器时间戳</span>
        <span>不保存笔记内容、账号、IP 或设备硬件标识</span>
      </footer>
    </main>
  </body>
</html>`;
}

function renderErrorPage(generatedAt) {
  return `<!doctype html><html lang="zh-CN"><head><meta charset="UTF-8" /><meta name="robots" content="noindex,nofollow" /><meta name="viewport" content="width=device-width,initial-scale=1" /><title>LumeNote 数据暂不可用</title><style>${dashboardStyles()}</style></head><body><main><section class="panel error"><p class="eyebrow">LUMENOTE ANALYTICS</p><h1>数据暂时不可用</h1><p>请稍后刷新。统计服务故障不会影响 APP、提醒或下载。</p><small>${formatDateTime(generatedAt)}</small></section></main></body></html>`;
}

export function dashboardHeaders(contentType) {
  return {
    "Content-Type": contentType,
    "Cache-Control": "private, no-store, max-age=0",
    "Content-Security-Policy":
      "default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'",
    "Permissions-Policy": "camera=(), microphone=(), geolocation=()",
    "Referrer-Policy": "no-referrer",
    "X-Content-Type-Options": "nosniff",
    "X-Frame-Options": "DENY",
    "X-Robots-Tag": "noindex, nofollow, noarchive, nosnippet",
  };
}

function emptyMetrics() {
  return {
    download_total: 0,
    download_24h: 0,
    download_30d: 0,
    install_total: 0,
    installs_24h: 0,
    installs_30d: 0,
    active_24h: 0,
    active_30d: 0,
  };
}

function formatNumber(value) {
  return Number(value || 0).toLocaleString("zh-CN");
}

function formatDateTime(value) {
  const timestamp = Number(value);
  if (!Number.isFinite(timestamp) || timestamp <= 0) return "—";
  return new Intl.DateTimeFormat("zh-CN", {
    timeZone: "Asia/Shanghai",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    hour12: false,
  }).format(new Date(timestamp));
}

function escapeHtml(value) {
  return String(value ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function dashboardStyles() {
  return `
    :root { color-scheme: dark; font-family: Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; background: #090d1b; color: #f5f7ff; }
    * { box-sizing: border-box; }
    body { margin: 0; min-height: 100vh; background: radial-gradient(circle at 10% 0%, #19214a 0, transparent 34rem), radial-gradient(circle at 95% 15%, #173c38 0, transparent 30rem), #090d1b; }
    main { width: min(1180px, calc(100% - 32px)); margin: 0 auto; padding: 52px 0 34px; }
    header { display: flex; align-items: flex-end; justify-content: space-between; gap: 24px; margin-bottom: 28px; }
    h1, h2, p { margin: 0; }
    h1 { margin-top: 8px; font-size: clamp(34px, 5vw, 58px); letter-spacing: -0.045em; }
    h2 { margin-top: 6px; font-size: 25px; letter-spacing: -0.025em; }
    .eyebrow { color: #9ca9d9; font-size: 12px; font-weight: 750; letter-spacing: .16em; }
    .subtitle { margin-top: 10px; color: #aeb7d3; }
    .status { display: flex; align-items: center; gap: 9px; padding: 10px 14px; border: 1px solid #2b355c; border-radius: 999px; background: #11172bbb; color: #cbd4ef; font-size: 13px; }
    .status i { width: 8px; height: 8px; border-radius: 50%; background: #61e6ac; box-shadow: 0 0 16px #61e6ac; }
    .metrics { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
    .metric-card, .panel { border: 1px solid #252f54; background: linear-gradient(145deg, #141a31e8, #0f1428e8); box-shadow: 0 20px 50px #03050d55; }
    .metric-card { min-height: 172px; padding: 22px; border-radius: 20px; display: flex; flex-direction: column; }
    .metric-card p { color: #b5bfdf; font-size: 14px; }
    .metric-card strong { margin: 15px 0 12px; font-size: clamp(34px, 4vw, 48px); letter-spacing: -.045em; color: #fff; }
    .metric-card small { margin-top: auto; color: #7884aa; line-height: 1.45; }
    .panel { margin-top: 20px; border-radius: 24px; overflow: hidden; }
    .panel-heading { display: flex; align-items: flex-end; justify-content: space-between; gap: 20px; padding: 24px 26px; border-bottom: 1px solid #252f54; }
    .panel-heading > span { color: #7f8caf; font-size: 12px; }
    .table-wrap { overflow-x: auto; }
    table { width: 100%; border-collapse: collapse; min-width: 900px; }
    th, td { padding: 16px 18px; border-bottom: 1px solid #202947; text-align: right; white-space: nowrap; }
    th:first-child, td:first-child { text-align: left; padding-left: 26px; }
    th { color: #8490b6; font-size: 11px; letter-spacing: .08em; text-transform: uppercase; font-weight: 700; }
    td { color: #cad2ea; font-size: 14px; }
    tbody tr:hover { background: #1b244155; }
    tbody tr:last-child td { border-bottom: 0; }
    td strong { color: #fff; }
    .empty { padding: 42px 20px; text-align: center !important; color: #7f8caf; }
    footer { display: flex; justify-content: space-between; gap: 20px; padding: 18px 2px 0; color: #657095; font-size: 11px; }
    .error { margin: 16vh auto 0; max-width: 680px; padding: 36px; }
    .error p:not(.eyebrow) { margin: 14px 0 24px; color: #aeb7d3; }
    .error small { color: #657095; }
    @media (max-width: 900px) { .metrics { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
    @media (max-width: 560px) { main { width: min(100% - 20px, 1180px); padding-top: 30px; } header, .panel-heading, footer { align-items: flex-start; flex-direction: column; } .metrics { grid-template-columns: 1fr; } .metric-card { min-height: 150px; } .panel-heading { padding: 20px; } }
  `;
}
