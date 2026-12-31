package com.example.modules

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.abs
import kotlin.math.min

private enum class PaintTool(val label: String) {
    BRUSH("Brush"),
    ERASER("Eraser"),
    LINE("Line"),
    RECT("Rect"),
    CIRCLE("Circle"),
    TEXT("Text"),
}

private sealed class PaintElement {
    data class Freehand(
        val points: List<Offset>,
        val color: Color,
        val strokeWidth: Float,
        val isEraser: Boolean,
    ) : PaintElement()

    data class Shape(
        val tool: PaintTool,
        val start: Offset,
        val end: Offset,
        val color: Color,
        val strokeWidth: Float,
    ) : PaintElement()

    data class TextStamp(
        val text: String,
        val position: Offset,
        val color: Color,
        val textSizePx: Float,
    ) : PaintElement()
}

private val PaintPalette = listOf(
    Color(0xFF0067C0),
    Color(0xFF10B981),
    Color(0xFFEF4444),
    Color(0xFFF59E0B),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFF111827),
    Color(0xFFFFFFFF),
)

@Composable
fun PaintApp(
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var activeTool by remember { mutableStateOf(PaintTool.BRUSH) }
    var activeColor by remember { mutableStateOf(PaintPalette.first()) }
    var strokeWidth by remember { mutableFloatStateOf(10f) }
    var canvasSize by remember { mutableStateOf(IntSize(800, 800)) }
    var bgBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val elements = remember { mutableStateListOf<PaintElement>() }
    val redoStack = remember { mutableStateListOf<PaintElement>() }
    var currentFreehand by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var shapeStart by remember { mutableStateOf<Offset?>(null) }
    var shapeEnd by remember { mutableStateOf<Offset?>(null) }
    var lastSavedFile by remember { mutableStateOf<File?>(null) }

    var pendingTextPos by remember { mutableStateOf<Offset?>(null) }
    var textDialogInput by remember { mutableStateOf("") }
    var dragTick by remember { mutableIntStateOf(0) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    bgBitmap = BitmapFactory.decodeStream(input, null, opts)
                }
            }.onSuccess { onToast("Loaded photo onto canvas") }
                .onFailure { onToast("Could not load photo") }
        }
    }

    fun exportToPng(shareAfter: Boolean) {
        val w = canvasSize.width.coerceAtLeast(320)
        val h = canvasSize.height.coerceAtLeast(320)
        runCatching {
            val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = AndroidCanvas(outBmp)
            c.drawColor(android.graphics.Color.WHITE)
            bgBitmap?.let { bg ->
                c.drawBitmap(bg, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), null)
            }
            val p = AndroidPaint().apply {
                isAntiAlias = true
                style = AndroidPaint.Style.STROKE
                strokeCap = AndroidPaint.Cap.ROUND
                strokeJoin = AndroidPaint.Join.ROUND
            }
            elements.forEach { el ->
                when (el) {
                    is PaintElement.Freehand -> {
                        if (el.points.size >= 2) {
                            p.style = AndroidPaint.Style.STROKE
                            p.strokeWidth = el.strokeWidth
                            if (el.isEraser) {
                                p.xfermode = null
                                p.color = android.graphics.Color.WHITE
                            } else {
                                p.xfermode = null
                                p.color = el.color.toArgb()
                            }
                            val path = AndroidPath().apply {
                                moveTo(el.points.first().x, el.points.first().y)
                                el.points.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            c.drawPath(path, p)
                        }
                    }
                    is PaintElement.Shape -> {
                        p.style = AndroidPaint.Style.STROKE
                        p.strokeWidth = el.strokeWidth
                        p.color = el.color.toArgb()
                        p.xfermode = null
                        when (el.tool) {
                            PaintTool.LINE -> c.drawLine(el.start.x, el.start.y, el.end.x, el.end.y, p)
                            PaintTool.RECT -> c.drawRect(
                                min(el.start.x, el.end.x),
                                min(el.start.y, el.end.y),
                                maxOf(el.start.x, el.end.x),
                                maxOf(el.start.y, el.end.y),
                                p,
                            )
                            PaintTool.CIRCLE -> {
                                val r = (el.end - el.start).getDistance() / 2f
                                val cx = (el.start.x + el.end.x) / 2f
                                val cy = (el.start.y + el.end.y) / 2f
                                c.drawCircle(cx, cy, r, p)
                            }
                            else -> Unit
                        }
                    }
                    is PaintElement.TextStamp -> {
                        p.style = AndroidPaint.Style.FILL
                        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_OVER)
                        p.color = el.color.toArgb()
                        p.textSize = el.textSizePx
                        c.drawText(el.text, el.position.x, el.position.y, p)
                    }
                }
            }
            val file = File(LtWorkspaceFiles.picturesDir(context), "lt_paint_${System.currentTimeMillis()}.png")
            file.outputStream().use { outBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            outBmp.recycle()
            lastSavedFile = file
            onToast("Saved ${file.name}")
            if (shareAfter) LtWorkspaceFiles.shareFile(context, file, onToast)
        }.onFailure {
            onToast("Export failed: ${it.localizedMessage ?: "error"}")
        }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("paint_app")) {
        // Top action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = { if (elements.isNotEmpty()) redoStack.add(elements.removeAt(elements.lastIndex)) },
                enabled = elements.isNotEmpty(),
            ) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
            IconButton(
                onClick = { if (redoStack.isNotEmpty()) elements.add(redoStack.removeAt(redoStack.lastIndex)) },
                enabled = redoStack.isNotEmpty(),
            ) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
            IconButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Icon(Icons.Rounded.Image, "Load photo")
            }
            IconButton(onClick = { elements.clear(); redoStack.clear(); bgBitmap = null }) {
                Icon(Icons.Rounded.DeleteSweep, "Clear canvas")
            }
            Spacer(Modifier.width(4.dp))
            Button(onClick = { exportToPng(shareAfter = false) }, modifier = Modifier.testTag("paint_save_btn")) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save PNG")
            }
            IconButton(onClick = {
                val existing = lastSavedFile
                if (existing != null && existing.exists()) LtWorkspaceFiles.shareFile(context, existing, onToast)
                else exportToPng(shareAfter = true)
            }) {
                Icon(Icons.Rounded.Share, "Share artwork")
            }
        }

        // Tools strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PaintTool.entries.forEach { tool ->
                val icon = when (tool) {
                    PaintTool.BRUSH -> Icons.Rounded.Brush
                    PaintTool.ERASER -> Icons.Rounded.CleaningServices
                    PaintTool.LINE -> Icons.Rounded.HorizontalRule
                    PaintTool.RECT -> Icons.Rounded.CropSquare
                    PaintTool.CIRCLE -> Icons.Rounded.Circle
                    PaintTool.TEXT -> Icons.Rounded.TextFields
                }
                FilterChip(
                    selected = activeTool == tool,
                    onClick = { activeTool = tool },
                    leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(tool.label) },
                )
            }
        }

        // Drawing Canvas
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(activeTool, activeColor, strokeWidth) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (activeTool == PaintTool.TEXT) {
                                    pendingTextPos = offset
                                    textDialogInput = ""
                                } else if (activeTool == PaintTool.BRUSH || activeTool == PaintTool.ERASER) {
                                    currentFreehand = listOf(offset)
                                } else {
                                    shapeStart = offset
                                    shapeEnd = offset
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (activeTool == PaintTool.BRUSH || activeTool == PaintTool.ERASER) {
                                    currentFreehand = currentFreehand + change.position
                                    dragTick++
                                } else if (activeTool != PaintTool.TEXT) {
                                    shapeEnd = change.position
                                    dragTick++
                                }
                            },
                            onDragEnd = {
                                when (activeTool) {
                                    PaintTool.BRUSH, PaintTool.ERASER -> {
                                        if (currentFreehand.size >= 2) {
                                            elements.add(
                                                PaintElement.Freehand(
                                                    points = currentFreehand,
                                                    color = activeColor,
                                                    strokeWidth = if (activeTool == PaintTool.ERASER) strokeWidth * 2f else strokeWidth,
                                                    isEraser = activeTool == PaintTool.ERASER,
                                                )
                                            )
                                            redoStack.clear()
                                        }
                                        currentFreehand = emptyList()
                                    }
                                    PaintTool.LINE, PaintTool.RECT, PaintTool.CIRCLE -> {
                                        val s = shapeStart
                                        val e = shapeEnd
                                        if (s != null && e != null) {
                                            elements.add(PaintElement.Shape(activeTool, s, e, activeColor, strokeWidth))
                                            redoStack.clear()
                                        }
                                        shapeStart = null
                                        shapeEnd = null
                                    }
                                    PaintTool.TEXT -> Unit
                                }
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    @Suppress("UNUSED_EXPRESSION") dragTick
                    bgBitmap?.let { bmp ->
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                        )
                    }
                    elements.forEach { el ->
                        when (el) {
                            is PaintElement.Freehand -> {
                                if (el.points.size >= 2) {
                                    val path = Path().apply {
                                        moveTo(el.points.first().x, el.points.first().y)
                                        el.points.drop(1).forEach { lineTo(it.x, it.y) }
                                    }
                                    drawPath(
                                        path = path,
                                        color = if (el.isEraser) Color.White else el.color,
                                        style = Stroke(width = el.strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                    )
                                }
                            }
                            is PaintElement.Shape -> drawPaintShape(el.tool, el.start, el.end, el.color, el.strokeWidth)
                            is PaintElement.TextStamp -> {
                                val tp = AndroidPaint().apply {
                                    isAntiAlias = true
                                    color = el.color.toArgb()
                                    textSize = el.textSizePx
                                }
                                drawContext.canvas.nativeCanvas.drawText(el.text, el.position.x, el.position.y, tp)
                            }
                        }
                    }
                    if (currentFreehand.size >= 2) {
                        val path = Path().apply {
                            moveTo(currentFreehand.first().x, currentFreehand.first().y)
                            currentFreehand.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = path,
                            color = if (activeTool == PaintTool.ERASER) Color.White else activeColor,
                            style = Stroke(
                                width = if (activeTool == PaintTool.ERASER) strokeWidth * 2f else strokeWidth,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                    val s = shapeStart
                    val e = shapeEnd
                    if (s != null && e != null) {
                        drawPaintShape(activeTool, s, e, activeColor, strokeWidth)
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        // Bottom color & brush size bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PaintPalette.forEach { swatch ->
                    val selected = activeColor == swatch
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                                shape = CircleShape,
                            )
                            .clickable { activeColor = swatch; if (activeTool == PaintTool.ERASER) activeTool = PaintTool.BRUSH },
                    )
                }
            }
            Column(modifier = Modifier.width(110.dp)) {
                Text("Size ${strokeWidth.toInt()}px", style = MaterialTheme.typography.labelSmall)
                Slider(value = strokeWidth, onValueChange = { strokeWidth = it }, valueRange = 2f..36f)
            }
        }
    }

    val textPos = pendingTextPos
    if (textPos != null) {
        AlertDialog(
            onDismissRequest = { pendingTextPos = null },
            title = { Text("Add Text Stamp") },
            text = {
                OutlinedTextField(
                    value = textDialogInput,
                    onValueChange = { textDialogInput = it },
                    placeholder = { Text("Enter text...") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (textDialogInput.isNotBlank()) {
                        elements.add(PaintElement.TextStamp(textDialogInput.trim(), textPos, activeColor, strokeWidth * 3.5f + 22f))
                        redoStack.clear()
                    }
                    pendingTextPos = null
                }) { Text("Place") }
            },
            dismissButton = { TextButton(onClick = { pendingTextPos = null }) { Text("Cancel") } },
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPaintShape(
    tool: PaintTool,
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float,
) {
    when (tool) {
        PaintTool.LINE -> drawLine(color, start, end, strokeWidth = strokeWidth, cap = StrokeCap.Round)
        PaintTool.RECT -> drawRect(
            color = color,
            topLeft = Offset(min(start.x, end.x), min(start.y, end.y)),
            size = Size(abs(end.x - start.x), abs(end.y - start.y)),
            style = Stroke(width = strokeWidth),
        )
        PaintTool.CIRCLE -> drawCircle(
            color = color,
            radius = (end - start).getDistance() / 2f,
            center = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f),
            style = Stroke(width = strokeWidth),
        )
        else -> Unit
    }
}
