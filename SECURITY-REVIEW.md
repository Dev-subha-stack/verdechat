# Security Review: API Key Exposure

## Summary

No live API key was confirmed in the current tracked source or configuration. `.env.example` contains placeholder values only, and `.env` is ignored by Git.

The app can package provider credentials into `BuildConfig`, making them recoverable by decompiling an APK. This is a mobile client security risk, even though no current live secret was found in the reviewed files.

| # | Severity | File | Lines | Vulnerability | Confidence |
|---|----------|------|-------|---------------|------------|
| 1 | 🟡 MEDIUM | app/build.gradle.kts | 75-77 | Provider secrets from `.env` are injected into Android `BuildConfig` and may be recoverable from a built APK. | 9/10 |
| 2 | 🟡 MEDIUM | app/src/main/java/com/example/data/WorkersAiClient.kt | 74-87 | Image generation and direct Cloudflare credentials are read into the mobile app, where a user can extract and reuse them. | 9/10 |
| 3 | 🟡 MEDIUM | app/src/main/java/com/example/data/VerdeAiClient.kt | 348, 576 | Groq and Coder provider API keys are bundled into the app through `BuildConfig`. | 9/10 |
| 4 | 🟡 MEDIUM | app/src/main/java/com/example/data/OnlineMediaClient.kt | 258, 639-640 | KLIPY key is bundled into the app and included in GIF request paths. | 9/10 |

## Confirmed status

- `.env.example` uses `YOUR_*` placeholder values.
- `.env` is excluded by `.gitignore`.
- No known live key pattern was found in current tracked files.
- A complete historical secret scan could not be confirmed.

## Recommended remediation

1. Move provider API calls to authenticated backend or Cloudflare proxy endpoints.
2. Keep provider keys server-side and never place them in Android `BuildConfig`.
3. Replace direct image-provider, Cloudflare, Groq, Coder, and KLIPY credentials with short-lived or server-owned authorization.
4. Rotate any provider keys that have previously been placed in distributed APKs or committed outside this repository.
