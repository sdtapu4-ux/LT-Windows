package com.example.appsuggestions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard
import com.example.database.AppUsageEntity
import java.util.Calendar

@Composable
fun SmartSuggestionsApp(
    usageList: List<AppUsageEntity>,
    trackingEnabled: Boolean,
    onSetTrackingEnabled: (Boolean) -> Unit,
    onLaunchKey: (String) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onToggleHide: (String, Boolean) -> Unit,
    onClearAll: () -> Unit,
) {
    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val timeContext = when (currentHour) {
        in 5..11 -> "Morning Focus"
        in 12..17 -> "Afternoon Flow"
        in 18..22 -> "Evening Unwind"
        else -> "Late Night"
    }
    val visible = remember(usageList) { usageList.filterNot { it.isHiddenSuggestion } }
    val pinned = remember(visible) { visible.filter { it.isPinnedSuggestion } }
    val contextual = remember(visible, currentHour) {
        visible.filter { kotlin.math.abs(it.lastHourOfDay - currentHour) <= 2 }.sortedByDescending { it.launchCount }.take(5)
    }
    val frequent = remember(visible) { visible.sortedByDescending { it.launchCount }.take(8) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("smart_suggestions_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Local Privacy Engine") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("On-Device Usage Tracking", style = MaterialTheme.typography.bodyMedium)
                        Text("Stored strictly in local Room DB. Never leaves your phone.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = trackingEnabled, onCheckedChange = onSetTrackingEnabled)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onClearAll, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear All Activity Data")
                }
            }
        }

        if (pinned.isNotEmpty()) {
            item { Text("Pinned Suggestions", style = MaterialTheme.typography.titleSmall) }
            items(pinned, key = { "pin_${it.itemKey}" }) { item ->
                SuggestionRow(item, onLaunchKey, onTogglePin, onToggleHide)
            }
        }

        item { Text("Contextual • $timeContext", style = MaterialTheme.typography.titleSmall) }
        if (contextual.isEmpty()) {
            item { Text("Open a few apps to build local time-based suggestions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(contextual, key = { "ctx_${it.itemKey}" }) { item ->
                SuggestionRow(item, onLaunchKey, onTogglePin, onToggleHide)
            }
        }

        item { Text("Most Frequently Used", style = MaterialTheme.typography.titleSmall) }
        if (frequent.isEmpty()) {
            item { Text("No usage history yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(frequent, key = { "freq_${it.itemKey}" }) { item ->
                SuggestionRow(item, onLaunchKey, onTogglePin, onToggleHide)
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    item: AppUsageEntity,
    onLaunchKey: (String) -> Unit,
    onTogglePin: (String, Boolean) -> Unit,
    onToggleHide: (String, Boolean) -> Unit,
) {
    Surface(
        onClick = { onLaunchKey(item.itemKey) },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.label, style = MaterialTheme.typography.bodyMedium)
                Text("Opened ${item.launchCount} time(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onTogglePin(item.itemKey, !item.isPinnedSuggestion) }) {
                Icon(Icons.Rounded.PushPin, "Pin", tint = if (item.isPinnedSuggestion) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { onToggleHide(item.itemKey, true) }) {
                Icon(Icons.Rounded.VisibilityOff, "Hide suggestion", modifier = Modifier.size(18.dp))
            }
        }
    }
}
