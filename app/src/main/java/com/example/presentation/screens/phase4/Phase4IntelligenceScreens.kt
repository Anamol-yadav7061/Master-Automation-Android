package com.example.presentation.screens.phase4

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.intelligence.adaptive.RecalibrationPreview
import com.example.intelligence.ai.AiDraftUiState
import com.example.intelligence.ocr.OcrMatchMode
import com.example.intelligence.ocr.OcrSearchOutcome
import com.example.intelligence.suggestions.WorkflowSuggestion
import com.example.intelligence.vision.VisualMatchOutcome
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.workflow.model.WorkflowDefinition

@Composable
private fun Phase4TopBar(title: String, subtitle: String, onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AiAssistantScreen(
    consentGranted: Boolean,
    aiState: AiDraftUiState,
    onSetConsent: (Boolean) -> Unit,
    onGenerate: (String) -> Unit,
    onSaveDraftToEditor: (WorkflowDefinition) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    var instruction by remember { mutableStateOf("Scroll down gently 5 times with 1 second pause between swipes") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("ai_assistant_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Phase4TopBar("AI Workflow Assistant", "Consent-gated • Never auto-executes", onBack) }
        item {
            SectionCard(title = "Privacy & Explicit Consent", icon = Icons.Filled.AutoAwesome) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Allow sending instruction to Firebase AI", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Powered by Firebase AI Logic (no API key needed). Offline workflows work 100% without AI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = consentGranted,
                        onCheckedChange = onSetConsent,
                        modifier = Modifier.testTag("ai_consent_switch")
                    )
                }
            }
        }
        item {
            SectionCard(title = "Describe Your Workflow") {
                OutlinedTextField(
                    value = instruction,
                    onValueChange = { instruction = it },
                    label = { Text("Plain-language workflow request") },
                    modifier = Modifier.fillMaxWidth().testTag("ai_instruction_input"),
                    minLines = 3
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onGenerate(instruction) },
                        enabled = aiState !is AiDraftUiState.Generating && aiState !is AiDraftUiState.Streaming,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ai_generate_button")
                    ) { Text("Generate Draft") }
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Clear") }
                }
            }
        }
        when (aiState) {
            is AiDraftUiState.Generating -> item {
                SectionCard(title = "Generating structured workflow...") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            is AiDraftUiState.Streaming -> item {
                SectionCard(title = "Streaming draft (${aiState.partialChars} chars)...") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            is AiDraftUiState.Error -> item {
                SectionCard(title = "Generation Blocked / Failed", elevated = true) {
                    Text(aiState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is AiDraftUiState.Success -> {
                val draft = aiState.draft
                item {
                    SectionCard(
                        title = draft.name,
                        subtitle = "${draft.category} • ${draft.actions.size} proposed actions",
                        trailing = {
                            StatusPill(
                                label = if (draft.validationReport.isValid) "VALID" else "REVIEW",
                                color = if (draft.validationReport.isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                            )
                        }
                    ) {
                        Text(draft.description, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        draft.actions.forEachIndexed { i, act ->
                            Text("${i + 1}. [${act.blockType}] ${act.label} (${act.durationMs}ms)", style = MaterialTheme.typography.bodySmall)
                        }
                        if (draft.warnings.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            draft.warnings.forEach { w ->
                                Text("• $w", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onSaveDraftToEditor(draft.workflow) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_open_draft_button")
                        ) { Text("Review & Edit in Visual Studio") }
                    }
                }
            }
            AiDraftUiState.Idle -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OcrAndVisionScreen(
    ocrOutcome: OcrSearchOutcome?,
    visualOutcome: VisualMatchOutcome?,
    refImageLabel: String,
    onRunOcr: (String, String, OcrMatchMode, Long, Boolean) -> Unit,
    onPickImageUri: (android.net.Uri) -> Unit,
    onRunVisualTest: (Float, Boolean) -> Unit,
    onBack: () -> Unit
) {
    var targetText by remember { mutableStateOf("Continue") }
    var sampleLines by remember { mutableStateOf("Settings\nContinue to Dashboard\nCancel") }
    var matchMode by remember { mutableStateOf(OcrMatchMode.PARTIAL) }
    var secureSim by remember { mutableStateOf(false) }
    var threshold by remember { mutableFloatStateOf(0.80f) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImageUri(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("ocr_vision_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Phase4TopBar("Smart OCR & Vision", "Permitted content & zero-permission Photo Picker", onBack) }
        item {
            SectionCard(title = "Smart OCR Matcher", subtitle = "Baseline text-node matcher (respects secure screens)", icon = Icons.Filled.DocumentScanner) {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Target text") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = sampleLines,
                    onValueChange = { sampleLines = it },
                    label = { Text("Permitted text lines preview") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OcrMatchMode.entries.forEach { m ->
                        FilterChip(selected = matchMode == m, onClick = { matchMode = m }, label = { Text(m.label) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Simulate protected / FLAG_SECURE screen", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = secureSim, onCheckedChange = { secureSim = it })
                }
                Button(
                    onClick = { onRunOcr(targetText, sampleLines, matchMode, 5_000L, secureSim) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ocr_test_button")
                ) { Text("Run OCR Match Test") }
                ocrOutcome?.let { res ->
                    Spacer(modifier = Modifier.height(8.dp))
                    val text = when (res) {
                        is OcrSearchOutcome.Matched -> "Matched ${res.matches.size} item(s): \"${res.selected.text}\" (${(res.selected.confidence * 100).toInt()}%) at (${res.selected.centerX}, ${res.selected.centerY})"
                        is OcrSearchOutcome.NotFound -> "No match across ${res.scannedCount} scanned lines (${res.elapsedMs}ms)."
                        is OcrSearchOutcome.SecureScreenBlocked -> res.reason
                        is OcrSearchOutcome.TimedOut -> "Timed out after ${res.timeoutMs}ms."
                        is OcrSearchOutcome.Unavailable -> res.reason
                    }
                    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            SectionCard(title = "Visual Element Recognition", subtitle = "Offline NCC grayscale template matcher", icon = Icons.Filled.ImageSearch) {
                Text(refImageLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("vision_pick_image_button")
                ) { Text("Pick Reference Image (Photo Picker)") }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Match Threshold: ${(threshold * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = threshold, onValueChange = { threshold = it }, valueRange = 0.5f..0.98f)
                Button(
                    onClick = { onRunVisualTest(threshold, secureSim) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("vision_test_button")
                ) { Text("Run Offline Template Match Test") }
                visualOutcome?.let { v ->
                    Spacer(modifier = Modifier.height(8.dp))
                    val text = when (v) {
                        is VisualMatchOutcome.Matched -> "Found ${v.matches.size} match(es) in ${v.elapsedMs}ms. Best score ${(v.matches.first().score * 100).toInt()}% at (${v.matches.first().centerX}, ${v.matches.first().centerY}). Manual confirmation required: ${v.requiresConfirmation}"
                        is VisualMatchOutcome.NotFound -> "No match above threshold (best ${(v.bestScore * 100).toInt()}%)."
                        is VisualMatchOutcome.SecureScreenBlocked -> v.reason
                        is VisualMatchOutcome.TimedOut -> "Timed out after ${v.elapsedMs}ms."
                        is VisualMatchOutcome.InvalidInput -> v.reason
                    }
                    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun AdaptiveAndSuggestionsScreen(
    workflow: WorkflowDefinition,
    preview: RecalibrationPreview?,
    suggestions: List<WorkflowSuggestion>,
    onPreviewRecalibration: (Int, Int) -> Unit,
    onApplyRecalibration: (WorkflowDefinition) -> Unit,
    onSaveCalibration: (String) -> Unit,
    onAnalyzeSuggestions: () -> Unit,
    onBack: () -> Unit
) {
    var savedW by remember { mutableStateOf("1080") }
    var savedH by remember { mutableStateOf("2400") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("adaptive_suggestions_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Phase4TopBar("Adaptive & Suggestions", "Active workflow: ${workflow.name}", onBack) }
        item {
            SectionCard(title = "Adaptive Recalibration", subtitle = "Detects size/orientation drift before modifying coordinates", icon = Icons.Filled.ScreenRotation) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = savedW, onValueChange = { savedW = it }, label = { Text("Saved Width") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = savedH, onValueChange = { savedH = it }, label = { Text("Saved Height") }, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onPreviewRecalibration(savedW.toIntOrNull() ?: 1080, savedH.toIntOrNull() ?: 2400) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Preview Scaling") }
                    OutlinedButton(
                        onClick = { onSaveCalibration("Active Device") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Save Profile") }
                }
                preview?.let { p ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(p.reason, style = MaterialTheme.typography.bodySmall)
                    if (p.hasSensitiveChanges) {
                        Text("Warning: Sensitive actions detected. Confirm manually before applying.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    p.adjustments.take(6).forEach { adj ->
                        Text("• ${adj.nodeLabel}: ${adj.originalCoords} → ${adj.adjustedCoords}", style = MaterialTheme.typography.labelSmall)
                    }
                    if (p.adjustments.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onApplyRecalibration(p.updatedWorkflow) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Confirm & Apply Adjusted Coords") }
                    }
                }
            }
        }
        item {
            SectionCard(title = "Automation Suggestions", subtitle = "100% local static analyzer (optional)", icon = Icons.Filled.Lightbulb) {
                Button(
                    onClick = onAnalyzeSuggestions,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("analyze_suggestions_button")
                ) {
                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = null)
                    Text("  Analyze Workflow Locally")
                }
            }
        }
        items(suggestions, key = { it.id }) { s ->
            SectionCard(
                title = s.title,
                subtitle = s.kind.label,
                trailing = {
                    StatusPill(
                        label = s.severity,
                        color = when (s.severity) {
                            "ERROR" -> MaterialTheme.colorScheme.error
                            "WARNING" -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.secondary
                        }
                    )
                }
            ) {
                Text(s.detail, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
