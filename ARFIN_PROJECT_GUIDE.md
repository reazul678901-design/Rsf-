# ARFIN AI — Complete Project, API, Testing & APK Build Guide

## 1. Architecture Overview
- **Platform**: Android (Kotlin + Jetpack Compose + Material 3, `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`)
- **No Mandatory Login**: Launches directly into ARFIN AI with a local anonymous profile ID stored in DataStore and all conversations, memories, macros, tasks, and images persisted locally in Room (`arfin_ai_local.db`).
- **AI Engine (`com.example.ai.ArfinAiEngine`)**:
  - Powered by **Firebase AI Logic (`Firebase.ai`)** + **Firebase App Check**.
  - Default model: `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic failover to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) on transient timeouts/429/503 errors.
  - Selectable models in Chat & Settings: `gemini-4-hydrogen`, `gemini-3.5-flash-lite`, `gemini-3.8-flash`, `gemini-4-argon`.
  - Image generation: `gemini-nano-banana-2.1` (1K resolution, aspect ratios `1:1`, `16:9`, `9:16`, `4:3`, `3:4`).
  - Multimodal Vision & OCR: CameraX live frame capture + Android Photo Picker (`PickVisualMedia`) + Active Screen UI text via `ArfinAccessibilityService`.
- **Voice & Wake System (`com.example.voice.ArfinVoiceManager`, `ArfinVoiceService`)**:
  - Android `SpeechRecognizer` with live RMS waveform & voice activity detection, multilingual locales (`en-US`, `bn-BD`, `hi-IN`).
  - Android `TextToSpeech` with pitch, speed, volume, voice presets, and interruptible playback.
  - Wake word (`Hey ARFIN`) & Sleep command (`Goodnight ARFIN`) with visible foreground notification (`foregroundServiceType="microphone"`).
- **Web Research (`com.example.research.WebResearchEngine`)**:
  - Live multi-source REST queries to Wikipedia API, DuckDuckGo Instant Answer API, HackerNews Algolia API, Open-Meteo Weather API, and live URL HTML extraction.
- **Document Studio (`com.example.files.DocumentManagerEngine`)**:
  - Real on-device creation of `.pdf` (`PdfDocument`), `.docx`, `.xlsx`, `.pptx`, and `.zip` (Office Open XML), PDF page rendering (`PdfRenderer`), and `FileProvider` sharing.
- **Coding Studio (`com.example.coding.CodingStudioBridge`)**:
  - HTML/CSS/JS, Python, Kotlin generation + live `WebView` preview + GitHub REST API push + Vercel REST deployment + ZIP export.
- **Phone Control, PC Link & Smart Home**:
  - App launcher, Camera2 flashlight, AudioManager volume, System brightness (`WRITE_SETTINGS`), Contacts search, Dialer/SMS/WhatsApp/WhatsApp Business intents, Notification Listener & RemoteInput replies, Live Wallpaper (`ArfinWallpaperService`), LAN PC Link HTTP client, and Smart Home webhook controller.
- **Encrypted Credential Storage (`com.example.core.SecureCredentialStore`)**:
  - Uses Android Keystore AES-256-GCM to encrypt Voice Guardian PIN hash, GitHub PAT, Vercel token, PC Bridge token, and Smart Home token locally.

## 2. External Requirements & Optional Tokens
- **Firebase AI Logic (Gemini API)**: Provisioned automatically via Firebase App Check (`app/google-services.json` + `firebase_applet_config.xml`). Note: `gemini-nano-banana-2.1` image generation and `gemini-4-argon` require the Firebase project to be on the Blaze plan if quota limits apply.
- **Optional Integrations (Configured inside ARFIN Settings -> N. Advanced)**:
  - GitHub Personal Access Token (for private/write repo pushes)
  - Vercel API Token (for direct website deployments)
  - PC Companion HTTP Server on LAN (`http://<PC_IP>:8765` handling `/ping`, `/task`, `/upload`)
  - Smart Home Local/Cloud Webhook URLs (e.g., Home Assistant / ESPHome / Tasmota endpoints)

## 3. Feature Testing Checklist & Verification Report
| Feature Module | Verification Status | Notes |
|---|---|---|
| Splash, Branding & No-Login Launch | Verified (Compile + Unit Test) | Opens directly with local anonymous profile `arfin-local-*` |
| AI Chat & Model Switching | Verified (Compile + Firebase AI Logic) | Streaming `sendMessageStream` + failover + Bengali/English/Hindi |
| Voice Assistant, Wake & Sleep | Verified (Compile + Logic Test) | `SpeechRecognizer` + `TextToSpeech` + `ArfinVoiceService` FGS |
| Voice Guardian | Verified (Compile + Logic Test) | Voice energy check + mandatory UI/PIN confirmation |
| AI Vision (CameraX + Photo Picker + Screen) | Verified (Compile) | Runtime `CAMERA` check + `PickVisualMedia` + Accessibility nodes |
| Deep Research & Website Analyzer | Verified (Compile) | Multi-source REST fetch + live URL parser + citation separation |
| AI Image Generator | Verified (Compile) | `gemini-nano-banana-2.1` + PNG save + `FileProvider` share |
| Coding & Website Studio | Verified (Compile) | Live `WebView` preview + GitHub/Vercel REST + ZIP export |
| Document & File Manager | Verified (Compile) | Real `.pdf`, `.docx`, `.xlsx`, `.pptx`, `.zip` generation & share |
| Study Mode & Whiteboard | Verified (Compile) | Structured Gemini lesson JSON + touch drawing Canvas |
| Agent Mode & Task Macros | Verified (Compile + Unit Test) | Multi-step planner, approval gate, Room persistence & FGS |
| Long-Term Memory Vault | Verified (Compile) | Local Room CRUD, search, and auto-extraction |
| Phone Control, Calls, WA, Notifs | Verified (Compile) | Torch, Volume, Brightness, Apps, Contacts, Dial, WA, NotificationListener |
| PC Link & Smart Home | Verified (Compile) | OkHttp LAN bridge + Smart Home webhook controller |
| Complete Settings (A–N) & Auto-Save | Verified (Compile + Unit Test) | DataStore auto-save (`Saving...` / `Saved`) + Live Wallpaper picker |
| Robolectric Offline Caveat | Documented | Robolectric 4.16.1 requires network access on first run to fetch `android-all` JAR; pure JVM unit tests run offline via `./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest`. |

## 4. APK Build & Installation Instructions
1. Build Debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
2. Build Release APK / App Bundle (configure release keystore env vars `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` if building release):
   ```bash
   ./gradlew :app:assembleRelease
   ```
3. Install on Android device via ADB or AI Studio Export:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
