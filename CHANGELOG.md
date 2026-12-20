# Changelog — ANAMOL AUTOMATION

## v6.0.0 (Phases 4, 5 & 6 Final Release)
- Renamed application branding to **ANAMOL AUTOMATION** (preserving `applicationId = "com.aistudio.anamolautoclicker.krmtxp"`).
- **Database v3**: Added non-destructive `MIGRATION_2_3` with 7 new Room tables (`device_calibrations`, `recorded_sessions`, `execution_replays`, `recovery_history`, `installed_plugins`, `custom_shortcuts`, `privacy_audit_logs`).
- **Phase 4**: Provisioned Firebase AI Logic + App Check (`AppCheckHelper.kt`, `AiWorkflowAssistant.kt`), `SmartOcrEngine`, `VisualMatcher`, 10-condition `SmartConditionEvaluator` integrated into `WorkflowExecutionEngine`, `AdaptiveCalibrator`, `WorkflowSuggestionEngine`, `WorkflowRecorder`, `TimelineEditor`, `WorkflowComparator`, and `WorkflowDependencyManager`.
- **Phase 5**: Added `MultiWorkflowManager`, `ActionQueueManager`, `SmartScheduleEvaluator`, `BatteryMonitor`, `NetworkMonitor`, `OrientationProfileManager`, live `DebuggerAndReplayScreen`, `FailureRecoveryManager`, `PerformanceProfiler`, 12-check `AutomationHealthMonitor`, and `SmartErrorExplainer`.
- **Phase 6**: Added `DashboardCustomizeScreen`, `ShortcutsPaletteScreen` + home-screen pinning + intent deep links, offline-first `WorkflowMarketplace`, declarative `PluginSdk`, `PrivacyCenterProvider` with deletion controls, and `CompatibilityLab`.
- Verified **44/44** unit/Robolectric tests passing and debug APK built (`32M`).

## v3.0.0 (Phase 3)
- Added optional Shizuku and Root integration managers, 3-Mode selector, Capability Matrix, and 15-check Diagnostics Center.

## v2.0.0 (Phase 2)
- Added Visual Automation Studio, custom blocks, variables, template gallery, scheduler, analytics, version snapshots, crash checkpoints, and JSON backup/restore (Room v2 + `MIGRATION_1_2`).

## v1.0.0 (Phase 1)
- Core Auto Click & Swipe engines, AccessibilityService integration, floating overlay, Safety Guard, profiles, history, and Permission Center (Room v1 + DataStore).
