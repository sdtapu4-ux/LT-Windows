package com.example.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.FluentDanger
import java.io.File

private enum class ScanFilter(val label: String) {
    ORIGINAL("Original"),
    GRAYSCALE("Grayscale"),
    BW_DOC("B&W Doc"),
}

private data class ScannedPage(
    val source: Bitmap,
    val rotationDeg: Float = 0f,
    val brightness: Float = 0f,
    val filter: ScanFilter = ScanFilter.ORIGINAL,
    val cropInsetFraction: Float = 0f,
)

@Composable
fun ScannerApp(
    onToast: (String) -> Unit,
    onLogActivity: (String, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraOpen by remember { mutableStateOf(false) }
    var docName by remember { mutableStateOf("scan_${System.currentTimeMillis() % 10000}") }
    val pages = remember { mutableStateListOf<ScannedPage>() }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var showCropSlider by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var lastExportFile by remember { mutableStateOf<File?>(null) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
        if (granted) cameraOpen = true else onToast("Camera permission denied. Use 'Import Photo' instead.")
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    val bmp = BitmapFactory.decodeStream(input, null, opts) ?: error("Bad image")
                    pages.add(ScannedPage(bmp))
                    selectedIdx = pages.lastIndex
                    cameraOpen = false
                }
            }.onFailure { onToast("Could not import image") }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pages.forEach { it.source.recycle() }
            pages.clear()
        }
    }

    val currentPage = pages.getOrNull(selectedIdx)
    val previewBitmap = remember(currentPage) {
        currentPage?.let { renderProcessedPage(it) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp).testTag("scanner_app")) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = {
                if (hasCameraPerm) cameraOpen = !cameraOpen
                else permLauncher.launch(Manifest.permission.CAMERA)
            }) {
                Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (cameraOpen && hasCameraPerm) "Close Camera" else "CameraX")
            }
            OutlinedButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import Photo")
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0E1420)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                cameraOpen && hasCameraPerm -> {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                providerFuture.addListener({
                                    runCatching {
                                        val provider = providerFuture.get()
                                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                                        val capture = ImageCapture.Builder()
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                        provider.unbindAll()
                                        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                                        imageCapture = capture
                                    }.onFailure { onToast("CameraX unavailable on this device") }
                                }, ContextCompat.getMainExecutor(ctx))
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Button(
                        onClick = {
                            val cap = imageCapture ?: return@Button
                            val tmp = File(context.cacheDir, "lt_scan_tmp_${System.currentTimeMillis()}.jpg")
                            val outOpts = ImageCapture.OutputFileOptions.Builder(tmp).build()
                            cap.takePicture(
                                outOpts,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        runCatching {
                                            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                                            val bmp = BitmapFactory.decodeFile(tmp.absolutePath, opts) ?: error("Decode failed")
                                            tmp.delete()
                                            pages.add(ScannedPage(bmp))
                                            selectedIdx = pages.lastIndex
                                            cameraOpen = false
                                            onToast("Captured page ${pages.size}")
                                        }.onFailure { onToast("Failed to process capture") }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        onToast("Capture failed: ${exception.message ?: "error"}")
                                    }
                                },
                            )
                        },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp),
                    ) { Text("Capture Page") }
                }
                previewBitmap != null -> {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Scanned document preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Rounded.DocumentScanner, null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Scan documents offline with CameraX", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.titleSmall)
                    Text("Camera permission is requested only when opening the scanner.", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (currentPage != null) {
            Spacer(Modifier.height(6.dp))
            // Multi-page strip & filters
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pages.forEachIndexed { idx, _ ->
                    FilterChip(selected = idx == selectedIdx, onClick = { selectedIdx = idx }, label = { Text("P${idx + 1}") })
                }
                ScanFilter.entries.forEach { f ->
                    FilterChip(
                        selected = currentPage.filter == f,
                        onClick = { pages[selectedIdx] = currentPage.copy(filter = f) },
                        label = { Text(f.label) },
                    )
                }
                IconButton(onClick = { pages[selectedIdx] = currentPage.copy(rotationDeg = (currentPage.rotationDeg + 90f) % 360f) }) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, "Rotate")
                }
                IconButton(onClick = { showCropSlider = !showCropSlider }) {
                    Icon(Icons.Rounded.Crop, "Manual crop", tint = if (showCropSlider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onClick = {
                    val removed = pages.removeAt(selectedIdx)
                    removed.source.recycle()
                    selectedIdx = selectedIdx.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                }) { Icon(Icons.Rounded.DeleteOutline, "Remove page", tint = FluentDanger) }
            }

            if (showCropSlider) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Crop Margin", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(80.dp))
                    Slider(
                        value = currentPage.cropInsetFraction,
                        onValueChange = { pages[selectedIdx] = currentPage.copy(cropInsetFraction = it) },
                        valueRange = 0f..0.25f,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Brightness", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(80.dp))
                Slider(
                    value = currentPage.brightness,
                    onValueChange = { pages[selectedIdx] = currentPage.copy(brightness = it) },
                    valueRange = -60f..80f,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = docName,
                    onValueChange = { docName = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' } },
                    label = { Text("Document name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    runCatching {
                        val file = savePagesAsPdf(context, pages, docName.ifBlank { "lt_scan" })
                        lastExportFile = file
                        onLogActivity("Scanned PDF: ${file.name}", "LT Scanner")
                        onToast("Saved ${file.name}")
                    }.onFailure { onToast("PDF export failed") }
                }) {
                    Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF")
                }
                OutlinedButton(onClick = {
                    runCatching {
                        val outBmp = renderProcessedPage(currentPage)
                        val file = File(LtWorkspaceFiles.picturesDir(context), "${docName.ifBlank { "lt_scan" }}.png")
                        file.outputStream().use { outBmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        lastExportFile = file
                        onLogActivity("Saved Scan Image: ${file.name}", "LT Scanner")
                        onToast("Saved ${file.name}")
                    }.onFailure { onToast("Image save failed") }
                }) { Icon(Icons.Rounded.Save, "Save image", modifier = Modifier.size(16.dp)) }
                IconButton(onClick = {
                    val f = lastExportFile
                    if (f != null && f.exists()) LtWorkspaceFiles.shareFile(context, f, onToast)
                    else onToast("Save as PDF or image first to share")
                }) { Icon(Icons.Rounded.Share, "Share document") }
            }
        }
    }
}

private fun renderProcessedPage(page: ScannedPage): Bitmap {
    val src = page.source
    val insetX = (src.width * page.cropInsetFraction).toInt().coerceAtMost(src.width / 3)
    val insetY = (src.height * page.cropInsetFraction).toInt().coerceAtMost(src.height / 3)
    val cropped = Bitmap.createBitmap(src, insetX, insetY, (src.width - insetX * 2).coerceAtLeast(1), (src.height - insetY * 2).coerceAtLeast(1))
    val mat = Matrix().apply { if (page.rotationDeg != 0f) postRotate(page.rotationDeg) }
    val rotated = Bitmap.createBitmap(cropped, 0, 0, cropped.width, cropped.height, mat, true)
    val out = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val cm = ColorMatrix()
    when (page.filter) {
        ScanFilter.GRAYSCALE -> cm.setSaturation(0f)
        ScanFilter.BW_DOC -> {
            cm.setSaturation(0f)
            val contrast = 1.9f
            val t = (-0.5f * contrast + 0.5f) * 255f + page.brightness
            cm.postConcat(ColorMatrix(floatArrayOf(contrast, 0f, 0f, 0f, t, 0f, contrast, 0f, 0f, t, 0f, 0f, contrast, 0f, t, 0f, 0f, 0f, 1f, 0f)))
        }
        ScanFilter.ORIGINAL -> {
            val b = page.brightness
            cm.postConcat(ColorMatrix(floatArrayOf(1f, 0f, 0f, 0f, b, 0f, 1f, 0f, 0f, b, 0f, 0f, 1f, 0f, b, 0f, 0f, 0f, 1f, 0f)))
        }
    }
    canvas.drawBitmap(rotated, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
    if (cropped != src && cropped != rotated) cropped.recycle()
    if (rotated != src && rotated != out) rotated.recycle()
    return out
}

private fun savePagesAsPdf(context: android.content.Context, pages: List<ScannedPage>, baseName: String): File {
    val pdf = PdfDocument()
    pages.forEachIndexed { idx, p ->
        val bmp = renderProcessedPage(p)
        val info = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, idx + 1).create()
        val page = pdf.startPage(info)
        page.canvas.drawBitmap(bmp, 0f, 0f, null)
        pdf.finishPage(page)
        bmp.recycle()
    }
    val outFile = File(LtWorkspaceFiles.documentsDir(context), "${baseName}.pdf")
    outFile.outputStream().use { pdf.writeTo(it) }
    pdf.close()
    return outFile
}
