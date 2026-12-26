"use strict";

const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const {
  onDocumentCreated,
  onDocumentUpdated,
} = require("firebase-functions/v2/firestore");
const { setGlobalOptions } = require("firebase-functions/v2");
const logger = require("firebase-functions/logger");

initializeApp();
setGlobalOptions({ maxInstances: 10 });

// Must match R.string.firestore_database_id in the Android app and firebase.json
const DATABASE_ID = "ai-studio-android-verdecha-a94d4d17-a7bd-47f7-ab92-0a340796473b";
const db = getFirestore(DATABASE_ID);
const messaging = getMessaging();

const STALE_TOKEN_ERROR_CODES = new Set([
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token",
]);

function formatPreviewText(messageType, rawText) {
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

function safeRemotePhotoUrl(url) {
  if (typeof url !== "string") return "";
  const trimmed = url.trim();
  if (
    trimmed.length > 0 &&
    trimmed.length <= 900 &&
    (trimmed.startsWith("https://") || trimmed.startsWith("http://"))
  ) {
    return trimmed;
  }
  // Inline base64 avatars are omitted from the 4KB FCM payload; Android fetches & caches them from Firestore.
  return "";
}

function truncateUtf8(str, maxChars) {
  const value = String(str || "");
  return value.length > maxChars ? value.slice(0, maxChars - 1) + "…" : value;
}

async function getUserTokens(uid) {
  const snap = await db.collection("users").doc(uid).collection("fcm_tokens").get();
  if (snap.empty) return [];
  return snap.docs
    .map((doc) => ({ ref: doc.ref, token: String(doc.get("token") || "").trim() }))
    .filter((entry) => entry.token.length >= 10);
}

async function sendToRecipient(recipientUid, dataPayload, ttlMs = 2419200000) {
  const tokenEntries = await getUserTokens(recipientUid);
  if (tokenEntries.length === 0) return;

  const uniqueMap = new Map();
  for (const entry of tokenEntries) {
    uniqueMap.set(entry.token, entry.ref);
  }
  const tokens = Array.from(uniqueMap.keys());
  const payload = {
    ...dataPayload,
    recipientUid: String(recipientUid),
  };

  // FCM multicast accepts up to 500 tokens per batch
  const staleDeletes = [];
  for (let i = 0; i < tokens.length; i += 500) {
    const chunk = tokens.slice(i, i + 500);
    const response = await messaging.sendEachForMulticast({
      tokens: chunk,
      data: payload,
      android: {
        priority: "high",
        ttl: ttlMs,
      },
    });

    response.responses.forEach((res, idx) => {
      if (!res.success && res.error && STALE_TOKEN_ERROR_CODES.has(res.error.code)) {
        const ref = uniqueMap.get(chunk[idx]);
        if (ref) staleDeletes.push(ref.delete().catch(() => {}));
      } else if (!res.success && res.error) {
        logger.warn("FCM send failure", {
          recipientUid,
          code: res.error.code,
          message: res.error.message,
        });
      }
    });
  }

  if (staleDeletes.length > 0) {
    await Promise.all(staleDeletes);
    logger.info(`Cleaned up ${staleDeletes.length} stale FCM token(s) for ${recipientUid}`);
  }
}

/**
 * Triggered whenever a new chat message is created in VerdeChat.
 * Sends a high-priority data-only FCM push to every other non-muted, non-blocked
 * chat member's registered devices so WhatsApp-style notifications with inline
 * Direct Reply and Mark as Read work even when the app is killed.
 */
exports.onMessageCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "chats/{chatId}/messages/{messageId}",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const { chatId, messageId } = event.params;
    const msg = snap.data();
    if (!msg || msg.deletedForEveryone === true) return;

    const messageType = String(msg.messageType || "TEXT").toUpperCase();
    if (messageType === "SYSTEM" || messageType === "CALL") return;

    const senderId = String(msg.senderId || "").trim();
    if (!senderId) return;

    const chatSnap = await db.collection("chats").doc(chatId).get();
    if (!chatSnap.exists) return;
    const chat = chatSnap.data() || {};

    const requestStatus = String(chat.requestStatus || "ACCEPTED").toUpperCase();
    if (requestStatus === "DECLINED") return;

    const memberUids = Array.isArray(chat.memberUids)
      ? chat.memberUids.filter((u) => typeof u === "string" && u.length > 0)
      : [];
    const mutedBy = new Set(Array.isArray(chat.mutedBy) ? chat.mutedBy : []);
    const memberNames = chat.memberNames && typeof chat.memberNames === "object"
      ? chat.memberNames
      : {};
    const isGroup = String(chat.chatType || "DIRECT").toUpperCase() !== "DIRECT";

    const recipients = memberUids.filter((uid) => uid !== senderId && !mutedBy.has(uid));
    if (recipients.length === 0) return;

    const senderPublicSnap = await db.collection("users_public").doc(senderId).get().catch(() => null);
    const senderPublic = senderPublicSnap && senderPublicSnap.exists ? senderPublicSnap.data() : {};
    const senderName = truncateUtf8(
      msg.senderName || memberNames[senderId] || senderPublic.displayName || "VerdeChat User",
      80
    );
    const senderPhotoUrl = isGroup
      ? safeRemotePhotoUrl(chat.avatarUrl)
      : safeRemotePhotoUrl(senderPublic.photoUrl);

    const chatTitle = isGroup
      ? truncateUtf8(chat.title || "Group Chat", 80)
      : senderName;

    const messagePreview = truncateUtf8(formatPreviewText(messageType, msg.text), 300);
    const timestampMs = msg.createdAt && typeof msg.createdAt.toMillis === "function"
      ? msg.createdAt.toMillis()
      : Date.now();
    // Keep memberUids compact so FCM payload stays safely below 4KB
    const memberUidsJson = JSON.stringify(memberUids.slice(0, 50));

    // Handle pending direct message requests cleanly
    if (requestStatus === "PENDING") {
      const requestRecipientUid = String(chat.requestRecipientUid || "");
      if (!requestRecipientUid || requestRecipientUid === senderId) return;
      if (mutedBy.has(requestRecipientUid)) return;
      if (messageType !== "TEXT") return;

      const recipientPrivate = await db.collection("users").doc(requestRecipientUid).get().catch(() => null);
      const blocked = recipientPrivate && recipientPrivate.exists ? recipientPrivate.get("blockedUids") : [];
      if (Array.isArray(blocked) && blocked.includes(senderId)) return;

      await sendToRecipient(requestRecipientUid, {
        type: "message_request",
        chatId,
        messageId,
        senderId,
        senderName,
        senderPhotoUrl,
        timestampMs: String(timestampMs),
      });
      return;
    }

    // Regular direct / group / community chat notifications
    await Promise.all(
      recipients.map(async (recipientUid) => {
        try {
          const recipientPrivate = await db.collection("users").doc(recipientUid).get().catch(() => null);
          const blocked = recipientPrivate && recipientPrivate.exists
            ? recipientPrivate.get("blockedUids")
            : [];
          if (Array.isArray(blocked) && blocked.includes(senderId)) {
            return;
          }

          await sendToRecipient(recipientUid, {
            type: "chat_message",
            chatId,
            messageId,
            chatTitle,
            isGroup: String(isGroup),
            senderId,
            senderName,
            senderPhotoUrl,
            messageType,
            messageText: messagePreview,
            memberUids: memberUidsJson.length <= 1200 ? memberUidsJson : "[]",
            timestampMs: String(timestampMs),
          });
        } catch (err) {
          logger.error("Failed delivering chat message push", { chatId, messageId, recipientUid, err });
        }
      })
    );
  }
);

/**
 * Sends a high-priority incoming call alert to the callee when a WebRTC call session starts.
 */
exports.onCallSessionCreated = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "call_sessions/{sessionId}",
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const { sessionId } = event.params;
    const session = snap.data() || {};
    if (String(session.status || "").toUpperCase() !== "RINGING") return;

    const calleeUid = String(session.calleeUid || "").trim();
    const callerUid = String(session.callerUid || "").trim();
    if (!calleeUid || calleeUid === callerUid) return;

    const timestampMs = session.createdAt && typeof session.createdAt.toMillis === "function"
      ? session.createdAt.toMillis()
      : Date.now();

    await sendToRecipient(
      calleeUid,
      {
        type: "incoming_call",
        sessionId,
        callerUid,
        callerName: truncateUtf8(session.callerName || "VerdeChat", 80),
        callType: String(session.callType || "VOICE").toUpperCase(),
        timestampMs: String(timestampMs),
      },
      60000 // 60s TTL for call alerts
    );
  }
);

/**
 * Dismisses the incoming call notification on the callee's devices once the call ends or is answered.
 */
exports.onCallSessionUpdated = onDocumentUpdated(
  {
    database: DATABASE_ID,
    document: "call_sessions/{sessionId}",
  },
  async (event) => {
    if (!event.data) return;
    const before = event.data.before.data() || {};
    const after = event.data.after.data() || {};
    const prevStatus = String(before.status || "").toUpperCase();
    const nextStatus = String(after.status || "").toUpperCase();

    if (prevStatus !== "RINGING" || nextStatus === "RINGING") return;

    const calleeUid = String(after.calleeUid || "").trim();
    if (!calleeUid) return;

    await sendToRecipient(
      calleeUid,
      {
        type: "call_ended",
        sessionId: event.params.sessionId,
        status: nextStatus,
      },
      30000
    );
  }
);
