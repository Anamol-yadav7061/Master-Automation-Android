# Privacy & Security — ANAMOL AUTOMATION

## Core Commitments
- **Zero Hidden Telemetry**: No analytics SDKs, ad trackers, or silent background data uploads.
- **Offline-First Core**: Clicking, swiping, workflows, OCR text matching, visual template matching, scheduling, marketplace templates, backups, and diagnostics all work completely offline.
- **Consent-Gated AI**: Firebase AI Logic (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`) is disabled until the user explicitly enables the consent toggle in **AI Workflow Assistant**. Prompts sent are logged locally in the Privacy Audit Log.
- **Network Permission Honesty**: Enabling Firebase AI Logic merges `android.permission.INTERNET` into the APK manifest. `ACCESS_NETWORK_STATE` is declared for on-demand network status checks.
- **Protected Screens & Passwords**: `FLAG_SECURE`, banking apps, lock screens, and system password dialogs are never bypassed. The Workflow Recorder explicitly excludes password-field events.
- **No Auto-Execution**: AI-generated drafts, imported marketplace JSON workflows, and execution replays **never** execute touch gestures automatically.
- **No Dynamic Code Loading**: The Plugin Developer SDK strictly accepts declarative JSON manifests with allowlisted capabilities and rejects `dexPath`, `nativeLib`, `jarUrl`, `scriptCode`, and unknown capabilities (Google Play policy compliant).
- **Zero Broad Storage Permissions**: Reference image selection uses the zero-permission Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
- **Least-Privilege Modes**: Shizuku and Root integrations are strictly optional and never auto-escalate privileges.
- **User Deletion Controls**: Users can clear session history, delete local recordings, clear replay/recovery logs, and purge the local privacy audit log directly from **Privacy Control Center**.
