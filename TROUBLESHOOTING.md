# Troubleshooting Guide

## Redmi 12 5G / Xiaomi HyperOS / Android 15
- **Accessibility toggles off or shows "Restricted setting":** For sideloaded APKs on Android 13–15, open **App Info → ⋮ (top right) → Allow restricted settings**, then enable ANAMOL AUTOMATION in Accessibility Settings.
- **Automation stops mid-session:** Open **Diagnostics Center → Battery Settings** and set battery saver to **No restrictions / Unrestricted**.
- **Scheduled tasks run late:** Android Doze and HyperOS process limits may defer `setAndAllowWhileIdle` alarms. Keep the app unrestricted in battery settings.

## Shizuku Mode
- **Shows "Unsupported":** Official Shizuku (`moe.shizuku.privileged.api`) is not installed. Standard Mode requires no Shizuku.
- **Shows "Restricted":** Shizuku app is detected, but the optional `rikka.shizuku:api` client AAR is not bundled in this build.
- **Shows "Service Disconnected":** Start Shizuku via Wireless Debugging or ADB, then return and tap Refresh.

## Root Mode
- **Shows "Unsupported":** No `su` binary was found in standard paths (`/system/bin/su`, `/system/xbin/su`, etc.).
- **Auth Denied / Error:** Check your superuser manager prompt and ensure you enabled the Root Mode toggle before tapping **Request Auth**.

## Backup & Restore
- **"Backup validation failed":** Only valid JSON files exported by `ANAMOL_AUTO_CLICKER` with schemaVersion ≥ 1 are accepted. Existing data is never modified when validation fails.
