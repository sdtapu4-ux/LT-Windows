package com.example.modules

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfReaderApp(
    allBookmarks: Map<String, Set<Int>>,
    onToggleBookmark: (docKey: String, pageIndex: Int) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var pdfUri by remember { mutableStateOf<Uri?>(null) }
    var docName by remember { mutableStateOf("No PDF opened") }
    var pageCount by remember { mutableIntStateOf(0) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInput by remember { mutableStateOf("") }
    var bookmarkFilter by remember { mutableStateOf("") }

    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }

    fun closePdf() {
        pageBitmap?.recycle()
        pageBitmap = null
        runCatching { renderer?.close() }
        runCatching { pfd?.close() }
        renderer = null
        pfd = null
        pageCount = 0
        pageIndex = 0
    }

    DisposableEffect(Unit) { onDispose { closePdf() } }

    LaunchedEffect(pdfUri) {
        val uri = pdfUri ?: return@LaunchedEffect
        closePdf()
        withContext(Dispatchers.IO) {
            runCatching {
                val fd = context.contentResolver.openFileDescriptor(uri, "r") ?: error("Cannot open file")
                val r = PdfRenderer(fd)
                pfd = fd
                renderer = r
                pageCount = r.pageCount
                pageIndex = 0
            }.onFailure {
                withContext(Dispatchers.Main) { onToast("Unable to open PDF: ${it.localizedMessage ?: "error"}") }
            }
        }
    }

    // Render current page safely capped for 3 GB RAM devices
    LaunchedEffect(renderer, pageIndex) {
        val r = renderer ?: return@LaunchedEffect
        if (pageIndex !in 0 until r.pageCount) return@LaunchedEffect
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                r.openPage(pageIndex).use { page ->
                    val maxWidth = 1080
                    val ratio = maxWidth.toFloat() / page.width.coerceAtLeast(1)
                    val w = (page.width * ratio).toInt().coerceIn(320, 1440)
                    val h = (page.height * ratio).toInt().coerceIn(320, 2200)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }.getOrNull()
        }
        val old = pageBitmap
        pageBitmap = rendered
        old?.recycle()
        scale = 1f
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            pdfUri = uri
            docName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "document.pdf"
        }
    }

    val docKey = pdfUri?.toString().orEmpty()
    val docBookmarks = allBookmarks[docKey].orEmpty().sorted()
    val isBookmarked = pageIndex in docBookmarks
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 3.5f)
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp).testTag("pdf_reader_app")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Button(onClick = { pdfPicker.launch(arrayOf("application/pdf")) }) {
                Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open PDF")
            }
            Text(docName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (pageCount > 0) {
                IconButton(onClick = { onToggleBookmark(docKey, pageIndex) }) {
                    Icon(if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, "Bookmark page", tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onClick = { jumpInput = (pageIndex + 1).toString(); showJumpDialog = true }) {
                    Icon(Icons.Rounded.Search, "Jump to page")
                }
                IconButton(onClick = { scale = 1f }) {
                    Icon(Icons.Rounded.Refresh, "Reset zoom")
                }
            }
        }

        if (docBookmarks.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Bookmarks:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                docBookmarks.filter { bookmarkFilter.isBlank() || (it + 1).toString().contains(bookmarkFilter) }.forEach { p ->
                    FilterChip(
                        selected = p == pageIndex,
                        onClick = { pageIndex = p },
                        label = { Text("p.${p + 1}") },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1A2230))
                .transformable(transformState),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1A2230),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            val bmp = pageBitmap
            if (bmp == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.PictureAsPdf, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Open any PDF from your device", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text("Supports pinch zoom & persistent page bookmarks", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            } else {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "PDF Page ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale),
                )
            }
        }

        if (pageCount > 0) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutlinedButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null)
                    Text("Prev")
                }
                Text("Page ${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(onClick = { if (pageIndex + 1 < pageCount) pageIndex++ }, enabled = pageIndex + 1 < pageCount) {
                    Text("Next")
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
                }
            }
        }
    }

    if (showJumpDialog) {
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Jump to Page / Filter Bookmarks") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = jumpInput,
                        onValueChange = { jumpInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Page number (1–$pageCount)") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = bookmarkFilter,
                        onValueChange = { bookmarkFilter = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Filter bookmarked pages") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = (jumpInput.toIntOrNull() ?: (pageIndex + 1)) - 1
                    if (target in 0 until pageCount) pageIndex = target
                    showJumpDialog = false
                }) { Text("Go") }
            },
            dismissButton = { TextButton(onClick = { showJumpDialog = false }) { Text("Cancel") } },
        )
    }
}
