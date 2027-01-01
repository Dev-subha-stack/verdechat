/**
 * VerdeChat Notification API — Cloudflare Workers (Free Plan) + FCM HTTP v1 + Firestore REST
 *
 * Security & Free-Plan guarantees:
 * - Zero Firebase Admin SDK dependencies (pure Web Crypto RS256 + Fetch API).
 * - Never trusts client-supplied recipient UIDs or FCM tokens.
 * - Verifies Firebase Auth ID token (RS256 signature, iss, aud, exp, iat, sub).
 * - Verifies sender actually authored the message and belongs to the conversation in Firestore.
 * - Caches Google public JWKS, imported RSA signing key, and OAuth 2.0 access token per isolate
 *   to stay well within Cloudflare Workers Free Plan CPU limits.
 * - Idempotency & per-user rate limiting via in-memory bounded caches (+ optional NOTIFY_KV).
 * - Logs only event types, status codes, and counts — never message contents, tokens, or secrets.
 */

const GOOGLE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const GOOGLE_TOKEN_URL = "https://oauth2.googleapis.com/token";
const DEFAULT_DATABASE_ID =
  "ai-studio-android-verdecha-a94d4d17-a7bd-47f7-ab92-0a340796473b";
const ID_REGEX = /^[A-Za-z0-9_-]{1,128}$/;
const MAX_BODY_BYTES = 8 * 1024;
const MAX_MEM_IDEMPOTENCY = 1000;
const IDEMPOTENCY_TTL_MS = 24 * 60 * 60 * 1000;
const OAUTH_SCOPES = [
  "https://www.googleapis.com/auth/datastore",
  "https://www.googleapis.com/auth/firebase.messaging",
].join(" ");
const STALE_FCM_ERRORS = new Set(["UNREGISTERED", "SENDER_ID_MISMATCH"]);

// Per-isolate caches to keep CPU time tiny on Cloudflare Workers Free Plan
let cachedJwks = null;
let cachedJwksExpMs = 0;
let cachedImportedKey = null;
let cachedImportedKeyPem = "";
let cachedAccessToken = null;
let cachedAccessTokenExpMs = 0;
let cachedAccessTokenScopeKey = "";
const memoryIdempotency = new Map(); // key -> expiresAtMs
const memoryRateWindow = new Map(); // uid -> { windowStartMs, count }

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    const cors = buildCorsHeaders(request, env);

    if (request.method === "OPTIONS") {
      if (request.headers.get("Origin") && !cors["Access-Control-Allow-Origin"]) {
        return new Response(null, { status: 403 });
      }
      return new Response(null, { status: 204, headers: cors });
    }

    if (url.pathname === "/health") {
      if (request.method !== "GET") {
        return jsonResponse({ error: "method_not_allowed" }, 405, cors);
      }
      const configured = Boolean(
        cleanString(env.FCM_PROJECT_ID) &&
          cleanString(env.FCM_CLIENT_EMAIL) &&
          cleanString(env.FCM_PRIVATE_KEY)
      );
      return jsonResponse(
        {
          status: "ok",
          service: "verdechat-notification-api",
          configured,
          databaseConfigured: Boolean(cleanString(env.FIRESTORE_DATABASE_ID) || DEFAULT_DATABASE_ID),
          kvConfigured: Boolean(env.NOTIFY_KV),
          timestamp: new Date().toISOString(),
        },
        200,
        cors
      );
    }

    if (url.pathname !== "/v1/notify") {
      return jsonResponse({ error: "not_found" }, 404, cors);
    }

    if (request.method !== "POST") {
      return jsonResponse({ error: "method_not_allowed" }, 405, cors);
    }

    if (request.headers.get("Origin") && !cors["Access-Control-Allow-Origin"]) {
      return jsonResponse({ error: "origin_not_allowed" }, 403, cors);
    }

    const projectId = cleanString(env.FCM_PROJECT_ID);
    const clientEmail = cleanString(env.FCM_CLIENT_EMAIL);
    const privateKeyPem = cleanString(env.FCM_PRIVATE_KEY);
    const databaseId = cleanString(env.FIRESTORE_DATABASE_ID) || DEFAULT_DATABASE_ID;

    if (!projectId || !clientEmail || !privateKeyPem) {
      console.error("Missing required Worker secrets (FCM_PROJECT_ID/FCM_CLIENT_EMAIL/FCM_PRIVATE_KEY)");
      return jsonResponse({ error: "server_not_configured" }, 503, cors);
    }

    // 1. Verify Firebase Auth ID token
    const authHeader = request.headers.get("Authorization") || "";
    if (!authHeader.startsWith("Bearer ")) {
      return jsonResponse({ error: "unauthorized", message: "Missing bearer token" }, 401, cors);
    }
    const idToken = authHeader.slice(7).trim();
    let claims;
    try {
      claims = await verifyFirebaseIdToken(idToken, projectId);
    } catch (err) {
      console.warn("ID token verification failed:", err.message);
      return jsonResponse({ error: "unauthorized", message: "Invalid or expired ID token" }, 401, cors);
    }
    const senderUid = claims.sub;

    // 2. Enforce per-sender rate limit
    const maxPerMin = Math.min(Math.max(Number(env.MAX_REQUESTS_PER_MINUTE) || 45, 5), 200);
    const allowed = await checkRateLimit(env, senderUid, maxPerMin);
    if (!allowed) {
      return jsonResponse(
        { error: "rate_limited", message: "Too many notification requests" },
        429,
        { ...cors, "Retry-After": "30" }
      );
    }

    // 3. Parse & strictly validate body
    let body;
    try {
      const contentLength = Number(request.headers.get("Content-Length") || "0");
      if (contentLength > MAX_BODY_BYTES) {
        return jsonResponse({ error: "payload_too_large" }, 413, cors);
      }
      const rawText = await request.text();
      if (rawText.length > MAX_BODY_BYTES) {
        return jsonResponse({ error: "payload_too_large" }, 413, cors);
      }
      body = JSON.parse(rawText);
    } catch {
      return jsonResponse({ error: "invalid_json" }, 400, cors);
    }

    const reqType = cleanString(body?.type || "message").toLowerCase();
    if (!["message", "call_start", "call_end"].includes(reqType)) {
      return jsonResponse({ error: "invalid_request", message: "Unsupported type" }, 400, cors);
    }

    try {
      if (reqType === "message") {
        const conversationId = cleanString(body?.conversationId);
        const messageId = cleanString(body?.messageId);
        if (!isValidId(conversationId) || !isValidId(messageId)) {
          return jsonResponse(
            { error: "invalid_request", message: "Invalid conversationId or messageId" },
            400,
            cors
          );
        }

        const idempKey = `msg:${conversationId}:${messageId}`;
        if (await isAlreadyProcessed(env, idempKey)) {
          return jsonResponse(
            { ok: true, duplicate: true, type: "message", sentCount: 0 },
            200,
            cors
          );
        }

        const accessToken = await getGoogleAccessToken(clientEmail, privateKeyPem);
        const result = await processMessageNotification({
          projectId,
          databaseId,
          accessToken,
          senderUid,
          conversationId,
          messageId,
          ctx,
        });

        if (result.markProcessed) {
          await markProcessed(env, idempKey);
        }
        return jsonResponse(result.body, result.status, cors);
      }

      // Call start / end notifications
      const sessionId = cleanString(body?.sessionId);
      if (!isValidId(sessionId)) {
        return jsonResponse(
          { error: "invalid_request", message: "Invalid sessionId" },
          400,
          cors
        );
      }

      const idempKey = `call:${reqType}:${sessionId}`;
      if (await isAlreadyProcessed(env, idempKey)) {
        return jsonResponse(
          { ok: true, duplicate: true, type: reqType, sentCount: 0 },
          200,
          cors
        );
      }

      const accessToken = await getGoogleAccessToken(clientEmail, privateKeyPem);
      const result = await processCallNotification({
        projectId,
        databaseId,
        accessToken,
        actorUid: senderUid,
        sessionId,
        eventType: reqType,
        ctx,
      });

      if (result.markProcessed) {
        await markProcessed(env, idempKey);
      }
      return jsonResponse(result.body, result.status, cors);
    } catch (err) {
      const code = err?.code || "internal_error";
      console.error("Notify error:", code, err?.status || "");
      const status = err?.retryable ? 503 : 500;
      return jsonResponse(
        { error: code, message: "Notification processing failed", retryable: Boolean(err?.retryable) },
        status,
        cors
      );
    }
  },
};

async function processMessageNotification({
  projectId,
  databaseId,
  accessToken,
  senderUid,
  conversationId,
  messageId,
  ctx,
}) {
  const [chatDoc, msgDoc] = await Promise.all([
    firestoreGetDoc(projectId, databaseId, accessToken, `chats/${conversationId}`),
    firestoreGetDoc(projectId, databaseId, accessToken, `chats/${conversationId}/messages/${messageId}`),
  ]);

  if (!chatDoc || !msgDoc) {
    return {
      status: 404,
      markProcessed: false,
      body: { error: "not_found", message: "Conversation or message not found" },
    };
  }

  const chat = parseFirestoreDoc(chatDoc);
  const msg = parseFirestoreDoc(msgDoc);

  // Strict authorization: sender must be a member AND must have authored this exact message
  const memberUids = Array.isArray(chat.memberUids)
    ? chat.memberUids.filter((u) => typeof u === "string" && u.length > 0)
    : [];
  if (!memberUids.includes(senderUid) || msg.senderId !== senderUid) {
    return {
      status: 403,
      markProcessed: false,
      body: { error: "forbidden", message: "Sender is not authorized for this message" },
    };
  }

  if (msg.deletedForEveryone === true) {
    return { status: 200, markProcessed: true, body: { ok: true, skipped: "deleted", sentCount: 0 } };
  }

  const messageType = String(msg.messageType || "TEXT").toUpperCase();
  if (messageType === "SYSTEM" || messageType === "CALL") {
    return { status: 200, markProcessed: true, body: { ok: true, skipped: "non_alert_type", sentCount: 0 } };
  }

  const requestStatus = String(chat.requestStatus || "ACCEPTED").toUpperCase();
  if (requestStatus === "DECLINED") {
    return { status: 200, markProcessed: true, body: { ok: true, skipped: "request_declined", sentCount: 0 } };
  }

  const mutedBy = new Set(Array.isArray(chat.mutedBy) ? chat.mutedBy : []);
  let recipients = memberUids.filter((uid) => uid !== senderUid && !mutedBy.has(uid));

  if (requestStatus === "PENDING") {
    const reqRecipient = cleanString(chat.requestRecipientUid);
    if (!reqRecipient || reqRecipient === senderUid || mutedBy.has(reqRecipient) || messageType !== "TEXT") {
      return { status: 200, markProcessed: true, body: { ok: true, skipped: "pending_filtered", sentCount: 0 } };
    }
    recipients = [reqRecipient];
  }

  if (recipients.length === 0) {
    return { status: 200, markProcessed: true, body: { ok: true, skipped: "no_recipients", sentCount: 0 } };
  }

  const memberNames = chat.memberNames && typeof chat.memberNames === "object" ? chat.memberNames : {};
  const isGroup = String(chat.chatType || "DIRECT").toUpperCase() !== "DIRECT";

  // Fetch sender's public profile for display name & remote HTTPS avatar
  const senderPubDoc = await firestoreGetDoc(
    projectId,
    databaseId,
    accessToken,
    `users_public/${senderUid}`
  ).catch(() => null);
  const senderPub = senderPubDoc ? parseFirestoreDoc(senderPubDoc) : {};
  const senderName = truncate(
    msg.senderName || memberNames[senderUid] || senderPub.displayName || "VerdeChat User",
    80
  );
  const senderPhotoUrl = isGroup
    ? safeRemotePhotoUrl(chat.avatarUrl)
    : safeRemotePhotoUrl(senderPub.photoUrl);
  const chatTitle = isGroup ? truncate(chat.title || "Group Chat", 80) : senderName;

  const messagePreview = truncate(formatPreviewText(messageType, msg.text, msg.burnAfterRead === true), 300);
  const timestampMs = toTimestampMs(msg.createdAt) || Date.now();
  const memberUidsJson = JSON.stringify(memberUids.slice(0, 50));

  let sentCount = 0;
  let failedCount = 0;
  let staleCount = 0;
  let hadRetryableError = false;

  await Promise.all(
    recipients.map(async (recipientUid) => {
      const recipientPrivateDoc = await firestoreGetDoc(
        projectId,
        databaseId,
        accessToken,
        `users/${recipientUid}`
      ).catch(() => null);
      const recipientPrivate = recipientPrivateDoc ? parseFirestoreDoc(recipientPrivateDoc) : {};
      const blocked = Array.isArray(recipientPrivate.blockedUids) ? recipientPrivate.blockedUids : [];
      if (blocked.includes(senderUid)) {
        return;
      }

      const tokenEntries = await listUserFcmTokens(projectId, databaseId, accessToken, recipientUid);
      if (tokenEntries.length === 0) return;

      const dataPayload =
        requestStatus === "PENDING"
          ? {
              type: "message_request",
              recipientUid: String(recipientUid),
              chatId: conversationId,
              messageId,
              senderId: senderUid,
              senderName,
              senderPhotoUrl,
              timestampMs: String(timestampMs),
            }
          : {
              type: "chat_message",
              recipientUid: String(recipientUid),
              chatId: conversationId,
              messageId,
              chatTitle,
              isGroup: String(isGroup),
              senderId: senderUid,
              senderName,
              senderPhotoUrl,
              messageType,
              messageText: messagePreview,
              memberUids: memberUidsJson.length <= 1200 ? memberUidsJson : "[]",
              timestampMs: String(timestampMs),
            };

      const sendStats = await sendFcmToTokens({
        projectId,
        databaseId,
        accessToken,
        recipientUid,
        tokenEntries,
        dataPayload,
        ttlSeconds: 86400 * 7,
        ctx,
      });
      sentCount += sendStats.sentCount;
      failedCount += sendStats.failedCount;
      staleCount += sendStats.staleCount;
      if (sendStats.hadRetryableError) hadRetryableError = true;
    })
  );

  // Only retry if nothing succeeded and a transient FCM error happened
  const shouldRetry = sentCount === 0 && hadRetryableError;
  console.log("message_notify_done", {
    type: requestStatus === "PENDING" ? "message_request" : "chat_message",
    recipients: recipients.length,
    sentCount,
    failedCount,
    staleCount,
    shouldRetry,
  });

  if (shouldRetry) {
    return {
      status: 503,
      markProcessed: false,
      body: { error: "fcm_temporary_failure", retryable: true, sentCount, failedCount },
    };
  }

  return {
    status: 200,
    markProcessed: true,
    body: { ok: true, type: "message", sentCount, failedCount, staleCount },
  };
}

async function processCallNotification({
  projectId,
  databaseId,
  accessToken,
  actorUid,
  sessionId,
  eventType,
  ctx,
}) {
  const sessionDoc = await firestoreGetDoc(
    projectId,
    databaseId,
    accessToken,
    `call_sessions/${sessionId}`
  );
  if (!sessionDoc) {
    return { status: 404, markProcessed: false, body: { error: "not_found" } };
  }
  const session = parseFirestoreDoc(sessionDoc);
  const callerUid = cleanString(session.callerUid);
  const calleeUid = cleanString(session.calleeUid);
  const memberUids = Array.isArray(session.memberUids) ? session.memberUids : [callerUid, calleeUid];

  if (!memberUids.includes(actorUid)) {
    return { status: 403, markProcessed: false, body: { error: "forbidden" } };
  }

  if (eventType === "call_start") {
    if (actorUid !== callerUid || String(session.status || "").toUpperCase() !== "RINGING") {
      return { status: 200, markProcessed: true, body: { ok: true, skipped: "not_ringing", sentCount: 0 } };
    }
    if (!calleeUid || calleeUid === callerUid) {
      return { status: 200, markProcessed: true, body: { ok: true, skipped: "invalid_callee", sentCount: 0 } };
    }
    const tokenEntries = await listUserFcmTokens(projectId, databaseId, accessToken, calleeUid);
    if (tokenEntries.length === 0) {
      return { status: 200, markProcessed: true, body: { ok: true, skipped: "no_tokens", sentCount: 0 } };
    }
    const stats = await sendFcmToTokens({
      projectId,
      databaseId,
      accessToken,
      recipientUid: calleeUid,
      tokenEntries,
      dataPayload: {
        type: "incoming_call",
        recipientUid: calleeUid,
        sessionId,
        callerUid,
        callerName: truncate(session.callerName || "VerdeChat", 80),
        callType: String(session.callType || "VOICE").toUpperCase(),
        timestampMs: String(toTimestampMs(session.createdAt) || Date.now()),
      },
      ttlSeconds: 60,
      ctx,
    });
    return {
      status: stats.sentCount === 0 && stats.hadRetryableError ? 503 : 200,
      markProcessed: !(stats.sentCount === 0 && stats.hadRetryableError),
      body: { ok: true, type: "call_start", ...stats },
    };
  }

  // call_end: notify the other participant(s) to dismiss ringing notification
  const targets = memberUids.filter((u) => u && u !== actorUid);
  let sentCount = 0;
  let failedCount = 0;
  let staleCount = 0;
  await Promise.all(
    targets.map(async (targetUid) => {
      const tokenEntries = await listUserFcmTokens(projectId, databaseId, accessToken, targetUid);
      if (tokenEntries.length === 0) return;
      const stats = await sendFcmToTokens({
        projectId,
        databaseId,
        accessToken,
        recipientUid: targetUid,
        tokenEntries,
        dataPayload: {
          type: "call_ended",
          recipientUid: targetUid,
          sessionId,
          status: String(session.status || "ENDED").toUpperCase(),
        },
        ttlSeconds: 30,
        ctx,
      });
      sentCount += stats.sentCount;
      failedCount += stats.failedCount;
      staleCount += stats.staleCount;
    })
  );
  return { status: 200, markProcessed: true, body: { ok: true, type: "call_end", sentCount, failedCount, staleCount } };
}

async function sendFcmToTokens({
  projectId,
  databaseId,
  accessToken,
  recipientUid,
  tokenEntries,
  dataPayload,
  ttlSeconds,
  ctx,
}) {
  const uniqueMap = new Map();
  for (const entry of tokenEntries) {
    if (entry.token.length >= 10) uniqueMap.set(entry.token, entry.docName);
  }
  const unique = Array.from(uniqueMap.entries());
  let sentCount = 0;
  let failedCount = 0;
  let staleCount = 0;
  let hadRetryableError = false;

  const fcmUrl = `https://fcm.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/messages:send`;
  const cleanupTasks = [];

  await Promise.all(
    unique.map(async ([token, docName]) => {
      try {
        const resp = await fetch(fcmUrl, {
          method: "POST",
          headers: {
            Authorization: `Bearer ${accessToken}`,
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            message: {
              token,
              data: dataPayload,
              android: {
                priority: "high",
                ttl: `${ttlSeconds}s`,
              },
            },
          }),
        });

        if (resp.ok) {
          sentCount += 1;
          return;
        }

        const errData = await resp.json().catch(() => null);
        const fcmCode = extractFcmErrorCode(errData);
        if (resp.status === 404 || STALE_FCM_ERRORS.has(fcmCode)) {
          staleCount += 1;
          if (docName) {
            cleanupTasks.push(
              firestoreDeleteDocByName(accessToken, docName).catch(() => {})
            );
          }
          return;
        }

        if (resp.status === 429 || resp.status >= 500) {
          hadRetryableError = true;
        }
        failedCount += 1;
        console.warn("fcm_send_failed", { status: resp.status, fcmCode });
      } catch {
        failedCount += 1;
        hadRetryableError = true;
      }
    })
  );

  if (cleanupTasks.length > 0) {
    const done = Promise.all(cleanupTasks);
    if (ctx && typeof ctx.waitUntil === "function") {
      ctx.waitUntil(done);
    } else {
      await done;
    }
  }

  return { sentCount, failedCount, staleCount, hadRetryableError };
}

function extractFcmErrorCode(errData) {
  const details = errData?.error?.details;
  if (Array.isArray(details)) {
    const fcmDetail = details.find((d) => d && typeof d.errorCode === "string");
    if (fcmDetail) return fcmDetail.errorCode;
  }
  return errData?.error?.status || "UNKNOWN";
}

// ============================================================================
// Firestore REST API helpers (minimal, zero Admin SDK)
// ============================================================================

function firestoreBaseUrl(projectId, databaseId) {
  return `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(
    projectId
  )}/databases/${encodeURIComponent(databaseId)}/documents`;
}

async function firestoreGetDoc(projectId, databaseId, accessToken, path) {
  const resp = await fetch(`${firestoreBaseUrl(projectId, databaseId)}/${path}`, {
    method: "GET",
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (resp.status === 404) return null;
  if (!resp.ok) {
    const err = new Error(`Firestore GET failed: ${resp.status}`);
    err.code = "firestore_error";
    err.status = resp.status;
    err.retryable = resp.status === 429 || resp.status >= 500;
    throw err;
  }
  return resp.json();
}

async function listUserFcmTokens(projectId, databaseId, accessToken, uid) {
  const url = `${firestoreBaseUrl(projectId, databaseId)}/users/${encodeURIComponent(
    uid
  )}/fcm_tokens?pageSize=20`;
  const resp = await fetch(url, {
    method: "GET",
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (resp.status === 404 || !resp.ok) return [];
  const data = await resp.json().catch(() => null);
  const docs = Array.isArray(data?.documents) ? data.documents : [];
  return docs
    .map((doc) => {
      const parsed = parseFirestoreDoc(doc);
      return { docName: doc.name || "", token: cleanString(parsed.token) };
    })
    .filter((entry) => entry.token.length >= 10);
}

async function firestoreDeleteDocByName(accessToken, docName) {
  await fetch(`https://firestore.googleapis.com/v1/${docName}`, {
    method: "DELETE",
    headers: { Authorization: `Bearer ${accessToken}` },
  });
}

export function parseFirestoreDoc(doc) {
  const fields = doc?.fields;
  if (!fields || typeof fields !== "object") return {};
  const out = {};
  for (const [k, v] of Object.entries(fields)) {
    out[k] = parseFirestoreValue(v);
  }
  return out;
}

export function parseFirestoreValue(v) {
  if (!v || typeof v !== "object") return null;
  if ("stringValue" in v) return v.stringValue;
  if ("booleanValue" in v) return v.booleanValue;
  if ("integerValue" in v) return Number(v.integerValue);
  if ("doubleValue" in v) return Number(v.doubleValue);
  if ("timestampValue" in v) return v.timestampValue;
  if ("nullValue" in v) return null;
  if ("arrayValue" in v) {
    const arr = v.arrayValue?.values;
    return Array.isArray(arr) ? arr.map(parseFirestoreValue) : [];
  }
  if ("mapValue" in v) {
    const fields = v.mapValue?.fields;
    if (!fields || typeof fields !== "object") return {};
    const out = {};
    for (const [k, child] of Object.entries(fields)) {
      out[k] = parseFirestoreValue(child);
    }
    return out;
  }
  return null;
}

// ============================================================================
// Google OAuth 2.0 Service Account JWT Minting (Web Crypto RS256 + Caching)
// ============================================================================

async function getGoogleAccessToken(clientEmail, privateKeyPem) {
  const nowMs = Date.now();
  if (
    cachedAccessToken &&
    cachedAccessTokenScopeKey === clientEmail &&
    nowMs < cachedAccessTokenExpMs
  ) {
    return cachedAccessToken;
  }

  const key = await getImportedPrivateKey(privateKeyPem);
  const nowSec = Math.floor(nowMs / 1000);
  const headerB64 = base64UrlEncodeString(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const payloadB64 = base64UrlEncodeString(
    JSON.stringify({
      iss: clientEmail,
      scope: OAUTH_SCOPES,
      aud: GOOGLE_TOKEN_URL,
      iat: nowSec,
      exp: nowSec + 3600,
    })
  );
  const unsigned = `${headerB64}.${payloadB64}`;
  const sigBuf = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    key,
    new TextEncoder().encode(unsigned)
  );
  const assertion = `${unsigned}.${base64UrlEncodeBytes(new Uint8Array(sigBuf))}`;

  const resp = await fetch(GOOGLE_TOKEN_URL, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=${encodeURIComponent(
      assertion
    )}`,
  });
  if (!resp.ok) {
    const err = new Error(`OAuth token exchange failed: ${resp.status}`);
    err.code = "oauth_error";
    err.status = resp.status;
    err.retryable = resp.status === 429 || resp.status >= 500;
    throw err;
  }
  const data = await resp.json();
  if (!data?.access_token) {
    throw new Error("OAuth response missing access_token");
  }
  cachedAccessToken = data.access_token;
  cachedAccessTokenScopeKey = clientEmail;
  // Refresh 5 minutes early to avoid edge expiry
  const ttlSec = Math.max(Number(data.expires_in) || 3600, 600);
  cachedAccessTokenExpMs = nowMs + (ttlSec - 300) * 1000;
  return cachedAccessToken;
}

async function getImportedPrivateKey(rawPem) {
  const normalizedPem = rawPem.replace(/\\n/g, "\n").trim();
  if (cachedImportedKey && cachedImportedKeyPem === normalizedPem) {
    return cachedImportedKey;
  }
  const stripped = normalizedPem
    .replace("-----BEGIN PRIVATE KEY-----", "")
    .replace("-----END PRIVATE KEY-----", "")
    .replace(/\s+/g, "");
  const derBytes = base64ToBytes(stripped);
  const cryptoKey = await crypto.subtle.importKey(
    "pkcs8",
    derBytes.buffer,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  cachedImportedKey = cryptoKey;
  cachedImportedKeyPem = normalizedPem;
  return cryptoKey;
}

// ============================================================================
// Firebase Auth ID Token Verification (Web Crypto RS256 + Cached Google JWKS)
// ============================================================================

async function verifyFirebaseIdToken(token, projectId) {
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("malformed_jwt");
  const header = JSON.parse(decodeBase64Url(parts[0]));
  if (header?.alg !== "RS256" || typeof header?.kid !== "string") {
    throw new Error("unsupported_jwt_header");
  }
  const payload = JSON.parse(decodeBase64Url(parts[1]));
  const nowSec = Math.floor(Date.now() / 1000);

  if (payload.iss !== `https://securetoken.google.com/${projectId}`) {
    throw new Error("invalid_issuer");
  }
  if (payload.aud !== projectId) throw new Error("invalid_audience");
  if (!payload.sub || typeof payload.sub !== "string" || payload.sub.length > 128) {
    throw new Error("invalid_sub");
  }
  if (typeof payload.exp !== "number" || payload.exp <= nowSec) {
    throw new Error("token_expired");
  }
  if (typeof payload.iat !== "number" || payload.iat > nowSec + 60) {
    throw new Error("invalid_iat");
  }

  let jwks = await getFirebaseJwks(false);
  let jwk = jwks.keys.find((k) => k.kid === header.kid);
  if (!jwk) {
    // Key rotation fallback
    jwks = await getFirebaseJwks(true);
    jwk = jwks.keys.find((k) => k.kid === header.kid);
  }
  if (!jwk) throw new Error("signing_key_not_found");

  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );
  const signedBytes = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
  const sigBytes = base64UrlToBytes(parts[2]);
  const ok = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", cryptoKey, sigBytes, signedBytes);
  if (!ok) throw new Error("invalid_signature");
  return payload;
}

async function getFirebaseJwks(forceRefresh) {
  if (!forceRefresh && cachedJwks && Date.now() < cachedJwksExpMs) {
    return cachedJwks;
  }
  const resp = await fetch(GOOGLE_JWKS_URL);
  if (!resp.ok) throw new Error("jwks_fetch_failed");
  cachedJwks = await resp.json();
  cachedJwksExpMs = Date.now() + 60 * 60 * 1000;
  return cachedJwks;
}

// ============================================================================
// Idempotency & Rate Limiting (Zero Firestore Writes)
// ============================================================================

async function isAlreadyProcessed(env, key) {
  const now = Date.now();
  const memExp = memoryIdempotency.get(key);
  if (memExp && memExp > now) return true;
  if (memExp) memoryIdempotency.delete(key);

  if (env.NOTIFY_KV) {
    const kvVal = await env.NOTIFY_KV.get(`idemp:${key}`).catch(() => null);
    if (kvVal) {
      rememberIdempotency(key, now + IDEMPOTENCY_TTL_MS);
      return true;
    }
  }
  return false;
}

async function markProcessed(env, key) {
  rememberIdempotency(key, Date.now() + IDEMPOTENCY_TTL_MS);
  if (env.NOTIFY_KV) {
    await env.NOTIFY_KV.put(`idemp:${key}`, "1", { expirationTtl: 86400 }).catch(() => {});
  }
}

function rememberIdempotency(key, expMs) {
  if (memoryIdempotency.size >= MAX_MEM_IDEMPOTENCY) {
    const firstKey = memoryIdempotency.keys().next().value;
    if (firstKey) memoryIdempotency.delete(firstKey);
  }
  memoryIdempotency.set(key, expMs);
}

async function checkRateLimit(env, uid, maxPerMin) {
  const now = Date.now();
  const entry = memoryRateWindow.get(uid);
  if (!entry || now - entry.windowStartMs >= 60_000) {
    memoryRateWindow.set(uid, { windowStartMs: now, count: 1 });
  } else {
    entry.count += 1;
    if (entry.count > maxPerMin) return false;
  }

  // Optional KV cross-isolate minute bucket (keep writes low for Free Plan)
  if (env.NOTIFY_KV) {
    const minuteBucket = Math.floor(now / 60_000);
    const kvKey = `rl:${uid}:${minuteBucket}`;
    const used = parseInt((await env.NOTIFY_KV.get(kvKey).catch(() => "0")) || "0", 10);
    if (used >= maxPerMin) return false;
    await env.NOTIFY_KV.put(kvKey, String(used + 1), { expirationTtl: 120 }).catch(() => {});
  }
  return true;
}

// ============================================================================
// Pure utility helpers (exported for Node unit tests)
// ============================================================================

export function isValidId(value) {
  return typeof value === "string" && ID_REGEX.test(value);
}

export function cleanString(value) {
  return typeof value === "string" ? value.trim() : "";
}

export function truncate(str, maxChars) {
  const value = String(str || "");
  return value.length > maxChars ? value.slice(0, maxChars - 1) + "…" : value;
}

export function safeRemotePhotoUrl(url) {
  if (typeof url !== "string") return "";
  const trimmed = url.trim();
  if (
    trimmed.length > 0 &&
    trimmed.length <= 900 &&
    (trimmed.startsWith("https://") || trimmed.startsWith("http://"))
  ) {
    return trimmed;
  }
  return "";
}

export function formatPreviewText(messageType, rawText, burnAfterRead = false) {
  if (burnAfterRead) return "Secret message";
  const clean = String(rawText || "").trim();
  switch (String(messageType || "TEXT").toUpperCase()) {
    case "IMAGE":
      return clean && clean.toLowerCase() !== "photo" ? `Photo: ${clean}` : "Photo";
    case "VIDEO":
      return clean && clean.toLowerCase() !== "video" ? `Video: ${clean}` : "Video";
    case "AUDIO":
      return "Voice message";
    case "GIF":
      return "GIF";
    case "STICKER":
      return "Sticker";
    case "DOCUMENT":
      return clean ? `Document: ${clean}` : "Document";
    case "LOCATION":
      return clean ? `Location: ${clean}` : "Location";
    case "POLL":
      return clean ? `Poll: ${clean}` : "Poll";
    case "SPLIT_BILL":
      return clean ? `Split bill: ${clean}` : "Split bill";
    default:
      return clean || "New message";
  }
}

function toTimestampMs(value) {
  if (typeof value === "string") {
    const ms = Date.parse(value);
    return Number.isFinite(ms) ? ms : 0;
  }
  return 0;
}

export function buildCorsHeaders(request, env) {
  const origin = request.headers.get("Origin");
  if (!origin) return {};
  const allowlist = cleanString(env?.ALLOWED_ORIGINS)
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean);
  if (allowlist.includes(origin)) {
    return {
      "Access-Control-Allow-Origin": origin,
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Authorization, Content-Type",
      Vary: "Origin",
    };
  }
  return {};
}

function base64ToBytes(b64) {
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes;
}

function base64UrlToBytes(b64url) {
  const b64 = b64url.replace(/-/g, "+").replace(/_/g, "/");
  const padded = b64 + "=".repeat((4 - (b64.length % 4)) % 4);
  return base64ToBytes(padded);
}

function decodeBase64Url(b64url) {
  return new TextDecoder().decode(base64UrlToBytes(b64url));
}

function base64UrlEncodeBytes(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function base64UrlEncodeString(str) {
  return base64UrlEncodeBytes(new TextEncoder().encode(str));
}

function jsonResponse(data, status, extraHeaders = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json", ...extraHeaders },
  });
}
