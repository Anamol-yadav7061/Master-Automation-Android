# Capability Matrix

Live runtime statuses are computed inside the app by `CapabilityMatrixProvider` (`Modes & Integrations → Capability Matrix`).

| Feature | Standard Mode | Shizuku Mode | Root Mode | Required Permissions | Min Android |
| --- | --- | --- | --- | --- | --- |
| Single & Multi-Point Tap | Runtime check (`AVAILABLE` / `SERVICE_DISCONNECTED` / `PERMISSION_REQUIRED`) | Runtime Shizuku status | Runtime Root status | `AccessibilityService` | Android 7.0+ (10+ rec.) |
| Swipe & Multi-Segment Paths | Runtime check | Runtime Shizuku status | Runtime Root status | `AccessibilityService` | Android 7.0+ (10+ rec.) |
| Floating Control Panel | Runtime overlay check | Runtime overlay check | Runtime overlay check | `SYSTEM_ALERT_WINDOW` | Android 8.0+ (FGS) |
| Visual Workflow Studio | Available | Available | Available | None (local Room) | Android 7.0+ |
| Safe Test Run & Debugger | Available | Available | Available | None (simulation) | Android 7.0+ |
| Backup & Restore (SAF) | Available | Available | Available | Zero-permission SAF | Android 7.0+ |
| Scheduler (`AllowWhileIdle`) | Available / Restricted if battery-optimized | Same | Same | Battery Unrestricted recommended | Android 7.0+ |
| Privileged Binder API | Unsupported | Runtime Shizuku status | Unsupported | Shizuku Authorization + API client | Android 10+ |
| Explicit Superuser Ops | Unsupported | Unsupported | Runtime Root status | Root `su` Authorization | Rooted device |
| Protected Screens Bypass | Restricted | Restricted | Restricted | Disallowed by policy | All versions |
