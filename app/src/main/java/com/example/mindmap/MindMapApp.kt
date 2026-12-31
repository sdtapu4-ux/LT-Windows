package com.example.mindmap

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.MindMapProjectEntity
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.LocalAcrylicColors
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class MindNode(
    val id: String = UUID.randomUUID().toString(),
    val parentId: String? = null,
    val label: String,
    val notes: String = "",
    val x: Float,
    val y: Float,
    val colorHex: Long = 0xFF3B82F6,
    val collapsed: Boolean = false,
)

@Composable
fun MindMapApp(
    projects: List<MindMapProjectEntity>,
    onUpsertProject: (MindMapProjectEntity) -> Unit,
    onDeleteProject: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    var projectId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var mapName by remember { mutableStateOf("Study Mind Map") }
    val nodes = remember { mutableStateListOf<MindNode>().apply { addAll(mindTemplate("Study")) } }
    var selectedId by remember { mutableStateOf<String?>(nodes.firstOrNull()?.id) }
    var showEdit by remember { mutableStateOf(false) }
    var showOpen by remember { mutableStateOf(false) }

    val visibleNodes = remember(nodes.toList()) {
        val collapsedIds = nodes.filter { it.collapsed }.map { it.id }.toSet()
        fun isHidden(node: MindNode): Boolean {
            var p = node.parentId
            var guard = 0
            while (p != null && guard++ < 20) {
                if (p in collapsedIds) return true
                p = nodes.firstOrNull { it.id == p }?.parentId
            }
            return false
        }
        nodes.filterNot(::isHidden)
    }

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(encodeNodes(nodes).toByteArray(Charsets.UTF_8)) }
            onToast("Mind map exported as JSON")
        }
    }
    val exportSvg = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(exportMindSvg(visibleNodes).toByteArray(Charsets.UTF_8)) }
            onToast("Mind map exported as SVG")
        }
    }
    val exportPng = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val bmp = renderMindBitmap(visibleNodes)
            context.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            onToast("Mind map exported as PNG")
        }
    }

    fun autoLayout() {
        val root = nodes.firstOrNull { it.parentId == null } ?: return
        val rIdx = nodes.indexOfFirst { it.id == root.id }
        nodes[rIdx] = root.copy(x = 60f, y = 240f)
        val children = nodes.filter { it.parentId == root.id }
        children.forEachIndexed { i, child ->
            val ci = nodes.indexOfFirst { it.id == child.id }
            val cy = 80f + i * 110f
            nodes[ci] = child.copy(x = 300f, y = cy)
            val grand = nodes.filter { it.parentId == child.id }
            grand.forEachIndexed { g, gc ->
                val gi = nodes.indexOfFirst { it.id == gc.id }
                nodes[gi] = gc.copy(x = 540f, y = cy + (g - (grand.size - 1) / 2f) * 76f)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { showOpen = true }) { Icon(Icons.Rounded.FolderOpen, contentDescription = "Open mind map") }
            IconButton(
                onClick = {
                    onUpsertProject(MindMapProjectEntity(projectId, mapName, "Custom", encodeNodes(nodes), System.currentTimeMillis()))
                    onToast("Saved \"$mapName\"")
                },
                modifier = Modifier.testTag("mindmap_save_btn"),
            ) { Icon(Icons.Rounded.Save, contentDescription = "Save mind map") }
            IconButton(onClick = { autoLayout(); onToast("Auto-layout applied") }) { Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Auto layout") }
            TextButton(onClick = { exportPng.launch("${mapName.replace(" ", "_")}.png") }) { Text("PNG") }
            TextButton(onClick = { exportSvg.launch("${mapName.replace(" ", "_")}.svg") }) { Text("SVG") }
            TextButton(onClick = { exportJson.launch("${mapName.replace(" ", "_")}.json") }) { Text("JSON") }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = false,
                onClick = {
                    val parent = nodes.firstOrNull { it.id == selectedId } ?: nodes.firstOrNull()
                    val count = nodes.count { it.parentId == parent?.id }
                    val child = MindNode(
                        parentId = parent?.id,
                        label = "Idea ${nodes.size}",
                        x = (parent?.x ?: 60f) + 210f,
                        y = ((parent?.y ?: 200f) + count * 90f).coerceAtLeast(40f),
                        colorHex = listOf(0xFF10B981L, 0xFF8B5CF6L, 0xFFF59E0BL, 0xFFEC4899L)[nodes.size % 4],
                    )
                    nodes.add(child)
                    selectedId = child.id
                },
                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Add Child") },
            )
            listOf("Study", "Project", "Goals").forEach { tpl ->
                FilterChip(
                    selected = false,
                    onClick = { nodes.clear(); nodes.addAll(mindTemplate(tpl)); selectedId = nodes.firstOrNull()?.id; mapName = "$tpl Mind Map" },
                    label = { Text(tpl) },
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(8.dp)
                .background(if (acrylic.isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC), RoundedCornerShape(12.dp)),
        ) {
            val paint = remember {
                Paint().apply { isAntiAlias = true; textAlign = Paint.Align.CENTER; textSize = 22f; color = android.graphics.Color.WHITE }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(visibleNodes) {
                        detectTapGestures { pos ->
                            val hit = visibleNodes.lastOrNull { pos.x in it.x..(it.x + 170f) && pos.y in it.y..(it.y + 64f) }
                            selectedId = hit?.id
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { p ->
                                val hit = visibleNodes.lastOrNull { p.x in it.x..(it.x + 170f) && p.y in it.y..(it.y + 64f) }
                                if (hit != null) selectedId = hit.id
                            },
                            onDrag = { change, drag ->
                                val id = selectedId ?: return@detectDragGestures
                                val idx = nodes.indexOfFirst { it.id == id }
                                if (idx >= 0) {
                                    change.consume()
                                    val n = nodes[idx]
                                    nodes[idx] = n.copy(x = (n.x + drag.x).coerceAtLeast(8f), y = (n.y + drag.y).coerceAtLeast(8f))
                                }
                            },
                        )
                    },
            ) {
                visibleNodes.forEach { n ->
                    val parent = visibleNodes.firstOrNull { it.id == n.parentId } ?: return@forEach
                    drawLine(Color(0xFF64748B), Offset(parent.x + 170f, parent.y + 32f), Offset(n.x, n.y + 32f), strokeWidth = 4f)
                }
                visibleNodes.forEach { n ->
                    val sel = n.id == selectedId
                    drawRoundRect(Color(n.colorHex), Offset(n.x, n.y), Size(170f, 64f), CornerRadius(32f))
                    if (sel) drawRoundRect(Color.White, Offset(n.x, n.y), Size(170f, 64f), CornerRadius(32f), style = Stroke(3f))
                    drawContext.canvas.nativeCanvas.drawText(n.label.take(14), n.x + 85f, n.y + 40f, paint)
                }
            }
        }

        selectedId?.let { id ->
            val node = nodes.firstOrNull { it.id == id } ?: return@let
            Surface(color = acrylic.panelBackground, border = BorderStroke(1.dp, acrylic.panelBorder), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(node.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        val idx = nodes.indexOfFirst { it.id == id }
                        if (idx >= 0) nodes[idx] = nodes[idx].copy(collapsed = !nodes[idx].collapsed)
                    }) { Icon(if (node.collapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess, contentDescription = "Toggle collapse") }
                    TextButton(onClick = { showEdit = true }) { Text("Edit") }
                    if (node.parentId != null) {
                        IconButton(onClick = {
                            nodes.removeAll { it.id == id || it.parentId == id }
                            selectedId = nodes.firstOrNull()?.id
                        }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete node", tint = FluentDanger) }
                    }
                }
            }
        }
    }

    if (showEdit && selectedId != null) {
        val idx = nodes.indexOfFirst { it.id == selectedId }
        if (idx >= 0) {
            var label by remember(selectedId) { mutableStateOf(nodes[idx].label) }
            var notes by remember(selectedId) { mutableStateOf(nodes[idx].notes) }
            AlertDialog(
                onDismissRequest = { showEdit = false },
                title = { Text("Edit Node") },
                text = {
                    Column {
                        OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(onClick = { nodes[idx] = nodes[idx].copy(label = label.ifBlank { nodes[idx].label }, notes = notes); showEdit = false }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Cancel") } },
            )
        }
    }

    if (showOpen) {
        AlertDialog(
            onDismissRequest = { showOpen = false },
            title = { Text("Saved Mind Maps (${projects.size})") },
            text = {
                Column {
                    OutlinedTextField(value = mapName, onValueChange = { mapName = it }, label = { Text("Current name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    projects.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                projectId = p.id; mapName = p.name
                                nodes.clear(); nodes.addAll(decodeNodes(p.nodesJson)); selectedId = nodes.firstOrNull()?.id
                                showOpen = false
                            }, modifier = Modifier.weight(1f)) { Text(p.name) }
                            IconButton(onClick = { onDeleteProject(p.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = FluentDanger) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showOpen = false }) { Text("Close") } },
        )
    }
}

private fun mindTemplate(name: String): List<MindNode> {
    val root = MindNode(label = name, x = 40f, y = 210f, colorHex = 0xFF2563EB)
    val items = when (name) {
        "Project" -> listOf("Goals", "Tasks", "Risks")
        "Goals" -> listOf("Health", "Skills", "Career")
        else -> listOf("Notes", "Practice", "Review")
    }
    return listOf(root) + items.mapIndexed { i, t ->
        MindNode(parentId = root.id, label = t, x = 280f, y = 90f + i * 115f, colorHex = listOf(0xFF10B981L, 0xFF8B5CF6L, 0xFFF59E0BL)[i])
    }
}

private fun encodeNodes(list: List<MindNode>): String = JSONArray().apply {
    list.forEach { n ->
        put(JSONObject().apply {
            put("id", n.id); if (n.parentId != null) put("parentId", n.parentId)
            put("label", n.label); put("notes", n.notes); put("x", n.x.toDouble()); put("y", n.y.toDouble())
            put("colorHex", n.colorHex); put("collapsed", n.collapsed)
        })
    }
}.toString()

private fun decodeNodes(json: String): List<MindNode> = runCatching {
    val arr = JSONArray(json)
    List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        MindNode(
            id = o.getString("id"), parentId = o.optString("parentId").takeIf { it.isNotBlank() },
            label = o.getString("label"), notes = o.optString("notes", ""),
            x = o.getDouble("x").toFloat(), y = o.getDouble("y").toFloat(),
            colorHex = o.optLong("colorHex", 0xFF3B82F6), collapsed = o.optBoolean("collapsed", false),
        )
    }
}.getOrDefault(emptyList())

private fun exportMindSvg(list: List<MindNode>): String = buildString {
    appendLine("""<svg xmlns="http://www.w3.org/2000/svg" width="900" height="600" viewBox="0 0 900 600">""")
    appendLine("""<rect width="100%" height="100%" fill="#0f172a"/>""")
    list.forEach { n ->
        val p = list.firstOrNull { it.id == n.parentId } ?: return@forEach
        appendLine("""<line x1="${p.x + 170}" y1="${p.y + 32}" x2="${n.x}" y2="${n.y + 32}" stroke="#64748b" stroke-width="3"/>""")
    }
    list.forEach { n ->
        val hex = String.format("#%06X", 0xFFFFFF and n.colorHex.toInt())
        appendLine("""<rect x="${n.x}" y="${n.y}" width="170" height="64" rx="32" fill="$hex"/>""")
        appendLine("""<text x="${n.x + 85}" y="${n.y + 38}" text-anchor="middle" fill="#ffffff" font-family="sans-serif" font-size="16">${n.label}</text>""")
    }
    appendLine("</svg>")
}

private fun renderMindBitmap(list: List<MindNode>): Bitmap {
    val bmp = Bitmap.createBitmap(1080, 720, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(android.graphics.Color.parseColor("#0F172A"))
    val lp = Paint().apply { color = android.graphics.Color.parseColor("#64748B"); strokeWidth = 4f; isAntiAlias = true }
    val fp = Paint().apply { isAntiAlias = true }
    val tp = Paint().apply { color = android.graphics.Color.WHITE; textSize = 22f; textAlign = Paint.Align.CENTER; isAntiAlias = true }
    list.forEach { n ->
        val p = list.firstOrNull { it.id == n.parentId } ?: return@forEach
        c.drawLine(p.x + 170f, p.y + 32f, n.x, n.y + 32f, lp)
    }
    list.forEach { n ->
        fp.color = n.colorHex.toInt()
        c.drawRoundRect(n.x, n.y, n.x + 170f, n.y + 64f, 32f, 32f, fp)
        c.drawText(n.label, n.x + 85f, n.y + 40f, tp)
    }
    return bmp
}
