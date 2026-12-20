# MASTER AUTOMATION — Platform Specification (`SPEC.md`)

**Brand:** `MASTER AUTOMATION`  
**Subtitle:** *Advanced Android Automation Platform*  
**Version:** `10.0.0`  
**Languages:** English (`values/`) & Hindi (`values-hi/`)

## Package ID Continuity Notice
- Active `namespace`: `com.example`
- Active `applicationId`: `com.aistudio.anamolautoclicker.krmtxp` (preserved intentionally so provisioned Firebase AI Logic `app/google-services.json`, App Check, and Room v1→v3 user data continuity remain intact).
- Recommended standalone Play Store `applicationId` for fresh publication: `com.masterautomation.app`.

## Architecture Overview
- **Core Click & Swipe Engine:** AccessibilityService gesture dispatcher (`canRetrieveWindowContent = false`), overlay floating panel (`specialUse` foreground service), Room v3 + DataStore persistence.
- **Visual Studio & Intelligence (Phases 2–6):** Node-based workflow editor, custom blocks, variables, scheduler, analytics, backup/restore, Shizuku/Root isolated diagnostics, consent-gated AI draft assistant (Firebase AI Logic), ML Kit OCR, visual matching, debugger, replay, profiler, shortcuts, marketplace, declarative plugin SDK, privacy center, compatibility lab.
- **Super Master Platform (Phases 7–10):**
  - **10 Wait How Studio UI Transitions:** Squash Toggle, Hold to Confirm, Magnetic Button, Tab Pill Glide, Skeleton Handoff, Button to Progress, Origin-Aware Menu, Search Expand, Velocity Tilt, Liquid Heart — all honoring `MotionMode` (`Cinematic` / `Balanced` / `Off`) and `Calm Mode`.
  - **Flow + Fiber Cooperative Runtime:** Per-fiber isolated variable maps, `ProceedMode` (`IMMEDIATELY` / `WHEN_CHANGED`), `fork`, `subroutine`, `failureCatch`, JSON snapshot serialization, Live Fiber Comet stream, transparent 30-running-block indicator.
  - **Expression Engine (104 Functions):** `+a = +b`, `++a = ++b`, `!a = !b`, `array[-1]`, `+"0xFF"`, string interpolation `"{Now;dateFormat;MMM dd}"`, and 104 implemented functions.
  - **16-Category Block Catalog (418 Documented Reference Total):** Representative Tier-1 blocks classified honestly (`Supported`, `Permission Req.`, `Limited`, `Roadmap`).
  - **Cross-Place System:** Consent-gated `RelayEngine`, `masterautomation://` `DeepLinkHandoffHub`, `PlaceTriggerManager` with OEM battery caveat.
  - **Cinematic Suite:** `StarPlasterScreen` (optional local-offline profile gate, Calm Mode poster, SKIP, Emergency Stop always reachable), offline 36s `PromoVideoScreen` (Hindi + English captions, muted default), `CinematicStudioScreen` (Flow Cinema, Gesture Constellation, Scene Packs, Mastery Rings, Draw-a-Star Easter egg).
  - **Offline HTML Help:** Bundled `assets/help/en/index.html` and `assets/help/hi/index.html` rendered in a locked-down WebView (JS off, file access off, network blocked).

## Safety & Policy Commitments
- Zero hidden telemetry or background exfiltration.
- Zero password or protected-screen recording (`FLAG_SECURE` respected).
- Zero dynamic executable code loading (`.dex`, `.jar`, `.so`).
- No strobe flashes >3 Hz; Calm Mode & Reduce Motion settle instantaneously.
- Emergency Stop is never blocked by animations, promo playback, or local profile gates.
