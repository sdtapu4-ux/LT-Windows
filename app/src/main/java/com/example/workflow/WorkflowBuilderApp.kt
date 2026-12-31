package com.example.workflow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.database.WorkflowEntity
import com.example.database.WorkflowLogEntity
import com.example.ui.theme.FluentBlueDarkPrimary
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentPurple
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.FluentTeal
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun WorkflowBuilderApp(
    workflows: List<WorkflowEntity>,
    logs: List<WorkflowLogEntity>,
    onUpsertWorkflow: (WorkflowEntity) -> Unit,
    onDeleteWorkflow: (String) -> Unit,
    onInsertLog: (WorkflowLogEntity) -> Unit,
    onClearLogs: () -> Unit,
    onExecuteAction: (String, String) -> Unit,
    onToast: (String) -> Unit,
) {
    val density = LocalDensity.current
    var tab by remember { mutableStateOf("LIST") } // LIST, EDITOR, LOGS
    var editing by remember { mutableStateOf<WorkflowEntity?>(null) }
    val nodes = remember { mutableStateListOf<WorkflowNode>() }
    var showAddNode by remember { mutableStateOf(false) }

    fun openEditor(wf: WorkflowEntity) {
        editing = wf
        nodes.clear()
        nodes.addAll(WorkflowEngine.parseNodes(wf.nodesJson))
        tab = "EDITOR"
    }

    fun runWorkflow(wf: WorkflowEntity) {
        val parsed = WorkflowEngine.parseNodes(wf.nodesJson)
        val res = WorkflowEngine.execute(parsed, onExecuteAction)
        onUpsertWorkflow(wf.copy(lastRunMillis = System.currentTimeMillis()))
        onInsertLog(WorkflowLogEntity(workflowName = wf.name, status = res.status, summary = res.summary))
        onToast("${wf.name}: ${res.summary}")
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LT Workflow Builder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = tab == "LIST", onClick = { tab = "LIST" }, label = { Text("Workflows (${workflows.size})") })
            if (editing != null) {
                FilterChip(selected = tab == "EDITOR", onClick = { tab = "EDITOR" }, label = { Text("Canvas") })
            }
            FilterChip(selected = tab == "LOGS", onClick = { tab = "LOGS" }, label = { Text("Logs (${logs.size})") })
        }

        when (tab) {
            "LIST" -> {
                Button(onClick = {
                    val wf = WorkflowEntity(
                        id = UUID.randomUUID().toString(),
                        name = "New Workflow",
                        description = "Custom visual node flow",
                        nodesJson = WorkflowEngine.encodeNodes(listOf(WorkflowNode("n1", "TRIGGER", "Manual Start", "MANUAL", xDp = 36f, yDp = 30f))),
                        enabled = false,
                    )
                    onUpsertWorkflow(wf)
                    openEditor(wf)
                }) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Create Workflow")
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(workflows, key = { it.id }) { wf ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(wf.name + if (wf.isTemplate) " [Template]" else "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(wf.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { runWorkflow(wf) }) { Icon(Icons.Rounded.PlayArrow, "Run") }
                                IconButton(onClick = { openEditor(wf) }) { Text("Edit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) }
                                IconButton(onClick = {
                                    onUpsertWorkflow(wf.copy(id = UUID.randomUUID().toString(), name = "${wf.name} Copy", isTemplate = false, enabled = false))
                                    onToast("Duplicated workflow")
                                }) { Icon(Icons.Rounded.ContentCopy, "Duplicate", modifier = Modifier.size(18.dp)) }
                                Switch(checked = wf.enabled, onCheckedChange = { onUpsertWorkflow(wf.copy(enabled = it)) })
                                if (!wf.isTemplate) {
                                    IconButton(onClick = { onDeleteWorkflow(wf.id) }) {
                                        Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            "EDITOR" -> {
                val wf = editing ?: return@Column
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { showAddNode = true }) { Text("Add Node", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(onClick = {
                        val check = WorkflowEngine.validateGraph(nodes)
                        if (!check.valid) onToast(check.error ?: "Invalid graph")
                        else {
                            val updated = wf.copy(nodesJson = WorkflowEngine.encodeNodes(nodes), updatedAtMillis = System.currentTimeMillis())
                            onUpsertWorkflow(updated)
                            editing = updated
                            onToast("Saved & validated workflow")
                        }
                    }) { Text("Save", style = MaterialTheme.typography.labelSmall) }
                    Button(onClick = {
                        val updated = wf.copy(nodesJson = WorkflowEngine.encodeNodes(nodes))
                        onUpsertWorkflow(updated)
                        runWorkflow(updated)
                    }) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Run", style = MaterialTheme.typography.labelSmall)
                    }
                }
                // Visual node canvas with drawn connection lines & draggable cards
                Box(modifier = Modifier.fillMaxWidth().weight(1f).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))) {
                    Canvas(Modifier.fillMaxSize()) {
                        val byId = nodes.associateBy { it.id }
                        nodes.forEach { src ->
                            val dst = src.nextId?.let { byId[it] } ?: return@forEach
                            val p1 = with(density) { Offset((src.xDp + 90f).dp.toPx(), (src.yDp + 48f).dp.toPx()) }
                            val p2 = with(density) { Offset((dst.xDp + 90f).dp.toPx(), dst.yDp.dp.toPx()) }
                            drawLine(Color(0xFF3B82F6), p1, p2, strokeWidth = 5f)
                        }
                    }
                    nodes.forEachIndexed { idx, node ->
                        val color = when (node.category) {
                            "TRIGGER" -> FluentSuccess
                            "LOGIC" -> FluentPurple
                            "DATA" -> FluentTeal
                            else -> FluentBlueDarkPrimary
                        }
                        Surface(
                            modifier = Modifier
                                .offset { with(density) { IntOffset(node.xDp.dp.toPx().roundToInt(), node.yDp.dp.toPx().roundToInt()) } }
                                .width(190.dp)
                                .pointerInput(node.id) {
                                    detectDragGestures { ch, drag ->
                                        ch.consume()
                                        val cur = nodes[idx]
                                        nodes[idx] = cur.copy(
                                            xDp = (cur.xDp + drag.x / density.density).coerceIn(0f, 320f),
                                            yDp = (cur.yDp + drag.y / density.density).coerceIn(0f, 360f),
                                        )
                                    }
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.5.dp, color),
                            shadowElevation = 4.dp,
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(node.category, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
                                    Text(node.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    if (node.value.isNotBlank()) Text(node.value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                if (nodes.size > 1) {
                                    IconButton(onClick = {
                                        val removedId = node.id
                                        nodes.removeAt(idx)
                                        for (i in nodes.indices) {
                                            if (nodes[i].nextId == removedId) nodes[i] = nodes[i].copy(nextId = null)
                                        }
                                    }) { Icon(Icons.Rounded.Delete, "Remove node", modifier = Modifier.size(16.dp), tint = FluentDanger) }
                                }
                            }
                        }
                    }
                }
            }
            "LOGS" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(enabled = logs.isNotEmpty(), onClick = onClearLogs) { Text("Clear Logs") }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(logs, key = { it.id }) { l ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Text("${l.workflowName} [${l.status}]", style = MaterialTheme.typography.titleSmall)
                                Text(l.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddNode) {
        var label by remember { mutableStateOf("Show Notice") }
        var cat by remember { mutableStateOf("ACTION") }
        var action by remember { mutableStateOf("SHOW_NOTIFICATION") }
        var value by remember { mutableStateOf("Hello from workflow!") }
        AlertDialog(
            onDismissRequest = { showAddNode = false },
            title = { Text("Add Workflow Node") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("ACTION", "LOGIC", "DATA").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(label, { label = it }, label = { Text("Node Label") }, singleLine = true)
                    if (cat == "ACTION") {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("SHOW_NOTIFICATION", "OPEN_MODULE", "SET_THEME", "START_TIMER").forEach { a ->
                                FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a.take(8), style = MaterialTheme.typography.labelSmall) })
                            }
                        }
                    }
                    OutlinedTextField(value, { value = it }, label = { Text("Value") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val newId = "n_${UUID.randomUUID().toString().take(6)}"
                    val last = nodes.lastOrNull()
                    val y = (last?.yDp ?: 24f) + 78f
                    if (last != null) {
                        nodes[nodes.lastIndex] = last.copy(nextId = newId)
                    }
                    nodes.add(WorkflowNode(newId, cat, label.ifBlank { "Step" }, action, value.trim(), xDp = 36f, yDp = y.coerceAtMost(320f)))
                    showAddNode = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddNode = false }) { Text("Cancel") } },
        )
    }
}
