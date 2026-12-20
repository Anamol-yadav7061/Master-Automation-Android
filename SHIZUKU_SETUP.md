# Shizuku Setup Guide (Optional)

Shizuku Mode is **completely optional**. Standard Mode (AccessibilityService) works independently without Shizuku.

## Prerequisites
1. Android 11+ (recommended for Wireless Debugging) or Android 10 with ADB.
2. Official Shizuku app (`moe.shizuku.privileged.api`) installed on the device.

## Setup Steps
1. Open the official **Shizuku** app and start the Shizuku service via **Wireless Debugging** (or ADB).
2. Return to **ANAMOL AUTOMATION → Modes & Integrations**.
3. Tap **Refresh** to verify package detection and service status.
4. If the runtime Shizuku API client library (`rikka.shizuku:api`) is bundled in a future custom build, tap **Authorize** to grant permission explicitly.

## Current Build Note
Because this project avoids adding unverified external Maven artifacts, the current APK performs real `PackageManager` installation/version detection and dynamically probes `rikka.shizuku.Shizuku` via reflection at runtime. If the client AAR is not bundled, the dashboard honestly reports **Restricted** while keeping Standard Mode 100% functional.

## What Shizuku Does NOT Provide
- Unrestricted Root filesystem access
- Bypassing protected screens (banking, DRM, password/lock screens)
- Silent permission grants without user approval
