# Vivian for Android

Native Android client for [Vivian](https://vivianlabs.vercel.app) — Kotlin + Jetpack Compose, no WebView.
The app reuses Vivian's existing secured backend (chat, memory, conversations, voice, scenes,
custom instructions, auth) so one account keeps the same memories across web, desktop, and mobile.

- **Package:** `com.celestiasora.vivian`
- **Min SDK:** 26 · **Compile/Target SDK:** 37
- **Stack:** AGP 9.5.1 (built-in Kotlin), Kotlin 2.4.21, Compose BOM 2026.09.00, OkHttp 5.5.1
- **API:** `https://vivianlabs.vercel.app` · **Auth service:** `https://vivianauth.celestiasora.workers.dev`

## Build

Requirements: JDK 17+ (Android Studio's bundled JBR is fine), Android SDK Platform 37, Build Tools 36.0.0.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug
# APK: app\build\outputs\apk\debug\app-debug.apk
```

Or open the folder in Android Studio and press Run. `local.properties` points at the local SDK and
is intentionally git-ignored.

## Android 1.1 development

The Chat, Companion, More, Settings and Plugins surfaces are native Compose. The old full-screen CameraX screen and its bundled Live2D preview remain unchanged. Google consent and operations not exposed to the read-only native connector use an external browser instead of an embedded site. Android Photo Picker and editable voice drafts are native.

This release retains package com.celestiasora.vivian but starts a new signing lineage because the original key was lost. An installation signed with the original key needs a one-time uninstall and reinstall. Preserve or sync device-only data before uninstalling. Subsequent updates with the same new signing key can be installed from the app with Android confirmation.

## Signing in

1. **Email + password** — the primary path. Uses vivianAuth `POST /api/auth/signin`; the returned
   opaque session token is stored encrypted with an Android Keystore AES/GCM key.
2. **Sign-up** — creates an unconfirmed account and sends a confirmation email. Confirm on the web,
   then sign in in the app.
3. **Continue with Google** — opens vivianAuth's Google flow in the browser with
   `?platform=android`; the callback finishes on `vivian://auth#token=...`, which `MainActivity`
   receives and signs in with. Failures come back as `vivian://auth#error=...` and are shown on the
   login screen.
4. **Paste a token** — fallback when Turnstile/bot-check blocks native requests, or when the deep
   link is not delivered. Copy `localStorage.getItem("vivian_auth_token")` from a signed-in browser
   session and paste it in the app.
5. **Deep link** — `vivian://auth#token=...` is handled by `MainActivity` (`onCreate` + `onNewIntent`),
   so any auth flow (browser redirect, QR, adb) can hand the token to the app directly.

### Google sign-in bridge (deployed)

The Google button works because vivianAuth supports a native platform flag:

- `GET /auth/google/start?platform=android` — remembers `platform` in an HttpOnly cookie scoped to
  `/auth/callback`.
- `GET /auth/callback` — when that cookie says `android`, redirects to
  `vivian://auth#token=<session-token>` (303) instead of `/login`. Errors go to
  `vivian://auth#error=<code>`.
- Requests without the flag keep the original web behaviour untouched.

If the browser does not return to the app, use email/password or token paste.

## Features

| Area | What the app does |
| --- | --- |
| Chat | `/api/chat` text + image messages, per-conversation UUID/title, retry on failure, local cache for instant open |
| Voice | `AudioRecord` → 16 kHz mono WAV → `/api/stt`; Companion replies played via `/api/tts` (MediaPlayer, cached MP3) |
| Memory | Read/add/edit/delete memories, companion affinity/trust/familiarity meters, full reset |
| Scenes | Scene library with thumbnails, select/clear active scene, add by upload (multipart) or image URL, delete |
| Instructions | `/api/custom-instructions` editor with the server's 2000-character budget |
| Settings | Speech language (global/th/en/ja/ko/zh), mute, theme (dark/light/system), base URL override |
| Conversations | Cloud history list, open past conversations, delete |
| Auth | Email/password, Google via vivianAuth deep-link bridge, token paste, `vivian://auth` deep link |

All provider keys stay on the server. The client only ever holds the user's opaque bearer token, and
no `Origin` header is sent (the APIs treat native requests as same-origin mutations).

## Architecture

```
app/src/main/java/com/celestiasora/vivian/
├── MainActivity.kt          splash, edge-to-edge system bars, deep links, theme + root routing
├── VivianApp.kt
├── data/
│   ├── Models.kt            ChatMessage, ConversationSummary, MemoryItem, SceneItem, ...
│   ├── SettingsStore.kt     SharedPreferences (language, theme, mute, chat cache, server URL)
│   ├── SecureTokenStore.kt  Keystore-encrypted bearer token
│   └── VivianApi.kt         OkHttp client + org.json parsing for every endpoint
├── media/
│   ├── ImageTools.kt        EXIF-aware downscale/JPEG for chat, raw read for scene uploads
│   ├── AudioRecorder.kt     AudioRecord → WAV writer
│   └── TtsPlayer.kt         MediaPlayer + tiny MP3 cache
└── ui/
    ├── VivianViewModel.kt   single source of truth (AppState StateFlow) + all actions
    ├── Components.kt        stage background, animated Vivian orb, glass cards, top bar
    ├── theme/Theme.kt       lavender/plum palette, serif display type
    ├── LoginScreen.kt
    ├── ChatScreen.kt
    ├── MainShell.kt         drawer, conversations sheet, snackbars, screen routing
    ├── MemoryScreen.kt
    ├── ScenesScreen.kt
    └── SettingsScreen.kt
```

## API surface used

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/auth/signin`, `/api/auth/signup` (auth host) | Email/password session |
| GET | `/api/voice/preferences` · PATCH same | Voice + speech language |
| POST | `/api/chat` | One-shot reply when `Accept` is not ndjson |
| GET/POST/DELETE | `/api/conversations` | List, read (`?id=`), delete |
| GET/POST/PATCH/DELETE | `/api/memory` | Memories, companion, reset (`scope: "all"`) |
| GET/POST | `/api/scenes` · PATCH `/api/scenes/preferences` · DELETE `/api/scenes/{id}` | Scene library |
| GET | `/api/scenes/{id}/image` | Public scene image/thumbnail |
| POST | `/api/stt` (multipart `file`, optional `language`) | Speech → text |
| POST | `/api/tts` (`{text, language, voiceId?}`) | MP3 reply audio |
| GET/PATCH | `/api/custom-instructions` | Persona instructions |

Chat is intentionally one-shot (no NDJSON streaming): the UI shows a typing indicator, then the full
reply. Text Chat does not request TTS; in Companion, unmuted replies can also be spoken.

The stable updater checks GitHub's latest non-prerelease. An installed `1.2.0-alpha.N` build instead checks
the existing published `Alpha` pre-release. Keep older release assets and add each new signed
`vivianlab-alpha.N.apk` with the matching Android version name and a higher version code. Alpha builds
without the separate channel need one manual installation of a newer Alpha before in-app Alpha updates work.

## Privacy & security notes

- Bearer token: Android Keystore AES/GCM, never plaintext on disk, never logged.
- Chat cache: last 160 non-pending messages in app-private SharedPreferences; cleared on sign-out.
- Cleartext HTTP is blocked by a network security config except `localhost`, `127.0.0.1`, and
  `10.0.2.2` for local development.
- No analytics SDKs, no third-party trackers, no embedded provider keys.

## Known limitations / next steps

- No Live2D model: the character is a custom animated Compose orb over scene backgrounds.
- Google sign-in needs the vivianAuth bridge described above.
- Chat replies arrive at once rather than token-by-token.
- Conversation history is capped at the server's 50-per-page list; pagination is not wired to the UI.
- A `release` build still needs your own signing config (`isMinifyEnabled = false` today).

## Release & Self-Update

The native app checks the public release-only repository at
`https://api.github.com/repos/celestia-sora/vivianapp-releases/releases/latest`
when opened, at most once every 24 hours (with ETag caching), and supports manual checks in **Settings**.
No GitHub credential or Vivian session is passed. Debug/preview builds do not receive updates.
Publish only `vivian-<tag>.apk` (for example `vivian-v1.1.1.apk`) on the public release repository;
the Android source repo remains private. The in-app updater checks the declared size, GitHub SHA-256
digest, expected package, increasing version code and matching installed signer before asking
the user to install via Android's confirmation screen.

### 1. Create and back up your release keystore (once)

```bash
keytool -genkeypair -v -keystore vivian-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias vivian
```

Back up `vivian-release.jks` and its passwords in multiple safe locations — Android refuses in-place updates if the signing certificate changes. Never commit `.jks` or `keystore.properties` (both are git-ignored).

### 2. Local release build

Copy `keystore.properties.example` to `keystore.properties` (or set `VIVIAN_KEYSTORE_PATH`, `VIVIAN_KEYSTORE_PASSWORD`, `VIVIAN_KEY_ALIAS`, `VIVIAN_KEY_PASSWORD`) and run:

```bash
./gradlew :app:assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

### 3. Private-source CI (optional)

Configure these repository secrets in GitHub:

- `RELEASE_KEYSTORE_BASE64`: base64-encoded `vivian-release.jks`
- `RELEASE_KEYSTORE_PASSWORD`: keystore password
- `RELEASE_KEY_ALIAS`: key alias (e.g. `vivian`)
- `RELEASE_KEY_PASSWORD`: key password

For every release:
1. Increment `versionCode` in `app/build.gradle.kts` and set `versionName` (e.g. `"1.0.1"`).
2. Commit, tag `v1.0.1`, and push (`git push origin main --tags`).
3. `.github/workflows/release.yml` verifies tag == `versionName`, runs `:app:testDebugUnitTest`, builds & verifies `vivian-v1.0.1.apk`, and publishes the GitHub Release in the private source repository. That release does not feed the app.
4. After verifying the stable APK signature and the release metadata, create the matching tag and upload
   the APK to `celestia-sora/vivianapp-releases` as a public, non-prerelease release. Do not upload source,
   keystores, signing configuration, debug APKs, or preview APKs there.
