import assert from "node:assert/strict";
import test from "node:test";
import worker, {
  buildCorsHeaders,
  formatPreviewText,
  isValidId,
  parseFirestoreDoc,
  safeRemotePhotoUrl,
} from "./worker.js";

test("GET /health reports unconfigured cleanly without exposing secrets", async () => {
  const req = new Request("https://worker.example/health", { method: "GET" });
  const resp = await worker.fetch(req, {}, {});
  assert.equal(resp.status, 200);
  const body = await resp.json();
  assert.equal(body.status, "ok");
  assert.equal(body.service, "verdechat-notification-api");
  assert.equal(body.configured, false);
  assert.equal(body.kvConfigured, false);
});

test("POST /v1/notify rejects missing secrets with 503", async () => {
  const req = new Request("https://worker.example/v1/notify", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ conversationId: "chat_1", messageId: "m_1" }),
  });
  const resp = await worker.fetch(req, {}, {});
  assert.equal(resp.status, 503);
});

test("POST /v1/notify rejects missing bearer token with 401", async () => {
  const req = new Request("https://worker.example/v1/notify", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ conversationId: "chat_1", messageId: "m_1" }),
  });
  const resp = await worker.fetch(
    req,
    {
      FCM_PROJECT_ID: "test-proj",
      FCM_CLIENT_EMAIL: "svc@test-proj.iam.gserviceaccount.com",
      FCM_PRIVATE_KEY: "dummy-pem",
    },
    {}
  );
  assert.equal(resp.status, 401);
});

test("POST /v1/notify blocks disallowed browser origins", async () => {
  const req = new Request("https://worker.example/v1/notify", {
    method: "POST",
    headers: { Origin: "https://evil.example", "Content-Type": "application/json" },
    body: "{}",
  });
  const resp = await worker.fetch(
    req,
    { ALLOWED_ORIGINS: "https://app.verdechat.example" },
    {}
  );
  assert.equal(resp.status, 403);
});

test("isValidId enforces safe Firestore ID format", () => {
  assert.equal(isValidId("m_abc123DEF456"), true);
  assert.equal(isValidId("self_uid-123"), true);
  assert.equal(isValidId("../etc/passwd"), false);
  assert.equal(isValidId("a/b"), false);
  assert.equal(isValidId(""), false);
  assert.equal(isValidId("x".repeat(129)), false);
});

test("formatPreviewText handles message types and secret burn messages", () => {
  assert.equal(formatPreviewText("TEXT", "Hello!", true), "Secret message");
  assert.equal(formatPreviewText("IMAGE", "", false), "Photo");
  assert.equal(formatPreviewText("AUDIO", "", false), "Voice message");
  assert.equal(formatPreviewText("POLL", "Dinner?", false), "Poll: Dinner?");
  assert.equal(formatPreviewText("TEXT", "Hey there", false), "Hey there");
});

test("safeRemotePhotoUrl strips inline base64 data URLs", () => {
  assert.equal(safeRemotePhotoUrl("https://cdn.example.com/a.jpg"), "https://cdn.example.com/a.jpg");
  assert.equal(safeRemotePhotoUrl("data:image/png;base64,abc"), "");
  assert.equal(safeRemotePhotoUrl("javascript:alert(1)"), "");
});

test("parseFirestoreDoc decodes strings, arrays, maps, booleans, integers, timestamps", () => {
  const parsed = parseFirestoreDoc({
    fields: {
      senderId: { stringValue: "uid_1" },
      deletedForEveryone: { booleanValue: false },
      memberUids: { arrayValue: { values: [{ stringValue: "uid_1" }, { stringValue: "uid_2" }] } },
      memberNames: { mapValue: { fields: { uid_1: { stringValue: "Alice" } } } },
      createdAt: { timestampValue: "2027-01-01T00:00:00Z" },
      count: { integerValue: "3" },
    },
  });
  assert.deepEqual(parsed, {
    senderId: "uid_1",
    deletedForEveryone: false,
    memberUids: ["uid_1", "uid_2"],
    memberNames: { uid_1: "Alice" },
    createdAt: "2027-01-01T00:00:00Z",
    count: 3,
  });
});

test("buildCorsHeaders allows only configured origins", () => {
  const allowedReq = new Request("https://w.example/v1/notify", {
    headers: { Origin: "https://web.verdechat.app" },
  });
  const headers = buildCorsHeaders(allowedReq, {
    ALLOWED_ORIGINS: "https://web.verdechat.app, https://admin.verdechat.app",
  });
  assert.equal(headers["Access-Control-Allow-Origin"], "https://web.verdechat.app");
  assert.equal(headers.Vary, "Origin");
});
