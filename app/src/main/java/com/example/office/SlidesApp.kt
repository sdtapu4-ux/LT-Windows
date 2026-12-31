package com.example.office

import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NavigateBefore
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.database.OfficeDocumentEntity
import com.example.modules.LtWorkspaceFiles
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private data class SlideModel(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Slide Title",
    val body: String = "Add bullet points or talking notes here.",
    val bgHex: Long = 0xFF0F172A,
    val imageUri: String? = null,
)

private val SlideBgPalette = listOf(0xFF0F172A, 0xFF1E3A8A, 0xFF065F46, 0xFF4C1D95, 0xFF7F1D1D, 0xFFF8FAFC)

@Composable
fun SlidesApp(
    documents: List<OfficeDocumentEntity>,
    onSaveDocument: (OfficeDocumentEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val slideDocs = remember(documents) { documents.filter { it.docType == "SLIDES" } }
    var docId by remember { mutableStateOf(slideDocs.firstOrNull()?.id ?: UUID.randomUUID().toString()) }
    var deckTitle by remember { mutableStateOf(slideDocs.firstOrNull()?.title ?: "LT Presentation") }
    val slides = remember { mutableStateListOf(SlideModel(title = "Welcome", body = "Built in LT Slides")) }
    var activeIdx by remember { mutableIntStateOf(0) }
    var isPresenting by remember { mutableStateOf(false) }

    val safeIdx = activeIdx.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
    val current = slides.getOrNull(safeIdx)

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && current != null) {
            slides[safeIdx] = current.copy(imageUri = uri.toString())
            onToast("Inserted image on slide ${safeIdx + 1}")
        }
    }

    fun exportDeckToPdf() {
        runCatching {
            val pdf = PdfDocument()
            slides.forEachIndexed { idx, s ->
                val pageInfo = PdfDocument.PageInfo.Builder(960, 540, idx + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas: Canvas = page.canvas
                canvas.drawColor(Color(s.bgHex).toArgb())
                val isLight = s.bgHex == 0xFFF8FAFC
                val ink = if (isLight) AndroidColor.BLACK else AndroidColor.WHITE
                val titlePaint = Paint().apply { color = ink; textSize = 44f; isFakeBoldText = true; isAntiAlias = true }
                val bodyPaint = Paint().apply { color = ink; textSize = 24f; isAntiAlias = true }
                canvas.drawText(s.title, 60f, 110f, titlePaint)
                var y = 180f
                s.body.lines().forEach { line ->
                    canvas.drawText(line, 60f, y, bodyPaint)
                    y += 38f
                }
                s.imageUri?.let { u ->
                    runCatching {
                        context.contentResolver.openInputStream(Uri.parse(u))?.use { stream ->
                            val bmp = BitmapFactory.decodeStream(stream)
                            if (bmp != null) {
                                val scaled = android.graphics.Bitmap.createScaledBitmap(bmp, 300, 200, true)
                                canvas.drawBitmap(scaled, 600f, 180f, null)
                            }
                        }
                    }
                }
                pdf.finishPage(page)
            }
            val outFile = File(LtWorkspaceFiles.documentsDir(context), "${deckTitle.replace(" ", "_")}.pdf")
            outFile.outputStream().use { pdf.writeTo(it) }
            pdf.close()
            LtWorkspaceFiles.shareFile(context, outFile)
            onToast("Exported PDF: ${outFile.name}")
        }.onFailure { onToast("PDF export failed") }
    }

    if (isPresenting && current != null) {
        val isLight = current.bgHex == 0xFFF8FAFC
        val ink = if (isLight) Color(0xFF0F172A) else Color.White
        Box(modifier = Modifier.fillMaxSize().background(Color(current.bgHex)).padding(24.dp)) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Text(current.title, style = MaterialTheme.typography.headlineLarge, color = ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Text(current.body, style = MaterialTheme.typography.titleMedium, color = ink.copy(alpha = 0.9f))
                current.imageUri?.let { u ->
                    Spacer(Modifier.height(16.dp))
                    AsyncImage(model = Uri.parse(u), contentDescription = "Slide image", contentScale = ContentScale.Fit, modifier = Modifier.height(180.dp).fillMaxWidth())
                }
            }
            Row(modifier = Modifier.align(Alignment.BottomCenter), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { if (safeIdx > 0) activeIdx = safeIdx - 1 }) { Icon(Icons.Rounded.NavigateBefore, null, tint = ink) }
                Text("${safeIdx + 1} / ${slides.size}", color = ink)
                OutlinedButton(onClick = { if (safeIdx < slides.lastIndex) activeIdx = safeIdx + 1 }) { Icon(Icons.Rounded.NavigateNext, null, tint = ink) }
                Button(onClick = { isPresenting = false }) { Text("Exit") }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp).testTag("slides_app"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedTextField(value = deckTitle, onValueChange = { deckTitle = it }, singleLine = true, label = { Text("Presentation title") }, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                val arr = JSONArray()
                slides.forEach { s ->
                    arr.put(JSONObject().apply {
                        put("id", s.id); put("title", s.title); put("body", s.body); put("bg", s.bgHex); s.imageUri?.let { put("img", it) }
                    })
                }
                onSaveDocument(OfficeDocumentEntity(docId, deckTitle.trim().ifBlank { "LT Presentation" }, "SLIDES", arr.toString(), slides.size))
                onToast("Saved presentation")
            }) { Icon(Icons.Rounded.Save, "Save deck") }
            IconButton(onClick = { isPresenting = true }) { Icon(Icons.Rounded.PlayArrow, "Present") }
            IconButton(onClick = { exportDeckToPdf() }) { Icon(Icons.Rounded.PictureAsPdf, "Export PDF") }
        }

        // Slide strip
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            slides.forEachIndexed { idx, s ->
                Surface(
                    onClick = { activeIdx = idx },
                    shape = RoundedCornerShape(8.dp),
                    color = Color(s.bgHex),
                    border = BorderStroke(if (idx == safeIdx) 2.5.dp else 1.dp, if (idx == safeIdx) MaterialTheme.colorScheme.primary else Color.Gray),
                    modifier = Modifier.size(width = 86.dp, height = 50.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${idx + 1}. ${s.title.take(8)}", style = MaterialTheme.typography.labelSmall, color = if (s.bgHex == 0xFFF8FAFC) Color.Black else Color.White)
                    }
                }
            }
            OutlinedButton(onClick = {
                slides.add(SlideModel(title = "Slide ${slides.size + 1}", body = ""))
                activeIdx = slides.lastIndex
            }) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                Text("Slide")
            }
        }

        if (current != null) {
            val isLight = current.bgHex == 0xFFF8FAFC
            val ink = if (isLight) Color(0xFF0F172A) else Color.White
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(current.bgHex),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().height(150.dp),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(current.title, color = ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(current.body, color = ink.copy(alpha = 0.88f), style = MaterialTheme.typography.bodySmall)
                    }
                    current.imageUri?.let { u ->
                        Spacer(Modifier.width(8.dp))
                        AsyncImage(model = Uri.parse(u), contentDescription = "Slide photo", contentScale = ContentScale.Crop, modifier = Modifier.size(96.dp).clip(RoundedCornerShape(8.dp)))
                    }
                }
            }

            OutlinedTextField(value = current.title, onValueChange = { slides[safeIdx] = current.copy(title = it) }, label = { Text("Slide Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = current.body, onValueChange = { slides[safeIdx] = current.copy(body = it) }, label = { Text("Slide Text") }, minLines = 2, modifier = Modifier.fillMaxWidth().weight(1f))

            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SlideBgPalette.forEach { hex ->
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(hex))
                            .border(if (current.bgHex == hex) 2.5.dp else 1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .clickable { slides[safeIdx] = current.copy(bgHex = hex) },
                    )
                }
                OutlinedButton(onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Image")
                }
                IconButton(enabled = safeIdx > 0, onClick = { val item = slides.removeAt(safeIdx); slides.add(safeIdx - 1, item); activeIdx = safeIdx - 1 }) {
                    Icon(Icons.Rounded.ArrowUpward, "Move slide earlier")
                }
                IconButton(enabled = safeIdx < slides.lastIndex, onClick = { val item = slides.removeAt(safeIdx); slides.add(safeIdx + 1, item); activeIdx = safeIdx + 1 }) {
                    Icon(Icons.Rounded.ArrowDownward, "Move slide later")
                }
                IconButton(enabled = slides.size > 1, onClick = { slides.removeAt(safeIdx); activeIdx = (safeIdx - 1).coerceAtLeast(0) }) {
                    Icon(Icons.Rounded.DeleteOutline, "Delete slide")
                }
            }
        }
    }
}
