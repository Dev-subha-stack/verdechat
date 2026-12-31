/**
 * VerdeAI — Secure Cloudflare Workers AI Proxy (Zero API Keys in Android APK)
 *
 * Deploy this Worker once so your Cloudflare Workers AI token NEVER ships inside the APK.
 * The Android app authenticates with the signed-in user's Firebase Auth ID token
 * (`Authorization: Bearer <firebase_id_token>`).
 *
 * Routes:
 *   POST /generate-image   { "prompt": "...", "steps": 2 } -> { "imageBase64": "...", "mimeType": "image/jpeg" }
 *   POST /analyze-image    { "prompt": "...", "imageDataUrl": "data:image/...;base64,..." } -> { "analysis": "..." }
 *
 * Required Worker config (set via Wrangler secrets or Cloudflare Dashboard — never in APK):
 *   - AI binding (`env.AI`) configured in wrangler.toml (recommended — no API token needed at all!)
 *     OR secrets `CF_ACCOUNT_ID` and `CF_API_TOKEN` if calling the REST API directly.
 *   - FIREBASE_PROJECT_ID (e.g. "gen-lang-client-0455683572")
 *   - ADMIN_EMAIL (optional, defaults to "romendraroy4@gmail.com")
 *   - QUOTA_KV (optional Cloudflare KV binding to enforce 3 images/day server-side too)
 */

const DAILY_IMAGE_LIMIT = 3;
const IMAGE_MODEL = "@cf/black-forest-labs/flux-1-schnell";
const VISION_MODEL = "@cf/meta/llama-3.2-11b-vision-instruct";
const DEFAULT_ADMIN_EMAIL = "romendraroy4@gmail.com";

// Cached Google JWK certs for Firebase ID token verification
let cachedJwks = null;
let cachedJwksExpMs = 0;

export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Authorization, Content-Type",
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: cors });
    }
    if (request.method !== "POST") {
      return json({ error: "Method not allowed" }, 405, cors);
    }

    const url = new URL(request.url);
    const authHeader = request.headers.get("Authorization") || "";
    if (!authHeader.startsWith("Bearer ")) {
      return json({ error: "Authentication required" }, 401, cors);
    }

    let claims;
    try {
      const idToken = authHeader.slice(7).trim();
      claims = await verifyFirebaseIdToken(idToken, env.FIREBASE_PROJECT_ID);
    } catch (err) {
      return json({ error: "Invalid authentication token" }, 401, cors);
    }

    const adminEmail = (env.ADMIN_EMAIL || DEFAULT_ADMIN_EMAIL).toLowerCase();
    const isAdmin =
      typeof claims.email === "string" &&
      claims.email.toLowerCase() === adminEmail &&
      claims.email_verified === true;

    let body;
    try {
      body = await request.json();
    } catch {
      return json({ error: "Invalid JSON body" }, 400, cors);
    }

    if (url.pathname === "/generate-image") {
      const prompt = String(body?.prompt || "").trim().replace(/\s+/g, " ").slice(0, 400);
      if (!prompt) {
        return json({ error: "Prompt is required" }, 400, cors);
      }

      // Optional server-side quota enforcement using Cloudflare KV
      if (!isAdmin && env.QUOTA_KV) {
        const day = new Date().toISOString().slice(0, 10);
        const key = `img:${claims.sub}:${day}`;
        const used = parseInt((await env.QUOTA_KV.get(key)) || "0", 10);
        if (used >= DAILY_IMAGE_LIMIT) {
          return json(
            { error: "Daily limit reached (3 images per day). Resets at midnight UTC." },
            429,
            cors
          );
        }
        await env.QUOTA_KV.put(key, String(used + 1), { expirationTtl: 172800 });
      }

      try {
        const imagePayload = {
          prompt,
          steps: Math.min(Math.max(Number(body?.steps) || 2, 1), 4),
        };
        const output = await runImageGenerationWithFallback(env, imagePayload);
        const imageBase64 =
          typeof output?.image === "string"
            ? output.image
            : output?.result?.image || "";
        if (!imageBase64) {
          return json({ error: "Image model returned empty output" }, 502, cors);
        }
        return json({ imageBase64, mimeType: "image/jpeg" }, 200, cors);
      } catch (err) {
        return json({ error: "Image generation failed" }, 502, cors);
      }
    }

    if (url.pathname === "/analyze-image") {
      const prompt = String(body?.prompt || "Describe this image concisely.").trim().slice(0, 800);
      const imageDataUrl = String(body?.imageDataUrl || "").trim();
      const base64 = imageDataUrl.includes("base64,")
        ? imageDataUrl.split("base64,")[1]
        : imageDataUrl;
      if (!base64 || base64.length > 450_000) {
        return json({ error: "Valid image payload required" }, 400, cors);
      }

      try {
        const bytes = base64ToBytes(base64);
        const output = await runWorkersAi(env, VISION_MODEL, {
          messages: [
            {
              role: "system",
              content:
                "VerdeAI (verde-1.3, by VerdeChat / sub_terra). Describe clearly and concisely.",
            },
            {
              role: "user",
              content: prompt,
            },
          ],
          image: Array.from(bytes),
          max_tokens: 320,
        });
        const analysis =
          output?.response ||
          output?.result?.response ||
          output?.choices?.[0]?.message?.content ||
          "";
        if (!analysis) {
          return json({ error: "Vision model returned empty output" }, 502, cors);
        }
        return json({ analysis }, 200, cors);
      } catch (err) {
        return json({ error: "Image analysis failed" }, 502, cors);
      }
    }

    return json({ error: "Not found" }, 404, cors);
  },
};

async function runImageGenerationWithFallback(env, payload) {
  const primaryUrl = (env.IMAGE_GEN_API_URL || "").trim();
  const primaryKey = (env.IMAGE_GEN_API_KEY || "").trim();
  const primaryModel = (env.IMAGE_GEN_MODEL || "").trim();

  if (primaryUrl.startsWith("https://") && primaryKey) {
    try {
      const isHuggingFace = primaryUrl.toLowerCase().includes("huggingface.co");
      const reqBody = isHuggingFace
        ? { inputs: payload.prompt, parameters: { num_inference_steps: payload.steps } }
        : {
            prompt: payload.prompt,
            ...(primaryModel ? { model: primaryModel } : {}),
            n: 1,
            size: "1024x1024",
            response_format: "b64_json",
          };

      const resp = await fetch(primaryUrl, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${primaryKey}`,
          "Content-Type": "application/json",
          Accept: "image/jpeg, image/png, image/webp, application/json",
        },
        body: JSON.stringify(reqBody),
      });

      if (resp.ok) {
        const ct = (resp.headers.get("Content-Type") || "").toLowerCase();
        if (ct.startsWith("image/")) {
          const b64 = arrayBufferToBase64(await resp.arrayBuffer());
          if (b64) return { image: b64 };
        } else {
          const data = await resp.json();
          const b64 =
            data?.data?.[0]?.b64_json ||
            data?.images?.[0]?.b64_json ||
            data?.artifacts?.[0]?.base64 ||
            data?.result?.image ||
            (typeof data?.image === "string" && !data.image.startsWith("https://") ? data.image : "");
          if (b64) {
            return { image: b64.includes("base64,") ? b64.split("base64,")[1] : b64 };
          }
          const imgUrl =
            data?.data?.[0]?.url ||
            data?.images?.[0]?.url ||
            (typeof data?.images?.[0] === "string" ? data.images[0] : "") ||
            (typeof data?.output?.[0] === "string" ? data.output[0] : "") ||
            data?.url ||
            "";
          if (typeof imgUrl === "string" && imgUrl.startsWith("https://")) {
            const imgResp = await fetch(imgUrl, { headers: { Accept: "image/*" } });
            if (imgResp.ok) {
              const fetchedB64 = arrayBufferToBase64(await imgResp.arrayBuffer());
              if (fetchedB64) return { image: fetchedB64 };
            }
          }
        }
      } else {
        const shouldFallback =
          resp.status === 401 ||
          resp.status === 402 ||
          resp.status === 403 ||
          resp.status === 429 ||
          resp.status >= 500;
        if (!shouldFallback) {
          throw new Error(`Primary image generation HTTP ${resp.status}`);
        }
      }
    } catch {
      // Fall back to Cloudflare Workers AI below
    }
  }

  return runWorkersAi(env, IMAGE_MODEL, payload);
}

function arrayBufferToBase64(buffer) {
  const bytes = new Uint8Array(buffer);
  let binary = "";
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    binary += String.fromCharCode.apply(null, bytes.subarray(i, i + chunk));
  }
  return btoa(binary);
}

async function runWorkersAi(env, model, payload) {
  if (env.AI && typeof env.AI.run === "function") {
    return env.AI.run(model, payload);
  }
  if (!env.CF_ACCOUNT_ID || !env.CF_API_TOKEN) {
    throw new Error("Missing AI binding or CF_ACCOUNT_ID/CF_API_TOKEN secrets");
  }
  const resp = await fetch(
    `https://api.cloudflare.com/client/v4/accounts/${env.CF_ACCOUNT_ID}/ai/run/${model}`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${env.CF_API_TOKEN}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(payload),
    }
  );
  if (!resp.ok) {
    throw new Error(`Workers AI HTTP ${resp.status}`);
  }
  return resp.json();
}

async function verifyFirebaseIdToken(token, projectId) {
  if (!projectId) throw new Error("FIREBASE_PROJECT_ID not configured");
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("Malformed JWT");
  const header = JSON.parse(decodeBase64Url(parts[0]));
  const payload = JSON.parse(decodeBase64Url(parts[1]));

  const nowSec = Math.floor(Date.now() / 1000);
  if (payload.iss !== `https://securetoken.google.com/${projectId}`) {
    throw new Error("Invalid issuer");
  }
  if (payload.aud !== projectId) throw new Error("Invalid audience");
  if (!payload.sub || typeof payload.sub !== "string") throw new Error("Invalid sub");
  if (typeof payload.exp !== "number" || payload.exp <= nowSec) throw new Error("Token expired");
  if (typeof payload.iat !== "number" || payload.iat > nowSec + 60) throw new Error("Invalid iat");

  const jwks = await getFirebaseJwks();
  const jwk = jwks.keys.find((k) => k.kid === header.kid);
  if (!jwk) throw new Error("Signing key not found");

  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"]
  );
  const signedData = new TextEncoder().encode(`${parts[0]}.${parts[1]}`);
  const signature = base64UrlToBytes(parts[2]);
  const valid = await crypto.subtle.verify("RSASSA-PKCS1-v1_5", cryptoKey, signature, signedData);
  if (!valid) throw new Error("Invalid signature");
  return payload;
}

async function getFirebaseJwks() {
  if (cachedJwks && Date.now() < cachedJwksExpMs) return cachedJwks;
  const resp = await fetch(
    "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"
  );
  if (!resp.ok) throw new Error("Could not fetch Firebase JWKS");
  cachedJwks = await resp.json();
  cachedJwksExpMs = Date.now() + 60 * 60 * 1000;
  return cachedJwks;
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

function json(data, status, extraHeaders = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json", ...extraHeaders },
  });
}
