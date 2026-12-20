# PHASE 4 IMPLEMENTATION PLAN — ANAMOL AUTOMATION

## Audit Summary (Phases 1–3 Baseline)
- **Package / Namespace**: `namespace = "com.example"`, `applicationId = "com.aistudio.anamolautoclicker.krmtxp"`, `minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`.
- **Database**: Room `AnamolDatabase` v2 with `MIGRATION_1_2` (Phase 1 tables: profiles, history; Phase 2 tables: workflows, custom blocks, variables, workflow_versions, schedules, analytics, crash checkpoints). Will extend non-destructively with `MIGRATION_2_3`.
- **Automation & Workflow Engines**:
  - `ClickEngine`, `SwipeEngine`, `GestureDispatcher`, `AnamolAccessibilityService`, `AutomationController`.
  - `WorkflowExecutionEngine`, `WorkflowValidator`, `WorkflowSafetyGuard`, `ConflictDetector`, `VariableEngine`, `WorkflowJsonCodec`, `AutomationScheduler`, `BackupManager`.
  - `ShizukuIntegrationManager`, `RootIntegrationManager`, `CapabilityMatrixProvider`, `DiagnosticsCenter`.
- **Test Baseline**: 25/25 unit & Robolectric tests passing (`@Config(sdk = [36])`).

## Scope (Phase 4 — Features 1–12; No Phase 6)
### Stage 2 — Smart Automation Intelligence (`com.example.intelligence.*`)
1. **AI Workflow Assistant** (`ai/AiWorkflowAssistant.kt`, `AiWorkflowModels.kt`):
   - Consent-gated natural-language → structured workflow draft via Firebase AI Logic (`gemini-4-hydrogen` `ThinkingLevel.LOW` + `gemini-3.5-flash-lite` `ThinkingLevel.MINIMAL` failover, `Schema.obj(...)` JSON output).
   - No mandatory API key, offline automation stays 100% functional, explicit consent toggle before any cloud request, editable draft preview, `WorkflowValidator` validation, never auto-executes.
   - Graceful fallback if user declines Firebase setup (honestly labeled interface notice, no hardcoded REST/API key).
2. **Smart OCR Engine** (`ocr/SmartOcrEngine.kt`):
   - Honest `OcrEngine` interface supporting permitted `AccessibilityNodeInfo` text extraction (user-opted, password/sensitive excluded) + bitmap text-line analyzer stub/hook for optional ML Kit integration.
   - Exact/partial match, multi-match, confidence scoring, target selection, configurable timeout, preview, secure-screen error handling.
3. **Visual Element Recognition** (`vision/VisualMatcher.kt`):
   - Real pure-Kotlin downscaled grayscale normalized cross-correlation (NCC) / SAD template matcher.
   - Zero-permission Android Photo Picker (`PickVisualMedia`) reference images, matching threshold, NMS multi-match, timeout, preview coordinates, manual confirmation, downscale optimization.
4. **Smart If/Else Engine** (`conditions/SmartConditionEvaluator.kt`):
   - 10 condition types: `TEXT_EXISTS`, `TEXT_NOT_EXISTS`, `VISUAL_DETECTED`, `VISUAL_NOT_DETECTED`, `VARIABLE_COMPARE`, `TIMER_ELAPSED`, `PERMISSION_GRANTED`, `NETWORK_AVAILABLE`, `BATTERY_THRESHOLD`, `WORKFLOW_RESULT`.
   - Integrated directly into `WorkflowExecutionEngine`.
5. **Adaptive Automation** (`adaptive/AdaptiveCalibrator.kt`):
   - Detects screen-size / orientation drift vs. saved device-specific calibration profiles, previews scaled coordinates, asks confirmation before applying, never silently alters sensitive actions.
6. **Automation Suggestions** (`suggestions/WorkflowSuggestionEngine.kt`):
   - Local static workflow analyzer flagging repeated action runs, missing error handling, missing stop conditions, excessive repetition, invalid dependencies, and reusable component opportunities.

### Stage 3 — Advanced Workflow System (`com.example.workflow.*`)
7. **Workflow Recorder** (`recorder/WorkflowRecorder.kt`):
   - Explicit start/stop gesture recording (tap & swipe), edit actions, preview, save as workflow, convert to reusable component, never records secretly or captures passwords/sensitive forms.
8. **Workflow Timeline Editor** (`timeline/TimelineEditor.kt`):
   - Synchronized linear timeline projection of graph nodes & delays, reorder, edit delays, duplicate, delete, undo/redo, timing preview.
9. **Reusable Workflow Components**:
   - Extend `CustomBlocks` & editor with explicit input/output parameters, edit/update, dependency validation, library management.
10. **Workflow Version Control**:
    - Extend `workflow_versions` with auto/manual snapshots, descriptions, timestamps, restore, rename, delete, preserving user data.
11. **Workflow Comparison** (`diff/WorkflowComparator.kt`):
    - Structural diff: added/removed actions, modified params, changed conditions, changed variables, changed execution order.
12. **Workflow Dependency Manager** (`deps/WorkflowDependencyManager.kt`):
    - Pre-execution report checking required permissions, variables, custom blocks, subworkflows, automation engines, Android API compatibility, missing resources, invalid connections.

### Stage 4 — UI Integration
- Rename branding everywhere to **`ANAMOL AUTOMATION`** (keep `applicationId` unchanged).
- Preserve Graphite Dark / Light / Follow System, existing bottom navigation, and layout presets.
- Add clean hub entries & dedicated Phase 4 screens under `com.example.presentation.screens.phase4`.

### Stage 5 — Testing & Verification
- Unit tests (`Phase4UnitTest.kt`), Robolectric tests (`MIGRATION_2_3`, app name, repos, safe guards), `compile_applet`, `./gradlew :app:testDebugUnitTest :app:assembleDebug`.
- Output `PHASE_4_COMPLETION_REPORT.md`, `PHASE_4_TEST_REPORT.md`, `PHASE_4_KNOWN_LIMITATIONS.md`.
