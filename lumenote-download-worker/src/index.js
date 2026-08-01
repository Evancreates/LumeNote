const ORIGIN = "https://lumenote.pages.dev";
const LANDING_PAGE = "https://lumenote.haiyne.cn/";
const CURRENT_APK = "LumeNote-1.0.25.apk";
const RELEASE_CACHE_BUSTER = "1.0.25";
const HEARTBEAT_PATH = "/analytics/heartbeat";
const VERSIONED_APK = /^LumeNote-\d+\.\d+\.\d+\.apk$/;
const INSTALL_ID = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const VERSION_NAME = /^\d+\.\d+\.\d+(?:[-+][0-9A-Za-z.-]+)?$/;

export default {
  async fetch(request, env, context) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: corsHeaders(),
      });
    }

    if (url.pathname === HEARTBEAT_PATH) {
      return handleHeartbeat(request, env);
    }

    if (request.method !== "GET" && request.method !== "HEAD") {
      return new Response("Method Not Allowed", {
        status: 405,
        headers: { Allow: "GET, HEAD, POST, OPTIONS" },
      });
    }

    if (url.pathname === "/" || url.pathname === "") {
      return Response.redirect(LANDING_PAGE, 302);
    }

    const requestedName = decodeURIComponent(url.pathname.slice(1));
    if (requestedName === "LumeNote.apk") {
      return new Response(null, {
        status: 302,
        headers: {
          Location: `https://${url.host}/${CURRENT_APK}`,
          "Cache-Control": "no-store",
        },
      });
    }
    if (!VERSIONED_APK.test(requestedName)) {
      return new Response("Not Found", { status: 404 });
    }

    // APKs are immutable by filename. The release key also prevents an edge
    // cache populated by an earlier draft of the same filename from surviving
    // a production publication.
    const originUrl = `${ORIGIN}/downloads/${encodeURIComponent(requestedName)}?release=${RELEASE_CACHE_BUSTER}`;
    const asset = await getCachedAsset(originUrl, context);
    if (!asset.ok) {
      return new Response("Not Found", { status: asset.status });
    }

    const totalLength = Number(asset.headers.get("Content-Length"));
    if (!Number.isSafeInteger(totalLength) || totalLength <= 0) {
      return new Response("Origin asset has no valid length", { status: 502 });
    }

    if (shouldRecordDownload(request)) {
      context.waitUntil(recordDownloadStart(env, requestedName).catch(() => {}));
    }

    const headers = downloadHeaders(asset.headers, requestedName);
    if (request.method === "HEAD") {
      headers.set("Content-Length", String(totalLength));
      return new Response(null, { status: 200, headers });
    }

    const rangeHeader = request.headers.get("Range");
    if (!rangeHeader) {
      headers.set("Content-Length", String(totalLength));
      return new Response(asset.body, { status: 200, headers });
    }

    const range = parseSingleRange(rangeHeader, totalLength);
    if (!range) {
      headers.set("Content-Range", `bytes */${totalLength}`);
      headers.set("Content-Length", "0");
      return new Response(null, { status: 416, headers });
    }

    const completeAsset = await asset.arrayBuffer();
    const partialAsset = completeAsset.slice(range.start, range.end + 1);
    headers.set(
      "Content-Range",
      `bytes ${range.start}-${range.end}/${totalLength}`,
    );
    headers.set("Content-Length", String(partialAsset.byteLength));
    return new Response(partialAsset, { status: 206, headers });
  },
};

async function handleHeartbeat(request, env) {
  if (request.method !== "POST") {
    return new Response("Method Not Allowed", {
      status: 405,
      headers: { Allow: "POST, OPTIONS" },
    });
  }
  if (!env.ANALYTICS) {
    return new Response("Analytics unavailable", { status: 503 });
  }

  const contentType = request.headers.get("Content-Type") || "";
  if (!contentType.toLowerCase().startsWith("application/json")) {
    return new Response("Unsupported Media Type", { status: 415 });
  }

  const body = await request.text();
  if (body.length === 0 || body.length > 1024) {
    return new Response("Invalid payload", { status: 400 });
  }

  let payload;
  try {
    payload = JSON.parse(body);
  } catch {
    return new Response("Invalid JSON", { status: 400 });
  }

  const heartbeat = normalizeHeartbeat(payload);
  if (!heartbeat) {
    return new Response("Invalid payload", { status: 400 });
  }

  const now = Date.now();
  await env.ANALYTICS.prepare(
    `INSERT INTO app_installs (
       install_id,
       first_seen_ms,
       last_seen_ms,
       first_version_name,
       first_version_code,
       current_version_name,
       current_version_code
     ) VALUES (?, ?, ?, ?, ?, ?, ?)
     ON CONFLICT(install_id) DO UPDATE SET
       last_seen_ms = excluded.last_seen_ms,
       current_version_name = excluded.current_version_name,
       current_version_code = excluded.current_version_code`,
  )
    .bind(
      heartbeat.installId,
      now,
      now,
      heartbeat.versionName,
      heartbeat.versionCode,
      heartbeat.versionName,
      heartbeat.versionCode,
    )
    .run();

  return new Response(null, {
    status: 204,
    headers: {
      ...corsHeaders(),
      "Cache-Control": "no-store",
    },
  });
}

async function recordDownloadStart(env, apkName) {
  if (!env.ANALYTICS) return;
  await env.ANALYTICS.prepare(
    `INSERT INTO download_events (event_id, created_at_ms, apk_name)
     VALUES (?, ?, ?)`,
  )
    .bind(crypto.randomUUID(), Date.now(), apkName)
    .run();
}

async function getCachedAsset(originUrl, context) {
  const cache = caches.default;
  const cacheKey = new Request(originUrl, { method: "GET" });
  const cached = await cache.match(cacheKey);
  if (cached) return cached;

  const response = await fetch(originUrl, {
    cf: {
      cacheEverything: true,
      cacheTtl: 31_536_000,
    },
  });
  if (!response.ok) return response;

  const headers = new Headers(response.headers);
  headers.set("Cache-Control", "public, max-age=31536000, immutable");
  const normalized = new Response(response.body, {
    status: 200,
    headers,
  });
  context.waitUntil(cache.put(cacheKey, normalized.clone()));
  return normalized;
}

function downloadHeaders(originHeaders, filename) {
  const headers = new Headers(corsHeaders());
  headers.set(
    "Content-Type",
    originHeaders.get("Content-Type") ||
      "application/vnd.android.package-archive",
  );
  headers.set("Content-Disposition", `attachment; filename="${filename}"`);
  headers.set("Accept-Ranges", "bytes");
  headers.set("Cache-Control", "public, max-age=31536000, immutable");
  headers.set("X-Content-Type-Options", "nosniff");
  const etag = originHeaders.get("ETag");
  if (etag) headers.set("ETag", etag);
  return headers;
}

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, HEAD, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Range, If-Range",
    "Access-Control-Expose-Headers":
      "Accept-Ranges, Content-Length, Content-Range, ETag",
  };
}

export function normalizeHeartbeat(payload) {
  if (!payload || typeof payload !== "object" || Array.isArray(payload)) {
    return null;
  }

  const installId = String(payload.installId || "").trim().toLowerCase();
  const versionName = String(payload.versionName || "").trim();
  const versionCode = Number(payload.versionCode);
  if (
    !INSTALL_ID.test(installId) ||
    !VERSION_NAME.test(versionName) ||
    !Number.isSafeInteger(versionCode) ||
    versionCode <= 0 ||
    versionCode > 2_147_483_647
  ) {
    return null;
  }
  return { installId, versionName, versionCode };
}

export function shouldRecordDownload(request) {
  if (request.method !== "GET") return false;
  const range = request.headers.get("Range");
  if (!range) return true;
  const match = /^bytes=0-(\d*)$/.exec(range.trim());
  if (!match) return false;
  return match[1] === "" || Number(match[1]) > 0;
}

export function parseSingleRange(value, totalLength) {
  const match = /^bytes=(\d*)-(\d*)$/.exec(value.trim());
  if (!match || (!match[1] && !match[2])) return null;

  let start;
  let end;
  if (!match[1]) {
    const suffixLength = Number(match[2]);
    if (!Number.isSafeInteger(suffixLength) || suffixLength <= 0) return null;
    start = Math.max(totalLength - suffixLength, 0);
    end = totalLength - 1;
  } else {
    start = Number(match[1]);
    end = match[2] ? Number(match[2]) : totalLength - 1;
    if (
      !Number.isSafeInteger(start) ||
      !Number.isSafeInteger(end) ||
      start < 0 ||
      start >= totalLength ||
      end < start
    ) {
      return null;
    }
    end = Math.min(end, totalLength - 1);
  }

  return { start, end };
}
