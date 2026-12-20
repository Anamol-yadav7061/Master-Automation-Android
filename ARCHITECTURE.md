# Architecture — ANAMOL AUTOMATION

## Layer Overview
- **Presentation (`presentation/`)**: Jetpack Compose Material 3 (`Graphite Dark` default theme), Navigation Compose (`AppDestination`, 6 top-level tabs + 27 secondary destinations, responsive `NavigationBar` / `NavigationRail` at `700.dp`), `MainViewModel`, `StudioViewModel`, and `EcosystemViewModel` backed by `StateFlow`.
- **Automation & System (`automation/`, `accessibility/`, `overlay/`, `integration/`, `system/`)**:
  - `AnamolAccessibilityService` (`GestureDescription` dispatch)
  - `FloatingOverlayService` (`specialUse` foreground service)
  - `ActionQueueManager` (bounded in-memory queue, max 50, duplicate guard)
  - `ShizukuIntegrationManager` & `RootIntegrationManager` (optional least-privilege adapters)
  - `BatteryMonitor` (sticky broadcast) & `NetworkMonitor` (on-demand `ConnectivityManager`)
- **Workflow Engine (`workflow/`)**: Graph models, `WorkflowExecutionEngine` (integrated with `SmartConditionEvaluator`), `VariableEngine`, `WorkflowValidator`, `WorkflowJsonCodec`, `WorkflowRecorder`, `TimelineEditor`, `WorkflowComparator`, `WorkflowDependencyManager`, `MultiWorkflowManager`, `SmartScheduleEvaluator`, `FailureRecoveryManager`.
- **Intelligence (`intelligence/`)**:
  - `AiWorkflowAssistant` + `AppCheckHelper` (Firebase AI Logic + App Check, consent-gated)
  - `SmartOcrEngine` (permitted text-node matching)
  - `VisualMatcher` (pure-Kotlin downscaled NCC template matching)
  - `AdaptiveCalibrator` & `OrientationProfileManager`
  - `WorkflowSuggestionEngine` (local static analysis)
- **Ecosystem & Governance (`ecosystem/`, `monitoring/`)**:
  - `CommandShortcutManager` (21 searchable commands + `ShortcutManagerCompat` pinning)
  - `WorkflowMarketplace` (offline catalog + validated JSON import)
  - `PluginSdk` (declarative manifest validator; zero dynamic code loading)
  - `PrivacyCenterProvider`, `CompatibilityLab`, `MonitoringSuite`
- **Persistence (`data/`)**:
  - **Room Database v3 (`AnamolDatabase`)**: Non-destructive `MIGRATION_1_2` and `MIGRATION_2_3`.
    - v1: `automation_profiles`, `session_history`
    - v2: `workflows`, `custom_blocks`, `variables`, `workflow_versions`, `scheduled_tasks`, `crash_checkpoints`, `backup_records`
    - v3: `device_calibrations`, `recorded_sessions`, `execution_replays`, `recovery_history`, `installed_plugins`, `custom_shortcuts`, `privacy_audit_logs`
  - **DataStore (`SettingsDataStore`)**: User preferences, theme, safety presets, and dashboard layout.
