# ULTRON — Native Android Holographic HUD (Kotlin + Jetpack Compose + OpenGL ES 3.0)

Full-English native Android application inspired by Tony Stark's J.A.R.V.I.S. / Ultron holographic lab UI and built to connect directly to your **ULTRON Brain Cloudflare Worker (`v9.3`)**.

## Key Features
- **Real 3D Holographic Core (`OpenGL ES 3.0` + GLSL Shaders):**
  - `1,600`-node Fibonacci neural particle sphere with radial glow & audio-reactive breathing
  - Inner wireframe geodesic icosahedron plasma cage
  - Three counter-rotating 3D orbital gyroscope rings with precision tick marks
  - Interactive touch 3D orbit drag + tap shockwave pulse
  - Power-save throttle (`60fps` → `15fps`)
- **4 Core States & 3 Mode Palettes:**
  - States: `STANDBY`, `LISTENING`, `PROCESSING`, `SPEAKING`, `OFFLINE // SLEEP`
  - Modes: `ULTRON` (ice cyan + Stark crimson), `JARVIS` (calm cyan + warm gold), `SLEEP` (dim amber, zero API calls)
- **Native Voice Pipeline:**
  - Android `SpeechRecognizer` + `TextToSpeech`
  - Barge-in support (tap core or mic to interrupt speaking immediately)
  - Hard kill-switch generation counter so cancelled mic sessions can never stay open
  - Auto-pauses mic while speaking to prevent self-triggering
- **Connected Worker Endpoints:**
  - `GET /`, `GET /brain?live=true`, `POST /sync-brain`, `GET/POST /city`, `GET /prayer`, `GET/POST /mode`, `GET/POST/DELETE /memory`, `POST /chat`
  - Persistent `brain_hits` source chips stay attached under every AI reply
- **Desk Tools & Telemetry:**
  - Live device clock, battery %, RAM %, and network status
  - Live weather via Open-Meteo Geocoding API (no fake Cairo fallback)
  - Prayer times, Pomodoro focus timer (25:00), and Quran Radio live stream
  - Home-screen widget (`ULTRON // TAP TO LISTEN`) launching directly into voice mode
- **Security:** No API keys or secrets are hardcoded. Enter `x-ultron-key` inside **Settings** (stored locally via Jetpack DataStore).

## How to Build the APK (2 Options)

### Option 1: GitHub Actions (No Android Studio Needed)
1. Create a new private GitHub repository and upload all files from this folder.
2. Open the **Actions** tab → **Build ULTRON APK** (runs automatically on push to `main`, or click **Run workflow**).
3. Download **`ULTRON-debug-apk`** from the workflow artifacts and install the `.apk` on your Android phone.

### Option 2: Android Studio
1. Open this folder in **Android Studio Ladybug** or newer (JDK 17, Android SDK 35).
2. Let Gradle sync, connect your Android phone with USB debugging, and press **Run**.
3. First launch: open **Settings** (gear icon) and enter your `x-ultron-key`.
