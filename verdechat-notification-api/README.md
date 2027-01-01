# VerdeChat Notification API (`verdechat-notification-api`)

Free-plan **Cloudflare Worker** sending **FCM HTTP v1** push notifications for **VerdeChat** using your existing **Firebase Spark Plan** Firestore database (`ai-studio-android-verdecha-a94d4d17-a7bd-47f7-ab92-0a340796473b`). No Blaze plan or Firebase Cloud Functions required.

## Endpoints

| Method | Path | Auth | Purpose |
| --- | --- | --- | --- |
| `GET` | `/health` | Public | Liveness & config check (never exposes secrets) |
| `POST` | `/v1/notify` | `Authorization: Bearer <Firebase ID token>` | Validates sender & membership in Firestore, fetches recipient FCM tokens, sends high-priority data-only FCM push |

### Request Body (`POST /v1/notify`)

Chat message (default when `type` is omitted):
```json
{ "type": "message", "conversationId": "CHAT_ID", "messageId": "MESSAGE_ID" }
```

Incoming / ended call:
```json
{ "type": "call_start", "sessionId": "SESSION_ID" }
{ "type": "call_end", "sessionId": "SESSION_ID" }
```

## 1. Create a Dedicated Least-Privilege Service Account

1. Open Google Cloud Console → **IAM & Admin → Service Accounts** for project **`gen-lang-client-0455683572`**:
   https://console.cloud.google.com/iam-admin/serviceaccounts?project=gen-lang-client-0455683572
2. Click **Create Service Account** → name it `verdechat-fcm-worker`.
3. Grant **only** these minimal roles:
   - **Firebase Cloud Messaging API Admin** (`roles/firebasecloudmessaging.admin`) — send FCM HTTP v1 pushes
   - **Cloud Datastore Viewer** (`roles/datastore.viewer`) — read `chats`, `messages`, `users`, `users_public`, `fcm_tokens`, `call_sessions`
   - *(Optional, for automatic deletion of stale/unregistered FCM tokens)* **Cloud Datastore User** (`roles/datastore.user`) instead of Viewer.
4. Click the service account → **Keys → Add key → Create new key → JSON** and save it securely on your computer. **Never put this file inside the Android app or git.**

## 2. Deploy via Cloudflare Dashboard (No CLI Needed)

1. Sign in to https://dash.cloudflare.com → **Workers & Pages → Create → Create Worker**.
2. Name it `verdechat-notification-api` and click **Deploy**.
3. Click **Edit code**, replace the editor contents with `verdechat-notification-api/worker.js`, and click **Deploy**.
4. Go to **Settings → Variables and Secrets** and add:
   - **Text variable:** `FIRESTORE_DATABASE_ID` = `ai-studio-android-verdecha-a94d4d17-a7bd-47f7-ab92-0a340796473b`
   - **Text variable:** `ALLOWED_ORIGINS` = *(leave empty for Android-only)*
   - **Secret:** `FCM_PROJECT_ID` = `gen-lang-client-0455683572`
   - **Secret:** `FCM_CLIENT_EMAIL` = `client_email` value from your JSON key
   - **Secret:** `FCM_PRIVATE_KEY` = `private_key` value from your JSON key
5. *(Optional for cross-region duplicate prevention)* Create a Free **KV Namespace** named `NOTIFY_KV` under **Storage & Databases → KV** and bind it as variable `NOTIFY_KV` in the Worker settings.

## 3. Or Deploy via Wrangler CLI

```bash
cd verdechat-notification-api
npx wrangler secret put FCM_PROJECT_ID
npx wrangler secret put FCM_CLIENT_EMAIL
npx wrangler secret put FCM_PRIVATE_KEY
npx wrangler deploy
```

## 4. Connect the Android App

Copy your deployed URL (e.g. `https://verdechat-notification-api.<your-subdomain>.workers.dev`) into **AI Studio → Secrets** (or local `.env`) as:

```env
VERDE_NOTIFY_WORKER_URL=https://verdechat-notification-api.<your-subdomain>.workers.dev
```

Once set, VerdeChat automatically:
- Stops running the persistent `MessageListenerService` foreground notification
- Enqueues persistent one-time **WorkManager** retries after every sent message, inline reply, and call start/end
- Delivers background & locked-screen notifications purely via **FCM HTTP v1**

## Free-Plan CPU Budget Notes

- **OAuth 2.0 access token** is cached for ~55 minutes per Worker isolate, and the **PKCS#8 signing key** is imported once per isolate.
- **Google Firebase JWKS** is cached for 1 hour per isolate.
- Most warm requests perform zero RSA signing and stay well within Cloudflare Workers Free Plan's 10 ms CPU limit.
- **KV & Idempotency:** Without `NOTIFY_KV`, deduplication is per-isolate (still prevents fast client retries with zero Firestore writes). With `NOTIFY_KV`, deduplication is global across regions (Free Plan allows 100k reads / 1k writes per day).
- **Important limitation:** Because Cloudflare is called by the sender's Android device (Spark Plan has no automatic Firestore triggers), if the sender goes offline mid-send, WorkManager holds the notification request persistently and retries automatically once connectivity returns — delivery may be delayed until then.

## Local Unit Tests

```bash
node --test verdechat-notification-api/worker.test.mjs
```
