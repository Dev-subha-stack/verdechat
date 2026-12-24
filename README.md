# VerdeChat

A modern, real-time Android messaging app built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Firebase Firestore**, and **WebRTC**, inspired by WhatsApp's clean light and dark interfaces.

---

## Features

### Messaging & Chats
- **Real-time 1:1 and group chats** powered by Cloud Firestore snapshot listeners
- **Message actions**: reply with quote, inline forward button, star, edit, delete for everyone, reactions, and `@mentions` in groups
- **Rich composer**: voice notes, emoji/stickers, GIF picker, polls, split bills, location sharing, documents, scheduled messages, secret/burn messages, and screen effects
- **Organization**: filter chips (`All`, `Unread`, `Favorites`, `Groups`, `Archived`), custom chat lists, pinned chats, archived chats, global message search, and read receipts
- **Link previews** rendered inline for shared URLs

### Media Sharing & Store-and-Forward Relay
- **WhatsApp-style attachment sheet** with a 2×4 quick action grid, tool chips, and a zero-permission inline **Recents** media grid (`Recents`, `Photos`, `Videos`)
- **Multi-media preview** (`HorizontalPager`) with thumbnail strip, per-item captions, and **Standard vs. HD** upload quality toggle
- **Optimistic background uploads** with in-bubble progress rings, cancel/retry controls, and uploads that continue while switching chats
- **Chunked store-and-forward media relay** (up to 40 MB): uploaded media is stored temporarily in Firestore until recipients download it locally, then automatically purged to optimize database storage
- **Local media caching** with a 24 MB bitmap `LruCache` and 50 MB Firestore persistent cache

### Updates, Status & Channels
- **WhatsApp-inspired Updates tab** with vertical status list (`Add status`, `Recent updates`, `Viewed updates`), live search, and status privacy controls (`Everyone`, `Only share with…`, `Hide from…`)
- **24-hour auto-expiring statuses** with automatic cleanup
- **Add status sheet** with quick circular shortcuts (`Text`, `GIF`, `Gallery`, `Camera`) and an inline recent photos grid
- **Status composers**: full-screen text status with `Aa` font styles, color palettes, and music sticker support; photo and GIF status composers with captions
- **Status viewer**: double-tap or tap heart to like with instant optimistic state and crisp rising heart animations, expandable reply bar with 6 quick-reaction emojis, viewer count sheet with timestamps and reaction badges
- **Public Channels**: create channels, follow/unfollow, and broadcast updates

### Voice & Video Calls
- **1:1 and group voice/video calls** using **WebRTC** (`stream-webrtc-android`) with Firestore signaling
- **Call logs tab** and **in-chat call log bubbles** showing direction, type, and formatted duration (`No answer`, `1 min`, `3 mins`, etc.)
- Audio cues, camera switching, mute/speaker controls, and incoming call alerts

### Notifications & Direct Reply
- **Background message & call listener** (`MessageListenerService`) running as a `remoteMessaging` foreground service
- **Heads-up notifications with inline Direct Reply** (`RemoteInput` + `NotificationReplyReceiver`) so you can reply even when the app is closed
- Configurable notification toggle in Settings

### Communities, Themes & Privacy
- **Communities**: create communities with avatars, link group chats, and manage announcements
- **Adaptive Light & Dark themes** matching WhatsApp's clean palette, plus customizable accent themes and chat wallpapers
- **Privacy & security**: biometric/PIN app lock, locked chats with optional secret code, disappearing messages, and Firestore security rules
- **Settings & Feedback**: grouped Material 3 settings UI, Storage & Data management, and in-app Feedback & Bug Reports with an admin review panel

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material Design 3, Navigation Compose
- **Architecture:** MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) + Repository pattern
- **Backend & Auth:** Firebase Firestore, Firebase Authentication, Google Sign-In via Jetpack Credential Manager
- **Real-time Calls:** WebRTC (`stream-webrtc-android`)
- **Media:** Coil, Media3 ExoPlayer, Android Photo Picker (`PickVisualMedia` / `PickMultipleVisualMedia`)
- **Local Preferences:** Jetpack DataStore
- **Security:** AndroidX Biometric, Firestore Security Rules
- **Testing:** JUnit, Robolectric, Kotlin Coroutines Test

---

## Project Structure

```text
.
├── app/
│   ├── build.gradle.kts                  # App Gradle config, dependencies, Secrets plugin
│   └── src/main/
│       ├── AndroidManifest.xml           # Permissions, receivers, foreground service, FileProvider
│       └── java/com/example/
│           ├── MainActivity.kt
│           ├── data/
│           │   ├── AuthHelper.kt         # Authentication helpers
│           │   ├── CallAudioCuePlayer.kt
│           │   ├── FirestoreErrorHandler.kt
│           │   ├── MediaHelper.kt        # Compression, EXIF, chunking, local media listing
│           │   ├── MediaUploadModels.kt  # Upload queue & preview draft models
│           │   ├── MessageListenerService.kt
│           │   ├── MessagingRepository.kt
│           │   ├── Models.kt
│           │   ├── NotificationHelper.kt
│           │   ├── OnlineMediaClient.kt  # Optional KLIPY GIF/sticker client & music search
│           │   ├── PreferencesManager.kt
│           │   ├── VirtualBoxDetector.kt
│           │   └── WebRtcCallManager.kt
│           └── ui/
│               ├── MessagingViewModel.kt
│               ├── VerdeChatApp.kt       # Root scaffold, navigation bar/rail, routing
│               ├── components/           # MessageBubble, AnimatedGifImage, PhotoViewer, etc.
│               ├── screens/              # Chats, ChatDetail, Updates, AddStatusSheet,
│               │                         # Calls, Communities, Settings, Feedback, etc.
│               └── theme/                # Color.kt, Theme.kt, Type.kt
├── firebase-blueprint.json
├── firebase.json
├── firestore.rules                       # Firestore security rules
├── firestore.test.js                     # Firestore rules test suite
├── .env.example                          # Optional environment variable placeholders
└── settings.gradle.kts
```

---

## Getting Started

### Prerequisites
- **Android Studio** (latest stable with AGP & Kotlin Compose support)
- **JDK 11** or higher
- **Android SDK** (`minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`)
- A **Firebase project** with Firestore and Authentication (Google Sign-In) enabled

### Configuration

1. **Firebase setup**
   - Place your Firebase configuration file at `app/google-services.json`.
   - Ensure the named Firestore database ID matches `R.string.firestore_database_id` in your Android resources.
   - Deploy `firestore.rules` to your Firebase project:
     ```bash
     firebase deploy --only firestore:rules
     ```

2. **Environment variables (optional)**
   - Copy `.env.example` to `.env` for local development (never commit `.env`):
     ```env
     KLIPY_API_KEY=YOUR_KLIPY_API_KEY
     ```
   - `KLIPY_API_KEY` enables live online GIF and sticker search via KLIPY. Without it, the app falls back gracefully to device stickers/media.

### Build & Run

```bash
# Build debug APK
./gradlew assembleDebug

# Run local JVM / Robolectric unit tests
./gradlew :app:testDebugUnitTest
```

---

## Permissions & Privacy

VerdeChat follows least-privilege principles and complies with Google Play media policies:

- **Zero broad storage permissions**: media selection uses the Android **Photo Picker** (`PickVisualMedia` / `PickMultipleVisualMedia`) and app-owned directories via `FileProvider`. `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, and `READ_EXTERNAL_STORAGE` are **not** requested.
- **Runtime permissions** requested only when using the feature: `CAMERA`, `RECORD_AUDIO`, and `POST_NOTIFICATIONS`.
- **Foreground service**: `FOREGROUND_SERVICE_REMOTE_MESSAGING` supports real-time background message delivery and inline Direct Reply notifications.

---

## License

This project is maintained privately by its author. Add a license file if you plan to distribute it under an open-source license.
