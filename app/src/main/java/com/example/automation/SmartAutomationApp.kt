package com.example.automation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.database.AutomationLogEntity
import com.example.database.AutomationRuleEntity
import com.example.ui.theme.FluentDanger
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit

@Composable
fun SmartAutomationApp(
    rules: List<AutomationRuleEntity>,
    logs: List<AutomationLogEntity>,
    batteryPercent: Int,
    isCharging: Boolean,
    isConnected: Boolean,
    onUpsertRule: (AutomationRuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit,
    onInsertLog: (AutomationLogEntity) -> Unit,
    onClearLogs: () -> Unit,
    onExecuteSafeAction: (String, String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("RULES") }
    var showCreate by remember { mutableStateOf(false) }
    var confirmRule by remember { mutableStateOf<AutomationRuleEntity?>(null) }

    fun runRule(rule: AutomationRuleEntity, userConfirmed: Boolean) {
        val ctx = AutomationEngine.RuntimeContext(
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            isConnected = isConnected,
            currentHour24 = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            userConfirmed = userConfirmed,
        )
        val (ok, reason) = AutomationEngine.evaluateCondition(rule.conditionType, rule.conditionValue, ctx)
        if (!ok) {
            if (rule.conditionType == "REQUIRE_CONFIRM") {
                confirmRule = rule
                return
            }
            onUpsertRule(rule.copy(lastRunMillis = System.currentTimeMillis(), lastStatus = reason))
            onInsertLog(AutomationLogEntity(ruleName = rule.name, status = "SKIPPED", detail = reason))
            onToast(reason)
            return
        }
        onExecuteSafeAction(rule.actionType, rule.actionValue)
        onUpsertRule(rule.copy(lastRunMillis = System.currentTimeMillis(), lastStatus = "Executed: ${rule.actionType}"))
        onInsertLog(AutomationLogEntity(ruleName = rule.name, status = "SUCCESS", detail = "${rule.actionType} (${rule.actionValue})"))
        onToast("Executed ${rule.name}")
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LT Smart Automation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f), shape = MaterialTheme.shapes.small) {
            Text(
                "Safe launcher automations via WorkManager. Never executes shell commands or sends messages silently. Android battery optimization may defer scheduled runs.",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(8.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = tab == "RULES", onClick = { tab = "RULES" }, label = { Text("Rules (${rules.count { it.enabled }} active)") })
            FilterChip(selected = tab == "LOGS", onClick = { tab = "LOGS" }, label = { Text("Logs (${logs.size})") })
            Button(onClick = { showCreate = true }) {
                Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("New", style = MaterialTheme.typography.labelSmall)
            }
        }

        if (tab == "RULES") {
            if (rules.isEmpty()) {
                Text("No automation rules yet. Tap New to create a safe, user-controlled rule.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(rules, key = { it.id }) { r ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(r.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text("${r.triggerType} → ${r.actionType} (${r.actionValue})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Text("Cond: ${r.conditionType} • ${r.lastStatus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { runRule(r, false) }) { Icon(Icons.Rounded.PlayArrow, "Run now") }
                                    Switch(checked = r.enabled, onCheckedChange = { en ->
                                        onUpsertRule(r.copy(enabled = en))
                                        if (en && r.triggerType == "TIME") {
                                            val req = PeriodicWorkRequestBuilder<AutomationWorker>(12, TimeUnit.HOURS)
                                                .setInputData(Data.Builder().putString("rule_name", r.name).putString("message", r.actionValue.ifBlank { "Scheduled reminder" }).build())
                                                .build()
                                            WorkManager.getInstance(context).enqueueUniquePeriodicWork("lt_auto_${r.id}", ExistingPeriodicWorkPolicy.UPDATE, req)
                                            onToast("Scheduled via WorkManager")
                                        } else if (!en) {
                                            WorkManager.getInstance(context).cancelUniqueWork("lt_auto_${r.id}")
                                        }
                                    })
                                    IconButton(onClick = {
                                        WorkManager.getInstance(context).cancelUniqueWork("lt_auto_${r.id}")
                                        onDeleteRule(r.id)
                                    }) { Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(enabled = logs.isNotEmpty(), onClick = onClearLogs) { Text("Clear Logs") }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(logs, key = { it.id }) { l ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text("${l.ruleName} [${l.status}]", style = MaterialTheme.typography.titleSmall)
                            Text(l.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    confirmRule?.let { r ->
        AlertDialog(
            onDismissRequest = { confirmRule = null },
            title = { Text("Approve Automation") },
            text = { Text("Run \"${r.name}\" (${r.actionType}: ${r.actionValue})?") },
            confirmButton = { Button(onClick = { confirmRule = null; runRule(r, true) }) { Text("Approve & Run") } },
            dismissButton = { TextButton(onClick = { confirmRule = null }) { Text("Cancel") } },
        )
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var triggerType by remember { mutableStateOf("MANUAL") }
        var condType by remember { mutableStateOf("NONE") }
        var condVal by remember { mutableStateOf("") }
        var actionType by remember { mutableStateOf("SHOW_NOTIFICATION") }
        var actionVal by remember { mutableStateOf("Time to focus!") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Automation Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Rule Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("MANUAL", "TIME", "BATTERY_LOW").forEach { t ->
                            FilterChip(selected = triggerType == t, onClick = { triggerType = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("NONE", "BATTERY_MIN", "REQUIRE_CONFIRM").forEach { c ->
                            FilterChip(selected = condType == c, onClick = { condType = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    if (condType == "BATTERY_MIN") {
                        OutlinedTextField(condVal, { condVal = it }, label = { Text("Min Battery % (e.g. 25)") }, singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("SHOW_NOTIFICATION", "OPEN_MODULE", "SET_THEME", "START_TIMER").forEach { a ->
                            FilterChip(selected = actionType == a, onClick = { actionType = a }, label = { Text(a.replace("_", " "), style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(actionVal, { actionVal = it }, label = { Text("Action Value (msg / DARK / EDUCATION_CENTER)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onUpsertRule(AutomationRuleEntity(UUID.randomUUID().toString(), name.trim(), triggerType, "", condType, condVal.trim(), actionType, actionVal.trim(), enabled = false))
                        showCreate = false; onToast("Automation rule created (disabled until enabled)")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}
