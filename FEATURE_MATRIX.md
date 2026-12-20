# Feature Matrix — ANAMOL AUTOMATION (Phases 1–6)

| Phase | Feature | Module / Screen | Verification Status |
|---|---|---|---|
| 1 | Auto Click & Swipe Engine | `ClickEngineScreen`, `SwipeEngineScreen` | Unit/Robolectric tested; hardware gestures unverified |
| 1 | Floating Overlay & Safety Guard | `OverlayController`, `FloatingOverlayService` | Build verified; live window overlay unverified |
| 1 | Profiles, History & Settings | `ProfilesScreen`, `HistoryScreen`, `SettingsScreen` | Robolectric tested (`Room` + `DataStore`) |
| 2 | Visual Automation Studio | `VisualStudioScreen`, `StudioHubScreen` | Unit/Robolectric tested |
| 2 | Custom Blocks, Variables, Templates | `CustomBlocksScreen`, `VariablesScreen`, `TemplateGalleryScreen` | Unit/Robolectric tested |
| 2 | Scheduler, Analytics, Backup, Versions | `SchedulerScreen`, `AnalyticsScreen`, `BackupScreen`, `VersionHistoryScreen` | Unit/Robolectric tested |
| 3 | Shizuku & Root Optional Modes | `IntegrationsScreen`, `RootDashboardScreen` | Graceful non-privileged failure verified |
| 3 | Capability Matrix & Diagnostics | `CapabilityMatrixScreen`, `DiagnosticsScreen` | Unit tested (15 checks) |
| 4 | AI Workflow Assistant (Firebase AI) | `AiAssistantScreen`, `AiWorkflowAssistant` | JSON parser tested; live network call unverified |
| 4 | Smart OCR Engine (text-node) | `OcrAndVisionScreen`, `SmartOcrEngine` | Unit tested (`supportsImageOcr = false`) |
| 4 | Visual Element Recognition (NCC) | `OcrAndVisionScreen`, `VisualMatcher` | Unit tested on synthetic templates |
| 4 | Smart If/Else (10 Conditions) | `SmartConditionEvaluator` | Unit tested (all 10 types) |
| 4 | Adaptive Automation & Suggestions | `AdaptiveAndSuggestionsScreen` | Unit tested |
| 4 | Recorder & Timeline Editor | `RecorderAndTimelineScreen` | Unit tested (password exclusion, undo/redo) |
| 4 | Version Compare & Dependencies | `VersionCompareScreen`, `DependencyReportScreen` | Unit tested |
| 5 | Multi-Workflow Manager & Queue | `MultiWorkflowScreen`, `ActionQueueScreen` | Unit tested (dedupe, cap 50, emergency stop) |
| 5 | Battery / Network / Orientation | `MonitoringHubScreen`, `DeviceAwareMonitors` | Unit & Robolectric tested |
| 5 | Debugger & Inspection Replay | `DebuggerAndReplayScreen` | Build & repository tested |
| 5 | Recovery, Profiler, Health (12), Errors | `RecoveryAndProfilerScreen`, `MonitoringSuite` | Unit tested |
| 6 | Custom Dashboard | `DashboardCustomizeScreen` | Build verified; wired to `DashboardLayoutConfig` |
| 6 | Shortcuts & Command Palette | `ShortcutsPaletteScreen`, `CommandShortcutManager` | Unit tested + deep-link wired |
| 6 | Template Marketplace (Offline-First) | `MarketplaceScreen`, `WorkflowMarketplace` | Robolectric tested (strict import validation) |
| 6 | Plugin Developer SDK (Declarative) | `PluginSdkScreen`, `PluginSdk` | Robolectric tested (rejects dex/script/unknown cap) |
| 6 | Privacy Control Center | `PrivacyCenterScreen`, `PrivacyCenterProvider` | Robolectric tested (7 disclosures, deletion controls) |
| 6 | Compatibility Lab | `CompatibilityLabScreen`, `CompatibilityLab` | Robolectric tested (verdicts & restrictions) |
