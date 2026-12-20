# Master Automation

**Master Automation** is an offline-first Android automation studio. It starts with reliable auto-click and swipe gestures and grows into a complete visual workflow system: build flows from blocks, run and debug them, schedule them, monitor them, and control everything from a floating panel.

Built with **Kotlin, Jetpack Compose, Material 3, Room, DataStore and AccessibilityService**. The app is designed to be understandable, safe and honest about what Android actually allows.

> **In one line:** tap and swipe automatically, or design a full automation workflow visually — without giving up your privacy or your battery.

---

## Why this app exists

Most "auto clicker" apps do one thing and stop. Master Automation is one continuous project that grows with you:

1. **Click and swipe** — precise gestures with timing controls.
2. **Visual Studio** — connect blocks on a canvas instead of writing code.
3. **Engine** — real flows, variables, conditions and loops.
4. **Modes** — Standard, optional Shizuku, optional Root.
5. **Intelligence** — consent-gated AI assistant, text/OCR matching, visual matching.
6. **Control** — queue, scheduling, debugger, replay, recovery and monitoring.
7. **Ecosystem** — dashboard, shortcuts, templates, plugins, privacy center.

Everything works **offline by default**. Online features are optional and always ask first.

---

## Features at a glance

### Core automation
- Single-point, multi-point, sequential, double-tap and long-press clicking.
- Vertical, horizontal, diagonal and custom multi-segment swipes.
- Real gesture execution through Android `AccessibilityService`.
- Floating control panel: Start, Pause, Stop, add point, add swipe, minimize, opacity and size.
- Saved profiles, session history, permission center and global safety limits.
- Graphite Dark / Warm Light / Follow System themes and 5 dashboard layouts.

### Visual Automation Studio
- Pan/zoom node editor with typed ports, minimap, undo/redo, grouping, auto-arrange.
- 50+ built-in blocks in 7 categories plus a custom block builder.
- Variables (`String`, `Number`, `Boolean`, `List`), conditions, loops and expressions.
- Safe test run (no real gestures), step debugger and live execution highlighting.
- Template gallery, version snapshots, crash-recovery checkpoint, scheduler and analytics.
- Validated backup/restore with no extra permission.

### Modes, diagnostics and intelligence
- **Standard** mode needs no root and no Shizuku.
- **Shizuku** and **Root** are opt-in, detected at runtime, logged and never used silently.
- Real capability matrix and a 15-check diagnostics center with copyable report.
- AI workflow assistant (Firebase AI Logic + App Check, explicit consent), permitted text/OCR matching, offline visual template matching, smart conditions, adaptive recalibration, workflow recorder and dependency checker.

### Advanced control and ecosystem
- Multi-workflow manager, bounded action queue, smart scheduler, battery/network/orientation awareness.
- Visual debugger, inspection-only replay, failure recovery, performance profiler, health monitor.
- Custom dashboard, command palette, home-screen shortcuts, offline template marketplace, declarative plugin SDK, privacy control center and compatibility lab.

---

## Install and first run

### Download
Use the APK from the **Releases** page of this repository. On Android, open the downloaded file and allow "Install unknown apps" for your browser/file manager.

### First-launch checklist
1. Choose **English** or **हिंदी**, and a theme.
2. Open **Permission Center** and grant what you actually need:
   - **Accessibility** — required to perform taps and swipes.
   - **Display over other apps** — required for the floating control panel.
   - **Notifications** — required for the ongoing automation status.
   - **Battery optimization → Unrestricted** — recommended for long runs.
3. Create a click profile or open the Studio and load a template.
4. Press **Start** from the floating panel. **Emergency Stop** is always visible.

Core automation works without internet. AI features ask for consent before sending anything.

---

## Device notes: Redmi Note 5 / Redmi Note-series (MIUI / HyperOS)

Master Automation is built for Android phones in general (`minSdk 24`, Android 7.0+) and is primarily targeted at **Redmi 12 5G / Android 15 / ARM64**. The same setup steps apply to **Redmi Note 5, Redmi Note 5 Pro and other Redmi Note / "Redmi Note HD" variants** running MIUI or HyperOS.

Xiaomi devices are powerful but aggressive with background apps. For reliable automation on a Redmi Note 5 / Note-series device, do this once after installing:

| Setting | Where | What to do |
| --- | --- | --- |
| Allow restricted settings | App info → ⋮ (top right) | Enable it **before** trying to turn on Accessibility for a sideloaded APK. On Android 13–15 this is mandatory. |
| Accessibility | Settings → Additional settings → Accessibility | Enable **Master Automation Service**, then allow all prompts. |
| Display over other apps | Settings → Apps → Manage permissions / Special permissions | Allow it so the floating panel can appear. |
| Autostart | Security app → Apps → Autostart | Turn **ON** for Master Automation. |
| Battery saver | Settings → Battery | Set to **No restrictions / Unrestricted** for this app. |
| Recent apps lock | Recent apps → app card → lock | Keeps the service from being cleared. |
| Notifications | App info → Notifications | Allow, so the foreground service notice stays visible. |
| Date & time | Settings → Additional settings | Use automatic time if you rely on the scheduler. |

**What to expect honestly**
- If the device is in Battery Saver or Ultra Battery Saver, runs may pause or stop. This is an Android/OEM rule, not an app bug.
- Scheduled tasks can be delayed by Doze; the app tells you when a restriction is detected instead of pretending it is fine.
- Secure screens (banking apps, lock screen, password fields, `FLAG_SECURE`) cannot be automated or captured. This is intentional.
- Older Redmi Note 5 devices may run Android 9/10 with older MIUI. Use **Standard mode** first; Shizuku/Root are optional and only for supported operations.
- Physical-device testing on Redmi Note 5 hardware has **not** been performed in this build environment. Treat the device steps as setup guidance, not a certification.

---

## Build from source

### Requirements
- JDK 17 or newer (JDK 21 recommended).
- Android SDK with **API 37** (`compileSdk`/`targetSdk`) and **minSdk 24**.
- Android Studio (latest stable) or the included Gradle wrapper.

### Commands
```bash
git clone https://github.com/Anamol-yadav7061/Master-Automation-Android.git
cd Master-Automation-Android

./gradlew :app:testDebugUnitTest          # unit + Robolectric tests
./gradlew :app:assembleDebug              # debug APK
./gradlew :app:assembleRelease            # signed release APK (needs keystore env vars)
```

**Release signing:** set `KEYSTORE_PATH`, `STORE_PASSWORD` and `KEY_PASSWORD` before `assembleRelease`. Never commit the keystore or passwords.

Output: `app/build/outputs/apk/release/app-release.apk`

### Configuration
- No client-side Gemini API key is required or packaged. Firebase AI Logic uses App Check attestation.
- Offline automation does not need Firebase at all.

## Automated releases (one command)

The same setup is installed on **all repositories in this GitHub account**. It is defined once in `.github/workflows/apk-release-reusable.yml` here and called from every repo by `.github/workflows/release-apk.yml`. Non-Android repos skip safely instead of creating a release.

New repositories are picked up automatically: `.github/workflows/bootstrap-repos.yml` runs every hour (and can be run manually) and adds the caller workflow plus the three signing secrets to any repo that does not have them yet.

Behaviour in any repository:

- Push an `.apk` file to `main` → that exact APK is published as the latest release.
- Push any other file to `main` → the app is built from source, signed with the release key, and published as the latest release.
- Run it manually with one command:

```bash
gh workflow run release-apk.yml --repo Anamol-yadav7061/Master-Automation-Android
```

You can also open **Actions → Build and Release APK → Run workflow** in GitHub.

Every run creates a unique tag `v1.0.<run number>` and marks that release as **Latest**. Signing material is stored only in repository secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) and is never committed.

---

## Privacy and safety

- No secret screen recording, no password/form collection.
- No automatic execution of imported workflows.
- No silent privileged operations; Shizuku/Root are explicit and logged.
- Safety Guard enforces duration, action and repetition limits.
- Emergency Stop is always reachable.
- Privacy Center shows what is stored, what was imported/exported and lets you clear local data.
- Declarative plugins only — no arbitrary code execution.

See `PERMISSIONS.md`, `PRIVACY_AND_SECURITY.md` and `KNOWN_LIMITATIONS.md` for the full details.

---

## Project structure

```
app/src/main/java/com/example/
  automation/       click, swipe, gesture dispatcher, accessibility service, queue
  core/             models, settings and utilities
  data/             Room database, DataStore and repositories
  domain/           models and repository contracts
  engine/           block catalog, expression engine and fiber runtime
  ecosystem/        dashboard, marketplace, plugins, privacy, compatibility
  intelligence/     AI assistant, OCR, visual matcher, conditions, recorder
  integration/      capability matrix, Shizuku and Root managers
  monitoring/       profiler, health and replay
  overlay/          floating panel
  presentation/     Compose screens, navigation and components
```

### Documentation
- `SPEC.md` — product specification
- `BLOCKS.md` — block catalog
- `FEATURE_MATRIX.md` — what is implemented
- `ARCHITECTURE.md` — architecture notes
- `BUILD_INSTRUCTIONS.md` — build details
- `PERMISSIONS.md`, `PRIVACY_AND_SECURITY.md`
- `SHIZUKU_SETUP.md`, `ROOT_SETUP.md`
- `TROUBLESHOOTING.md`, `KNOWN_LIMITATIONS.md`
- `TEST_REPORT.md`, `CHANGELOG.md`, `RELEASE_NOTES.md`
- `FINAL_COMPLETION_REPORT.md` and phase reports

---

## Status

The app is released as a working automation suite with the phases described above. Some items are deliberately limited (bitmap OCR, arbitrary rotation-tolerant visual matching, dynamic plugins) and are documented in `KNOWN_LIMITATIONS.md`. Failed or untested items are never reported as passed.

Made with care for people who want automation without losing control of their device.
