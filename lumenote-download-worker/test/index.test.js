import assert from "node:assert/strict";
import test from "node:test";
import {
  normalizeHeartbeat,
  parseSingleRange,
  shouldRecordDownload,
} from "../src/index.js";

test("normalizes a valid anonymous heartbeat", () => {
  assert.deepEqual(
    normalizeHeartbeat({
      installId: "F47AC10B-58CC-4372-A567-0E02B2C3D479",
      versionName: "1.0.25",
      versionCode: 27,
    }),
    {
      installId: "f47ac10b-58cc-4372-a567-0e02b2c3d479",
      versionName: "1.0.25",
      versionCode: 27,
    },
  );
});

test("rejects identifying or malformed heartbeat fields", () => {
  assert.equal(normalizeHeartbeat({ installId: "imei", versionName: "1.0.25", versionCode: 27 }), null);
  assert.equal(normalizeHeartbeat({ installId: "f47ac10b-58cc-4372-a567-0e02b2c3d479", versionName: "latest", versionCode: 27 }), null);
});

test("counts full downloads and ranges beginning at byte zero", () => {
  assert.equal(shouldRecordDownload(new Request("https://example.com/app.apk")), true);
  assert.equal(
    shouldRecordDownload(new Request("https://example.com/app.apk", { headers: { Range: "bytes=0-1048575" } })),
    true,
  );
  assert.equal(
    shouldRecordDownload(new Request("https://example.com/app.apk", { headers: { Range: "bytes=0-0" } })),
    false,
  );
  assert.equal(
    shouldRecordDownload(new Request("https://example.com/app.apk", { headers: { Range: "bytes=1048576-" } })),
    false,
  );
});

test("parses valid single ranges", () => {
  assert.deepEqual(parseSingleRange("bytes=0-0", 10), { start: 0, end: 0 });
  assert.deepEqual(parseSingleRange("bytes=5-", 10), { start: 5, end: 9 });
  assert.deepEqual(parseSingleRange("bytes=-3", 10), { start: 7, end: 9 });
  assert.equal(parseSingleRange("bytes=10-11", 10), null);
});
