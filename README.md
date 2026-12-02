# ScrollEd — Stops Doomscrolling

ScrollEd is an Android app that pauses only the addictive part of social media (Instagram Reels,
YouTube Shorts, the TikTok feed) while keeping chats and notifications usable. To get scroll time
back, you prove you studied: snap your notes, pass a 3-question quiz generated from them, and the
feeds unlock for a set time. When the urge to scroll hits, a feed of **Study Reels** made from your
own notes takes its place.

**[Download the latest APK →](../../releases/latest)**

### Two builds

| Build | Shield | Installs from a browser |
| --- | --- | --- |
| **ScrollEd Lite** (`lite` flavor) | Locks whole short-video apps during focus hours using Usage access + a "Display over other apps" overlay from a foreground service | Yes, everywhere |
| **ScrollEd Full** (`full` flavor) | Pauses only Reels / Shorts / the TikTok feed through an AccessibilityService | Blocked by Play Protect *enhanced fraud protection* in pilot regions such as India; install with ADB or via Google Play |

Play Protect automatically blocks browser- or file-manager-sideloaded apps that declare an Accessibility
service in those regions, which is why the Lite build exists. See the release notes for install options.

## Features

| Area | What it does |
| --- | --- |
| Reels Shield | `AccessibilityService` inspects the view tree for Reels/Shorts containers and covers only those screens with a `WindowManager` overlay. DMs, profiles and normal videos stay open. |
| Proof of study | CameraX capture (or gallery / typed notes) → on-device OCR with Google ML Kit Text Recognition v2 → editable review. |
| Micro-quiz | 3 multiple-choice questions, 80% pass mark. Built offline on the phone, or by Gemini / OpenAI when an API key is added. |
| Study Reels | Endless vertical feed of revision reels from your notes with Android TextToSpeech voice-over and line-by-line highlighting. |
| Anti-reuse | Notes are SHA-256 hashed; the same notes can earn one unlock per 24 h. |
| Insights | Reels blocked, study points, day streak, weekly unlock chart, quiz history, short-video screen time (`UsageStatsManager`). |
| Controls | Per-app protection, focus hours, unlock duration (5–30 min), engine choice. |
| Storage & security | Room database for notes, quizzes, reels and block events; `EncryptedSharedPreferences` for the API key, unlock timer and settings. |

## Design

The UI follows the "Ink & Signal" system described in [`docs/DESIGN.md`](docs/DESIGN.md): warm paper and ink,
one vermilion accent, Fraunces + Figtree typography (SIL OFL, see `licenses/`).

## Tech stack

Kotlin · Jetpack Compose (Material 3) · Navigation Compose · Room · CameraX · ML Kit Text Recognition ·
OkHttp · EncryptedSharedPreferences · AccessibilityService · WindowManager · UsageStatsManager · TextToSpeech.
Minimum Android 10 (API 29), target API 35.

## Project layout

```
app/src/main/java/com/scrolled/app/
├── MainActivity.kt          navigation shell + bottom bar
├── service/ShieldOverlay.kt   shared lock overlay + blocking rules
(src/full)  ScrollGuardService.kt   Reels-only shield via Accessibility
(src/lite)  LiteGuardService.kt     whole-app shield via UsageStats + overlay
├── ai/                      OCR, offline quiz generator, Gemini/OpenAI client
├── data/                    Room database, encrypted preferences
├── ui/screens/              Home, Scan, Review, Quiz, Result, Study Reels, Progress, Settings, Onboarding
└── util/                    permissions, usage stats, hashing, time helpers
```

## Build

Open the folder in Android Studio (Ladybug or newer) and run, or:

```bash
gradle assembleLiteRelease assembleFullRelease   # Gradle 8.11+, JDK 17
```

Every push builds an APK in GitHub Actions. A commit to `main` whose message contains `[release]` (or a `v*` tag) publishes a release using the version in `VERSION`.
Signing uses the `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` repository secrets.

## Using AI quizzes (optional)

Settings → *Quiz & Study Reel engine* → choose **Gemini** or **OpenAI** and paste your API key.
Defaults: `gemini-2.5-flash` and `gpt-4o-mini` (editable). Only the OCR text is sent; if the call fails the
offline generator is used automatically.

## Notes on detection

Reels/Shorts detection relies on view IDs used by the current Instagram and YouTube apps
(`clips_viewer_view_pager`, `reel_recycler`, …). These can change when those apps update; the ID
lists live at the bottom of `ScrollGuardService.kt`.
