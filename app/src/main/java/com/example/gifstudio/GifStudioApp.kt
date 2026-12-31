package com.example.gifstudio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.MediaProjectEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

@Composable
fun GifStudioApp(
    onSaveProject: (MediaProjectEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val frames = remember { mutableStateListOf<Bitmap>() }
    var delayMs by remember { mutableIntStateOf(300) }
    var sizePreset by remember { mutableIntStateOf(240) }
    var overlayText by remember { mutableStateOf("") }
    var reverseOrder by remember { mutableStateOf(false) }
    var previewIdx by remember { mutableIntStateOf(0) }
    var isExporting by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var lastGifFile by remember { mutableStateOf<File?>(null) }

    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    uris.mapNotNull { MediaUtils.decodeSampledBitmap(context, it, 480) }
                }
                frames.addAll(loaded)
                onToast("Added ${loaded.size} frame(s)")
            }
        }
    }

    LaunchedEffect(frames.size, delayMs, reverseOrder) {
        if (frames.isEmpty()) return@LaunchedEffect
        while (true) {
            previewIdx = (previewIdx + 1) % frames.size
            delay(delayMs.toLong().coerceAtLeast(80L))
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LT GIF Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Memory-safe animated GIF89a creator (max 20 sampled frames).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(onClick = { multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Add Frames", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(enabled = frames.size > 1, onClick = { reverseOrder = !reverseOrder; frames.reverse() }) {
                Icon(Icons.Rounded.SwapHoriz, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Reverse", style = MaterialTheme.typography.labelSmall)
            }
            if (lastGifFile != null) {
                IconButton(onClick = { LtPermissionManager.shareFile(context, lastGifFile!!, "image/gif", "Share GIF") }) {
                    Icon(Icons.Rounded.Share, "Share GIF", modifier = Modifier.size(18.dp))
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().height(170.dp).background(Color(0xFF111827), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            if (frames.isNotEmpty()) {
                val bmp = frames[previewIdx % frames.size]
                Image(bitmap = bmp.asImageBitmap(), contentDescription = "GIF frame preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.GifBox, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(44.dp))
                    Text("Select 2–20 images to build an animated GIF", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }

        if (frames.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(frames) { idx, bmp ->
                    Card {
                        Box {
                            Image(bmp.asImageBitmap(), "Frame ${idx + 1}", Modifier.size(56.dp), contentScale = ContentScale.Crop)
                            IconButton(onClick = { frames.removeAt(idx) }, modifier = Modifier.align(Alignment.TopEnd)) {
                                Icon(Icons.Rounded.Delete, "Remove frame", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
            Text("Frame delay: ${delayMs}ms", style = MaterialTheme.typography.labelSmall)
            Slider(delayMs.toFloat(), { delayMs = it.toInt() }, valueRange = 80f..1000f)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(180, 240, 320, 400).forEach { sz ->
                    FilterChip(selected = sizePreset == sz, onClick = { sizePreset = sz }, label = { Text("${sz}px", style = MaterialTheme.typography.labelSmall) })
                }
            }
            OutlinedTextField(overlayText, { overlayText = it }, label = { Text("Text overlay (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            if (isExporting) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            } else {
                Button(onClick = {
                    isExporting = true; progress = 0f
                    val snapshot = frames.toList()
                    scope.launch {
                        val outFile = File(MediaUtils.ltRootDir(context, "GifStudio"), "LT_GIF_${System.currentTimeMillis()}.gif")
                        val res = withContext(Dispatchers.IO) {
                            runCatching {
                                FileOutputStream(outFile).use { fos ->
                                    val encoder = GifEncoder(fos, sizePreset, sizePreset, 0)
                                    val pixels = IntArray(sizePreset * sizePreset)
                                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = AColor.WHITE
                                        textSize = sizePreset * 0.1f
                                        setShadowLayer(2f, 1f, 1f, AColor.BLACK)
                                    }
                                    snapshot.forEachIndexed { idx, src ->
                                        val scaled = Bitmap.createScaledBitmap(src, sizePreset, sizePreset, true)
                                        val work = if (overlayText.isNotBlank()) {
                                            val copy = scaled.copy(Bitmap.Config.ARGB_8888, true)
                                            Canvas(copy).drawText(overlayText, 10f, sizePreset - 16f, textPaint)
                                            if (copy !== scaled) scaled.recycle()
                                            copy
                                        } else scaled
                                        work.getPixels(pixels, 0, sizePreset, 0, 0, sizePreset, sizePreset)
                                        encoder.addFrame(pixels, delayMs)
                                        if (work !== src) work.recycle()
                                        progress = (idx + 1).toFloat() / snapshot.size
                                    }
                                    encoder.finish()
                                }
                                outFile
                            }
                        }
                        isExporting = false
                        res.onSuccess {
                            lastGifFile = it
                            onSaveProject(MediaProjectEntity(UUID.randomUUID().toString(), "GIF", it.name, "", it.absolutePath, "${snapshot.size} frames • ${sizePreset}px"))
                            onToast("Exported ${it.name} (${MediaUtils.formatBytes(it.length())})")
                        }.onFailure { onToast("GIF error: ${it.localizedMessage}") }
                    }
                }) { Text("Export Animated GIF") }
            }
        }
    }
}
