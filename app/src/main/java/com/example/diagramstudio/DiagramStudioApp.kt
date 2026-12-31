package com.example.diagramstudio

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.DiagramProjectEntity
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.LocalAcrylicColors
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.math.roundToInt

private data class DiagramElement(
    val id: String = UUID.randomUUID().toString(),
    val shape: String, // RECT, ROUNDED, CIRCLE, DIAMOND, TEXT
    val label: String,
    val x: Float,
    val y: Float,
    val w: Float = 150f,
    val h: Float = 84f,
    val colorHex: Long = 0xFF2563EB,
    val connectToId: String? = null,
)

@Composable
fun DiagramStudioApp(
    projects: List<DiagramProjectEntity>,
    onUpsertProject: (DiagramProjectEntity) -> Unit,
    onDeleteProject: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current

    var projectId by remember { mutableStateOf(UUID.randomUUID().toString()) }
    var projectName by remember { mutableStateOf("Untitled Diagram") }
    val elements = remember { mutableStateListOf<DiagramElement>().apply { addAll(templateElements("Flowchart")) } }
    val undoStack = remember { mutableStateListOf<List<DiagramElement>>() }
    val redoStack = remember { mutableStateListOf<List<DiagramElement>>() }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var showGrid by remember { mutableStateOf(true) }
    var snapGrid by remember { mutableStateOf(true) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var showOpenDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }

    fun pushUndo() {
        undoStack.add(elements.toList())
        if (undoStack.size > 25) undoStack.removeAt(0)
        redoStack.clear()
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = encodeDiagram(elements)
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            onToast("Diagram exported as JSON")
        }.onFailure { onToast("Export failed") }
    }

    val exportSvgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val svg = exportDiagramSvg(elements)
            context.contentResolver.openOutputStream(uri)?.use { it.write(svg.toByteArray(Charsets.UTF_8)) }
            onToast("Diagram exported as SVG")
        }.onFailure { onToast("Export failed") }
    }

    val exportPngLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val bmp = renderDiagramBitmap(elements)
            context.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
            onToast("Diagram exported as PNG")
        }.onFailure { onToast("PNG export failed") }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Toolbar Row 1
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(onClick = { showOpenDialog = true }) { Icon(Icons.Rounded.FolderOpen, contentDescription = "Open diagram") }
            IconButton(
                onClick = {
                    onUpsertProject(DiagramProjectEntity(projectId, projectName, "Custom", encodeDiagram(elements), System.currentTimeMillis()))
                    onToast("Saved \"$projectName\"")
                },
                modifier = Modifier.testTag("diagram_save_btn"),
            ) { Icon(Icons.Rounded.Save, contentDescription = "Save diagram") }
            IconButton(onClick = {
                if (undoStack.isNotEmpty()) {
                    redoStack.add(elements.toList())
                    val prev = undoStack.removeAt(undoStack.lastIndex)
                    elements.clear(); elements.addAll(prev)
                }
            }) { Icon(Icons.Rounded.Undo, contentDescription = "Undo") }
            IconButton(onClick = {
                if (redoStack.isNotEmpty()) {
                    undoStack.add(elements.toList())
                    val next = redoStack.removeAt(redoStack.lastIndex)
                    elements.clear(); elements.addAll(next)
                }
            }) { Icon(Icons.Rounded.Redo, contentDescription = "Redo") }
            IconButton(onClick = { showGrid = !showGrid; snapGrid = showGrid }) {
                Icon(Icons.Rounded.GridOn, contentDescription = "Toggle grid", tint = if (showGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(2f) }) { Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in") }
            IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.5f) }) { Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out") }
            TextButton(onClick = { exportPngLauncher.launch("${projectName.replace(" ", "_")}.png") }) { Text("PNG") }
            TextButton(onClick = { exportSvgLauncher.launch("${projectName.replace(" ", "_")}.svg") }) { Text("SVG") }
            TextButton(onClick = { exportJsonLauncher.launch("${projectName.replace(" ", "_")}.json") }) {
                Icon(Icons.Rounded.Download, contentDescription = "JSON", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("JSON")
            }
        }

        // Shape palette + Templates
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("RECT" to "Rect", "ROUNDED" to "Rounded", "CIRCLE" to "Circle", "DIAMOND" to "Diamond", "TEXT" to "Text").forEach { (shape, label) ->
                FilterChip(
                    selected = false,
                    onClick = {
                        pushUndo()
                        val idx = elements.size
                        val prevId = selectedId ?: elements.lastOrNull()?.id
                        val el = DiagramElement(
                            shape = shape,
                            label = label,
                            x = 60f + (idx % 3) * 190f,
                            y = 60f + (idx / 3) * 140f,
                            colorHex = listOf(0xFF2563EBL, 0xFF10B981L, 0xFF7C3AEDL, 0xFFF59E0BL)[idx % 4],
                            connectToId = if (shape != "TEXT") prevId else null,
                        )
                        elements.add(el)
                        selectedId = el.id
                    },
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text(label) },
                )
            }
            listOf("Flowchart", "Org Chart", "Network").forEach { tpl ->
                FilterChip(
                    selected = false,
                    onClick = {
                        pushUndo()
                        elements.clear(); elements.addAll(templateElements(tpl))
                        projectName = tpl
                        onToast("Loaded $tpl template")
                    },
                    label = { Text(tpl) },
                )
            }
        }

        // Interactive Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(8.dp)
                .background(if (acrylic.isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC), RoundedCornerShape(12.dp)),
        ) {
            val labelPaint = remember(acrylic.isDark) {
                Paint().apply {
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                    textSize = 26f
                    color = android.graphics.Color.WHITE
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            val tx = pos.x / zoom
                            val ty = pos.y / zoom
                            val hit = elements.lastOrNull { tx in it.x..(it.x + it.w) && ty in it.y..(it.y + it.h) }
                            selectedId = hit?.id
                        }
                    }
                    .pointerInput(snapGrid, zoom) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val tx = start.x / zoom
                                val ty = start.y / zoom
                                val hit = elements.lastOrNull { tx in it.x..(it.x + it.w) && ty in it.y..(it.y + it.h) }
                                if (hit != null) { selectedId = hit.id; pushUndo() }
                            },
                            onDrag = { change, drag ->
                                val id = selectedId ?: return@detectDragGestures
                                val idx = elements.indexOfFirst { it.id == id }
                                if (idx >= 0) {
                                    change.consume()
                                    val el = elements[idx]
                                    var nx = (el.x + drag.x / zoom).coerceAtLeast(10f)
                                    var ny = (el.y + drag.y / zoom).coerceAtLeast(10f)
                                    if (snapGrid) { nx = (nx / 20f).roundToInt() * 20f; ny = (ny / 20f).roundToInt() * 20f }
                                    elements[idx] = el.copy(x = nx, y = ny)
                                }
                            },
                        )
                    },
            ) {
                if (showGrid) {
                    val step = 20f * zoom
                    var x = 0f
                    while (x < size.width) {
                        drawLine(Color.Gray.copy(alpha = 0.16f), Offset(x, 0f), Offset(x, size.height))
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(Color.Gray.copy(alpha = 0.16f), Offset(0f, y), Offset(size.width, y))
                        y += step
                    }
                }
                // Draw connectors first
                elements.forEach { el ->
                    val target = elements.firstOrNull { it.id == el.connectToId } ?: return@forEach
                    val p1 = Offset((target.x + target.w / 2f) * zoom, (target.y + target.h / 2f) * zoom)
                    val p2 = Offset((el.x + el.w / 2f) * zoom, (el.y + el.h / 2f) * zoom)
                    drawLine(Color(0xFF94A3B8), p1, p2, strokeWidth = 3f * zoom)
                }
                // Draw shapes
                elements.forEach { el ->
                    val left = el.x * zoom
                    val top = el.y * zoom
                    val w = el.w * zoom
                    val h = el.h * zoom
                    val fill = Color(el.colorHex)
                    val isSel = el.id == selectedId
                    when (el.shape) {
                        "CIRCLE" -> {
                            drawOval(fill, Offset(left, top), Size(w, h))
                            if (isSel) drawOval(Color.White, Offset(left, top), Size(w, h), style = Stroke(3f))
                        }
                        "DIAMOND" -> {
                            val path = Path().apply {
                                moveTo(left + w / 2f, top)
                                lineTo(left + w, top + h / 2f)
                                lineTo(left + w / 2f, top + h)
                                lineTo(left, top + h / 2f)
                                close()
                            }
                            drawPath(path, fill)
                            if (isSel) drawPath(path, Color.White, style = Stroke(3f))
                        }
                        "TEXT" -> {
                            if (isSel) drawRect(Color.Gray.copy(alpha = 0.25f), Offset(left, top), Size(w, h), style = Stroke(2f))
                        }
                        else -> {
                            val cr = if (el.shape == "ROUNDED") CornerRadius(24f * zoom) else CornerRadius(6f * zoom)
                            drawRoundRect(fill, Offset(left, top), Size(w, h), cr)
                            if (isSel) drawRoundRect(Color.White, Offset(left, top), Size(w, h), cr, style = Stroke(3f))
                        }
                    }
                    labelPaint.textSize = (22f * zoom).coerceIn(14f, 34f)
                    labelPaint.color = if (el.shape == "TEXT" && !acrylic.isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    drawContext.canvas.nativeCanvas.drawText(el.label, left + w / 2f, top + h / 2f + 8f * zoom, labelPaint)
                }
            }
        }

        // Bottom selection action bar
        if (selectedId != null) {
            val sel = elements.firstOrNull { it.id == selectedId }
            if (sel != null) {
                Surface(color = acrylic.panelBackground, border = BorderStroke(1.dp, acrylic.panelBorder), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(sel.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showEditDialog = true }) { Text("Edit Label") }
                        IconButton(onClick = { pushUndo(); elements.removeAll { it.id == sel.id }; selectedId = null }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete shape", tint = FluentDanger)
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && selectedId != null) {
        val idx = elements.indexOfFirst { it.id == selectedId }
        if (idx >= 0) {
            var label by remember(selectedId) { mutableStateOf(elements[idx].label) }
            AlertDialog(
                onDismissRequest = { showEditDialog = false },
                title = { Text("Edit Element") },
                text = { OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
                confirmButton = {
                    Button(onClick = {
                        pushUndo()
                        elements[idx] = elements[idx].copy(label = label.ifBlank { elements[idx].label })
                        showEditDialog = false
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } },
            )
        }
    }

    if (showOpenDialog) {
        AlertDialog(
            onDismissRequest = { showOpenDialog = false },
            title = { Text("Saved Diagrams (${projects.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = projectName, onValueChange = { projectName = it }, label = { Text("Current diagram name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    projects.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                projectId = p.id; projectName = p.name
                                elements.clear(); elements.addAll(decodeDiagram(p.elementsJson))
                                showOpenDialog = false
                            }, modifier = Modifier.weight(1f)) { Text(p.name) }
                            IconButton(onClick = { onDeleteProject(p.id) }) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = FluentDanger) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showOpenDialog = false }) { Text("Close") } },
        )
    }
}

private fun templateElements(name: String): List<DiagramElement> = when (name) {
    "Org Chart" -> {
        val ceo = DiagramElement(shape = "ROUNDED", label = "CEO", x = 220f, y = 40f, colorHex = 0xFF2563EB)
        val cto = DiagramElement(shape = "ROUNDED", label = "CTO", x = 60f, y = 180f, colorHex = 0xFF10B981, connectToId = ceo.id)
        val cfo = DiagramElement(shape = "ROUNDED", label = "CFO", x = 380f, y = 180f, colorHex = 0xFF7C3AED, connectToId = ceo.id)
        listOf(ceo, cto, cfo)
    }
    "Network" -> {
        val r = DiagramElement(shape = "CIRCLE", label = "Router", x = 220f, y = 50f, colorHex = 0xFF0D9488)
        val pc = DiagramElement(shape = "RECT", label = "Desktop", x = 60f, y = 200f, colorHex = 0xFF2563EB, connectToId = r.id)
        val ph = DiagramElement(shape = "RECT", label = "Phone", x = 360f, y = 200f, colorHex = 0xFFF59E0B, connectToId = r.id)
        listOf(r, pc, ph)
    }
    else -> {
        val s = DiagramElement(shape = "ROUNDED", label = "Start", x = 200f, y = 40f, colorHex = 0xFF10B981)
        val d = DiagramElement(shape = "DIAMOND", label = "Valid?", x = 200f, y = 170f, colorHex = 0xFFF59E0B, connectToId = s.id)
        val e = DiagramElement(shape = "ROUNDED", label = "Done", x = 200f, y = 300f, colorHex = 0xFF2563EB, connectToId = d.id)
        listOf(s, d, e)
    }
}

private fun encodeDiagram(list: List<DiagramElement>): String = JSONArray().apply {
    list.forEach { el ->
        put(JSONObject().apply {
            put("id", el.id); put("shape", el.shape); put("label", el.label)
            put("x", el.x.toDouble()); put("y", el.y.toDouble())
            put("w", el.w.toDouble()); put("h", el.h.toDouble())
            put("colorHex", el.colorHex); if (el.connectToId != null) put("connectToId", el.connectToId)
        })
    }
}.toString()

private fun decodeDiagram(json: String): List<DiagramElement> = runCatching {
    val arr = JSONArray(json)
    List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        DiagramElement(
            id = o.getString("id"), shape = o.getString("shape"), label = o.getString("label"),
            x = o.getDouble("x").toFloat(), y = o.getDouble("y").toFloat(),
            w = o.optDouble("w", 150.0).toFloat(), h = o.optDouble("h", 84.0).toFloat(),
            colorHex = o.optLong("colorHex", 0xFF2563EB),
            connectToId = o.optString("connectToId").takeIf { it.isNotBlank() },
        )
    }
}.getOrDefault(emptyList())

private fun exportDiagramSvg(list: List<DiagramElement>): String = buildString {
    appendLine("""<svg xmlns="http://www.w3.org/2000/svg" width="900" height="600" viewBox="0 0 900 600">""")
    appendLine("""<rect width="100%" height="100%" fill="#0f172a"/>""")
    list.forEach { el ->
        val t = list.firstOrNull { it.id == el.connectToId } ?: return@forEach
        appendLine("""<line x1="${t.x + t.w / 2}" y1="${t.y + t.h / 2}" x2="${el.x + el.w / 2}" y2="${el.y + el.h / 2}" stroke="#94a3b8" stroke-width="3"/>""")
    }
    list.forEach { el ->
        val hex = String.format("#%06X", 0xFFFFFF and el.colorHex.toInt())
        if (el.shape == "CIRCLE") appendLine("""<ellipse cx="${el.x + el.w / 2}" cy="${el.y + el.h / 2}" rx="${el.w / 2}" ry="${el.h / 2}" fill="$hex"/>""")
        else appendLine("""<rect x="${el.x}" y="${el.y}" width="${el.w}" height="${el.h}" rx="12" fill="$hex"/>""")
        appendLine("""<text x="${el.x + el.w / 2}" y="${el.y + el.h / 2 + 6}" text-anchor="middle" fill="#ffffff" font-family="sans-serif" font-size="16">${el.label}</text>""")
    }
    appendLine("</svg>")
}

private fun renderDiagramBitmap(list: List<DiagramElement>): Bitmap {
    val bmp = Bitmap.createBitmap(1080, 720, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(android.graphics.Color.parseColor("#0F172A"))
    val linePaint = Paint().apply { color = android.graphics.Color.parseColor("#94A3B8"); strokeWidth = 4f; isAntiAlias = true }
    val fillPaint = Paint().apply { isAntiAlias = true }
    val textPaint = Paint().apply { color = android.graphics.Color.WHITE; textSize = 24f; textAlign = Paint.Align.CENTER; isAntiAlias = true }
    list.forEach { el ->
        val t = list.firstOrNull { it.id == el.connectToId } ?: return@forEach
        c.drawLine(t.x + t.w / 2f, t.y + t.h / 2f, el.x + el.w / 2f, el.y + el.h / 2f, linePaint)
    }
    list.forEach { el ->
        fillPaint.color = el.colorHex.toInt()
        when (el.shape) {
            "CIRCLE" -> c.drawOval(el.x, el.y, el.x + el.w, el.y + el.h, fillPaint)
            "DIAMOND" -> {
                val p = AndroidPath().apply {
                    moveTo(el.x + el.w / 2f, el.y)
                    lineTo(el.x + el.w, el.y + el.h / 2f)
                    lineTo(el.x + el.w / 2f, el.y + el.h)
                    lineTo(el.x, el.y + el.h / 2f)
                    close()
                }
                c.drawPath(p, fillPaint)
            }
            else -> c.drawRoundRect(el.x, el.y, el.x + el.w, el.y + el.h, 16f, 16f, fillPaint)
        }
        c.drawText(el.label, el.x + el.w / 2f, el.y + el.h / 2f + 8f, textPaint)
    }
    return bmp
}
