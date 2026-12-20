# Known Limitations — ANAMOL AUTOMATION v6.0.0

1. **Physical Device Testing Pending**: No emulator/ADB/Redmi 12 5G hardware is accessible in the build container; real gesture injection, floating overlay ergonomics, and MIUI/HyperOS battery behaviors require on-device verification.
2. **Bitmap OCR**: No ML Kit OCR AAR is bundled; `SmartOcrEngine` honestly reports `supportsImageOcr = false` and performs matching over permitted text-node candidates and preview lines.
3. **Internet Permission via Firebase AI**: Adding Firebase AI Logic merges `android.permission.INTERNET`. All non-AI features remain 100% offline, and AI requests require explicit user consent.
4. **Protected Screens**: Android `FLAG_SECURE`, banking apps, lock screens, and system password fields cannot be automated, captured, or recorded.
5. **Android 13–15 Sideloaded Accessibility**: Requires enabling *Allow restricted settings* under App Info before toggling Accessibility on.
6. **Doze & Scheduling**: Exact alarms may be deferred by Android Doze or OEM battery savers unless battery optimization is set to Unrestricted.
7. **Queue Persistence**: The Action Queue is held in memory for low-overhead cancellation and resets on OS process death.
8. **Declarative Plugins Only**: Dynamic code execution is intentionally blocked for security and Google Play compliance.
9. **Visual Template Matching**: Downscaled grayscale NCC expects matching scale and orientation; arbitrary rotation/scale invariance is out of scope.
10. **Shizuku/Root Optionality**: Standard Mode works without either integration; privileged commands never run silently.
