const ORIGIN = "https://lumenote.pages.dev";
const LANDING_PAGE = "https://lumenote.haiyne.cn/";
const CURRENT_APK = "LumeNote-1.0.24.apk";
const RELEASE_CACHE_BUSTER = "1.0.24";
const VERSIONED_APK = /^LumeNote-\d+\.\d+\.\d+\.apk$/;

export default {
  async fetch(request, env, context) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: corsHeaders(),
      });
    }

    if (request.method !== "GET" && request.method !== "HEAD") {
      return new Response("Method Not Allowed", {
        status: 405,
        headers: { Allow: "GET, HEAD, OPTIONS" },
      });
    }

    if (url.pathname === "/" || url.pathname === "") {
      return Response.redirect(LANDING_PAGE, 302);
    }

    const requestedName = decodeURIComponent(url.pathname.slice(1));
    if (requestedName === "LumeNote.apk") {
      return Response.redirect(
        `https://${url.host}/${CURRENT_APK}`,
        302,
      );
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
    "Access-Control-Allow-Methods": "GET, HEAD, OPTIONS",
    "Access-Control-Allow-Headers": "Range, If-Range",
    "Access-Control-Expose-Headers":
      "Accept-Ranges, Content-Length, Content-Range, ETag",
  };
}

function parseSingleRange(value, totalLength) {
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
