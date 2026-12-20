# Permissions Guide — ANAMOL AUTOMATION

ANAMOL AUTOMATION follows strict least-privilege Android permissions:

| Permission / Declaration | Purpose | Required For |
| --- | --- | --- |
| `AccessibilityService` (`canRetrieveWindowContent="false"`) | Dispatch user-configured tap & swipe gestures via `GestureDescription` | Standard Mode click, swipe, and gesture workflow execution |
| `SYSTEM_ALERT_WINDOW` | Render the floating control panel & point reticle | Floating Control Panel overlay |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keep floating panel responsive with Emergency Stop notification | Overlay & active sessions (Android 14/15) |
| `POST_NOTIFICATIONS` | Display ongoing session status & quick Emergency Stop control | Android 13+ foreground notifications |
| `ACCESS_NETWORK_STATE` | On-demand network connectivity check (no background polling) | Network-aware Smart If/Else conditions & Privacy Center status |
| `INTERNET` (merged via Firebase AI Logic) | Optional consent-gated workflow draft requests via Firebase AI + App Check | AI Workflow Assistant only (all core automation works offline) |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (Settings shortcut) | Prevent HyperOS/Doze from killing Accessibility mid-session | Long sessions & reliable scheduling |
| `<queries>` for `moe.shizuku.privileged.api` | Detect optional Shizuku app installation on Android 11+ | Shizuku Dashboard status only |

## Explicitly NOT Requested
- Zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `MANAGE_EXTERNAL_STORAGE`) — Backup & Restore uses Android SAF and Visual Template Picker uses the zero-permission Android Photo Picker (`PickVisualMedia`).
- Zero exact-alarm privileged permissions (`SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`) — Scheduler uses battery-friendly `setAndAllowWhileIdle`.
- Zero hidden telemetry, analytics SDKs, or secret background recording.
