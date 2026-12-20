package com.example.presentation.screens.phase2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.example.core.model.SessionCompletionStatus
import com.example.core.util.Formatters
import com.example.domain.model.SessionHistoryRecord
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.MetricTile
import com.example.presentation.components.SectionCard

@Composable
fun AnalyticsScreen(
    records: List<SessionHistoryRecord>,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(records, query) {
        records.filter {
            query.isBlank() || it.profileName.contains(query, true) || it.modeLabel.contains(query, true)
        }
    }

    val total = filtered.size
    val succeeded = filtered.count { it.completionStatus == SessionCompletionStatus.COMPLETED }
    val failed = filtered.count { it.completionStatus == SessionCompletionStatus.ERROR }
    val totalActions = filtered.sumOf { it.actionsExecuted }
    val totalDurationMs = filtered.sumOf { it.durationMs }
    val usageByName = remember(filtered) {
        filtered.groupingBy { it.profileName }.eachCount().entries.sortedByDescending { it.value }.take(6)
    }

    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Session Analytics", style = MaterialTheme.typography.headlineMedium)
                    Text("100% real local Room aggregates", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter by workflow or mode…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Sessions", total.toString(), Icons.Filled.Analytics, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    MetricTile("Actions", totalActions.toString(), Icons.Filled.AdsClick, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Successful", succeeded.toString(), Icons.Filled.CheckCircle, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricTile("Errors", failed.toString(), Icons.Filled.ErrorOutline, MaterialTheme.colorScheme.error, Modifier.weight(1f))
                }
                MetricTile("Total Run Duration", Formatters.formatDuration(totalDurationMs), Icons.Filled.Timer, MaterialTheme.colorScheme.tertiary, Modifier.fillMaxWidth())
            }
        }
        if (usageByName.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.Analytics,
                    title = "No analytics yet",
                    message = "Run real automation sessions to populate usage breakdowns and charts."
                )
            }
        } else {
            item {
                SectionCard(title = "Top Workflow / Profile Usage") {
                    val maxCount = usageByName.maxOf { it.value }.coerceAtLeast(1)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        usageByName.forEach { (name, count) ->
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name, style = MaterialTheme.typography.bodySmall)
                                    Text("$count run(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                                    drawRoundRect(trackColor, size = size, cornerRadius = CornerRadius(4f, 4f))
                                    val w = (count.toFloat() / maxCount) * size.width
                                    drawRoundRect(barColor, size = Size(w, size.height), cornerRadius = CornerRadius(4f, 4f))
                                }
                            }
                        }
                    }
                }
            }
            items(filtered.take(15), key = { it.id }) { rec ->
                SectionCard(padding = 12.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.profileName, style = MaterialTheme.typography.titleSmall)
                            Text("${rec.modeLabel} • ${Formatters.formatShortDate(rec.startedAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${rec.actionsExecuted} acts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
