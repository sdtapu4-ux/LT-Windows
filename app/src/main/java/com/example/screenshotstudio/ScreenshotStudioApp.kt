package com.example.screenshotstudio

import android.graphics.Bitmap
import android.graphics.Canvas as ACanvas
import android.graphics.Color as AColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as APath
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.ScreenshotRecordEntity
import com.example.ui.theme.FluentDanger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private data class StrokeAnnotation(val points: List<Offset>, val colorArgb: Int, val widthPx: Float, val isHighlight: Boolean)

@Composable
fun ScreenshotStudioApp(
    records: List<ScreenshotRecordEntity>,
    onUpsertRecord: (ScreenshotRecordEntity) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var activeTool by remember { mutableStateOf("PEN") } // PEN, HIGHLIGHT, BLUR
    var textStamp by remember { mutableStateOf("") }
    var folderName by remember { mutableStateOf("General") }
    var search by remember { mutableStateOf("") }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val strokes = remember { mutableStateListOf<StrokeAnnotation>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { MediaUtils.decodeSampledBitmap(context, uri, 1080) }
                if (bmp != null) {
                    baseBitmap = bmp
                    strokes.clear()
                    onToast("Loaded screenshot for annotation")
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LT Screenshot Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Import", style = MaterialTheme.typography.labelSmall)
            }
            if (baseBitmap != null) {
                IconButton(onClick = {
                    val b = baseBitmap!!
                    val m = Matrix().apply { postRotate(90f) }
                    baseBitmap = Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
                }) { Icon(Icons.Rounded.RotateRight, "Rotate 90°", modifier = Modifier.size(18.dp)) }
                IconButton(enabled = strokes.isNotEmpty(), onClick = { strokes.removeAt(strokes.lastIndex) }) {
                    Icon(Icons.Rounded.Undo, "Undo", modifier = Modifier.size(18.dp))
                }
                OutlinedButton(onClick = {
                    val src = baseBitmap ?: return@OutlinedButton
                    scope.launch {
                        val outFile = withContext(Dispatchers.IO) {
                            val out = src.copy(Bitmap.Config.ARGB_8888, true)
                            val c = ACanvas(out)
                            val sx = out.width.toFloat() / canvasSize.width.coerceAtLeast(1)
                            val sy = out.height.toFloat() / canvasSize.height.coerceAtLeast(1)
                            strokes.forEach { st ->
                                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = st.colorArgb
                                    style = Paint.Style.STROKE
                                    strokeWidth = st.widthPx * ((sx + sy) / 2f)
                                    strokeCap = Paint.Cap.ROUND
                                    alpha = if (st.isHighlight) 110 else 255
                                }
                                val path = APath()
                                st.points.forEachIndexed { idx, pt ->
                                    if (idx == 0) path.moveTo(pt.x * sx, pt.y * sy)
                                    else path.lineTo(pt.x * sx, pt.y * sy)
                                }
                                c.drawPath(path, p)
                            }
                            if (textStamp.isNotBlank()) {
                                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = AColor.RED
                                    textSize = (out.width * 0.045f).coerceIn(22f, 54f)
                                    isFakeBoldText = true
                                }
                                c.drawText(textStamp, 24f, out.height - 32f, tp)
                            }
                            MediaUtils.saveBitmapToGalleryOrApp(context, out, "LT_Shot_${System.currentTimeMillis()}.png", "Screenshots", Bitmap.CompressFormat.PNG, 100)
                        }
                        if (outFile != null) {
                            onUpsertRecord(
                                ScreenshotRecordEntity(
                                    id = UUID.randomUUID().toString(),
                                    title = outFile.name,
                                    folderName = folderName.ifBlank { "General" },
                                    filePath = outFile.absolutePath,
                                    widthPx = src.width,
                                    heightPx = src.height,
                                    sizeBytes = outFile.length(),
                                )
                            )
                            onToast("Saved annotated screenshot")
                        } else onToast("Could not save screenshot")
                    }
                }) {
                    Icon(Icons.Rounded.Save, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Export", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (baseBitmap != null) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("PEN" to "Red Pen", "HIGHLIGHT" to "Highlighter", "BLUR" to "Redact Bar").forEach { (id, lbl) ->
                    FilterChip(selected = activeTool == id, onClick = { activeTool = id }, label = { Text(lbl, style = MaterialTheme.typography.labelSmall) })
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(Color(0xFF111827), RoundedCornerShape(10.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(activeTool) {
                        detectDragGestures(
                            onDragStart = { activePoints = listOf(it) },
                            onDrag = { ch, _ -> ch.consume(); activePoints = activePoints + ch.position },
                            onDragEnd = {
                                val (c, w, hi) = when (activeTool) {
                                    "HIGHLIGHT" -> Triple(AColor.YELLOW, 24f, true)
                                    "BLUR" -> Triple(AColor.BLACK, 28f, false)
                                    else -> Triple(AColor.RED, 6f, false)
                                }
                                if (activePoints.size > 1) strokes.add(StrokeAnnotation(activePoints, c, w, hi))
                                activePoints = emptyList()
                            },
                        )
                    },
            ) {
                Image(baseBitmap!!.asImageBitmap(), "Screenshot preview", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                Canvas(Modifier.fillMaxSize()) {
                    fun drawStroke(st: StrokeAnnotation) {
                        val path = Path()
                        st.points.forEachIndexed { idx, pt ->
                            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                        }
                        drawPath(path, Color(st.colorArgb).copy(alpha = if (st.isHighlight) 0.43f else 1f), style = Stroke(st.widthPx, cap = StrokeCap.Round))
                    }
                    strokes.forEach(::drawStroke)
                    if (activePoints.size > 1) {
                        val c = when (activeTool) { "HIGHLIGHT" -> AColor.YELLOW; "BLUR" -> AColor.BLACK; else -> AColor.RED }
                        val w = when (activeTool) { "HIGHLIGHT" -> 24f; "BLUR" -> 28f; else -> 6f }
                        drawStroke(StrokeAnnotation(activePoints, c, w, activeTool == "HIGHLIGHT"))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(textStamp, { textStamp = it }, label = { Text("Label stamp") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(folderName, { folderName = it }, label = { Text("Folder") }, singleLine = true, modifier = Modifier.weight(0.8f))
            }
        } else {
            OutlinedTextField(search, { search = it }, label = { Text("Search saved screenshots") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            val shown = records.filter { search.isBlank() || it.title.contains(search, true) || it.folderName.contains(search, true) }
            if (shown.isEmpty()) {
                Text("No saved annotations yet. Import a screenshot using the zero-permission Photo Picker.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(shown, key = { it.id }) { rec ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(rec.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${rec.folderName} • ${rec.widthPx}×${rec.heightPx} • ${MediaUtils.formatBytes(rec.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val f = File(rec.filePath)
                                if (f.exists()) {
                                    IconButton(onClick = { LtPermissionManager.shareFile(context, f, "image/png", "Share Screenshot") }) {
                                        Icon(Icons.Rounded.Share, "Share", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = {
                                    runCatching { f.delete() }
                                    onDeleteRecord(rec.id)
                                }) { Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
