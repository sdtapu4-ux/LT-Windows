package com.example.modules

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.hardware.Camera
import android.net.Uri
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer

@Composable
fun QrScannerApp(
    onOpenUrlInBrowser: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraActive by remember { mutableStateOf(false) }
    var lastScan by remember { mutableStateOf<String?>(null) }
    val scanHistory = remember { mutableStateListOf<String>() }

    fun recordResult(raw: String) {
        val cleaned = raw.trim()
        if (cleaned.isEmpty() || cleaned == lastScan) return
        lastScan = cleaned
        if (!scanHistory.contains(cleaned)) scanHistory.add(0, cleaned)
        onToast("QR decoded")
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
        if (granted) cameraActive = true
        else onToast("Camera permission denied. You can still scan from a photo.")
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val decoded = decodeQrFromUri(context, uri)
            if (decoded != null) {
                lastScan = null
                recordResult(decoded)
            } else {
                onToast("No QR or barcode found in that photo")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp).testTag("qr_scanner_app")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = {
                    if (hasCameraPerm) cameraActive = !cameraActive
                    else permLauncher.launch(Manifest.permission.CAMERA)
                },
            ) {
                Icon(Icons.Rounded.CameraAlt, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (cameraActive && hasCameraPerm) "Stop Camera" else "Live Camera")
            }
            OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            ) {
                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("From Photo")
            }
        }

        Spacer(Modifier.height(10.dp))

        // Camera preview area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0E1420)),
            contentAlignment = Alignment.Center,
        ) {
            if (hasCameraPerm && cameraActive) {
                LegacyCameraQrPreview(
                    onResult = { text -> recordResult(text) },
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Rounded.QrCodeScanner, null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (hasCameraPerm) "Tap 'Live Camera' to scan QR/barcodes offline"
                        else "Grant camera access or pick a photo to scan offline",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        val currentResult = lastScan
        if (currentResult != null) {
            val isUrl = currentResult.startsWith("http://") || currentResult.startsWith("https://")
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Scanned Result", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(currentResult, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("QR Result", currentResult))
                            onToast("Copied scan result")
                        }) { Icon(Icons.Rounded.ContentCopy, "Copy result") }
                        IconButton(onClick = { LtWorkspaceFiles.shareText(context, currentResult, "Scanned QR Code") }) {
                            Icon(Icons.Rounded.Share, "Share result")
                        }
                        if (isUrl) {
                            Button(onClick = { onOpenUrlInBrowser(currentResult) }) {
                                Icon(Icons.Rounded.OpenInBrowser, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open in LT Browser")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Text("Scan History (${scanHistory.size})", style = MaterialTheme.typography.titleSmall)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(scanHistory) { item ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("QR", item))
                            onToast("Copied")
                        }) { Icon(Icons.Rounded.ContentCopy, "Copy", modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun LegacyCameraQrPreview(
    onResult: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reader = remember { MultiFormatReader() }
    var lastDecodeMs by remember { mutableStateOf(0L) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                cameraRef?.setPreviewCallback(null)
                cameraRef?.stopPreview()
                cameraRef?.release()
            }
            cameraRef = null
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        runCatching {
                            val cam = Camera.open()
                            cam.setDisplayOrientation(90)
                            cam.setPreviewTexture(surface)
                            val size = cam.parameters.previewSize
                            cam.setPreviewCallback { data, _ ->
                                val now = System.currentTimeMillis()
                                if (data == null || now - lastDecodeMs < 350L) return@setPreviewCallback
                                lastDecodeMs = now
                                runCatching {
                                    val source = PlanarYUVLuminanceSource(data, size.width, size.height, 0, 0, size.width, size.height, false)
                                    val bitmap = BinaryBitmap(HybridBinarizer(source))
                                    val res = reader.decodeWithState(bitmap)
                                    post { onResult(res.text) }
                                }
                                reader.reset()
                            }
                            cam.startPreview()
                            cameraRef = cam
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        runCatching {
                            cameraRef?.setPreviewCallback(null)
                            cameraRef?.stopPreview()
                            cameraRef?.release()
                        }
                        cameraRef = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        modifier = modifier,
    )
}

private fun decodeQrFromUri(context: Context, uri: Uri): String? = runCatching {
    val bmp = context.contentResolver.openInputStream(uri)?.use { input ->
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeStream(input, null, opts)
    } ?: return null
    val w = bmp.width
    val h = bmp.height
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    bmp.recycle()
    val source = RGBLuminanceSource(w, h, pixels)
    val result = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)))
    result.text
}.getOrNull()
