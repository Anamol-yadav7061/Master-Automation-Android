# ANAMOL AUTOMATION — Phase 4 Known Limitations

- **Bitmap OCR**: No ML Kit text-recognition AAR is bundled. `SmartOcrEngine` honestly reports `supportsImageOcr = false` and performs exact/partial matching on permitted text-node candidates and preview lines.
- **Network Permission**: Adding Firebase AI Logic introduces `android.permission.INTERNET` via transitive manifest merge. Offline automation never requires internet and AI prompts require an explicit user consent toggle.
- **Live Screen Capture**: Protected screens (`FLAG_SECURE`, banking apps, lock screen, system password dialogs) cannot be captured, matched, or recorded.
- **Visual Template Matching**: Downscaled NCC works well for crisp UI icons at matching scale/orientation; rotation/scale invariance is out of scope.
- **Recorder Capture Scope**: Captures explicit user-initiated tap/swipe events in-session and excludes password fields.
