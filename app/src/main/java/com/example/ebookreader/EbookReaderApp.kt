package com.example.ebookreader

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NavigateBefore
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.database.EbookRecordEntity
import com.example.ui.theme.FluentDanger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID
import java.util.zip.ZipInputStream

@Composable
fun EbookReaderApp(
    books: List<EbookRecordEntity>,
    readerTheme: String, // LIGHT, DARK, SEPIA
    fontSizeSp: Float,
    lineSpacing: Float,
    onUpsertBook: (EbookRecordEntity) -> Unit,
    onDeleteBook: (String) -> Unit,
    onSetPrefs: (theme: String, fontSizeSp: Float, lineSpacing: Float) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var activeBook by remember { mutableStateOf<EbookRecordEntity?>(null) }
    var textPages by remember { mutableStateOf<List<String>>(emptyList()) }
    var pdfBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: "book.txt"
            val ext = name.substringAfterLast('.', "txt").uppercase()
            val fmt = when {
                ext == "PDF" -> "PDF"
                ext == "EPUB" -> "EPUB"
                ext in listOf("MD", "MARKDOWN") -> "MD"
                else -> "TXT"
            }
            val record = EbookRecordEntity(
                id = UUID.randomUUID().toString(),
                title = name.substringBeforeLast('.'),
                uriString = uri.toString(),
                format = fmt,
            )
            onUpsertBook(record)
            activeBook = record
            onToast("Added \"$name\" to library")
        }
    }

    LaunchedEffect(activeBook?.id, activeBook?.currentPage) {
        val book = activeBook ?: return@LaunchedEffect
        val uri = Uri.parse(book.uriString)
        if (book.format == "PDF") {
            val pair = withContext(Dispatchers.IO) { renderPdfPage(context, uri, book.currentPage) }
            if (pair != null) {
                pdfBitmap = pair.first
                if (pair.second != book.totalPages) {
                    val updated = book.copy(totalPages = pair.second, lastReadMillis = System.currentTimeMillis())
                    activeBook = updated; onUpsertBook(updated)
                }
            }
        } else {
            if (textPages.isEmpty()) {
                val pages = withContext(Dispatchers.IO) { loadTextBookPages(context, uri, book.format) }
                textPages = pages.ifEmpty { listOf("Unable to read text content from this file.") }
                val updated = book.copy(totalPages = textPages.size, lastReadMillis = System.currentTimeMillis())
                activeBook = updated; onUpsertBook(updated)
            }
        }
    }

    val open = activeBook
    if (open == null) {
        // Library Screen
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("ebook_reader_app"),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("LT E-book Reader", style = MaterialTheme.typography.titleLarge)
                        Text("Supports PDF, EPUB, TXT & Markdown via SAF.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { picker.launch(arrayOf("application/pdf", "application/epub+zip", "text/plain", "text/markdown", "*/*")) }) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("Import")
                    }
                }
            }
            if (books.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Book, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Your library is empty", style = MaterialTheme.typography.titleSmall)
                            Text("Import local PDF, EPUB, TXT, or Markdown books.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                item {
                    val last = books.first()
                    OutlinedButton(onClick = { textPages = emptyList(); pdfBitmap = null; activeBook = last }, modifier = Modifier.fillMaxWidth()) {
                        Text("Continue Reading: ${last.title} (${last.currentPage + 1}/${last.totalPages})")
                    }
                }
                items(books, key = { it.id }) { book ->
                    val frac = if (book.totalPages > 0) (book.currentPage + 1).toFloat() / book.totalPages else 0f
                    Surface(
                        onClick = { textPages = emptyList(); pdfBitmap = null; activeBook = book },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(book.format, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(book.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Page ${book.currentPage + 1} of ${book.totalPages} • ${(frac * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(progress = { frac.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            }
                            IconButton(onClick = { onDeleteBook(book.id); onToast("Removed book") }) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove book", tint = FluentDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Active Reader View
        val (bg, fg) = when (readerTheme) {
            "LIGHT" -> Color(0xFFFAFAFA) to Color(0xFF111827)
            "SEPIA" -> Color(0xFFF4ECD8) to Color(0xFF3E2C1C)
            else -> Color(0xFF0F172A) to Color(0xFFE2E8F0)
        }
        val bookmarks = remember(open.bookmarksJson) {
            runCatching {
                val arr = JSONArray(open.bookmarksJson)
                List(arr.length()) { arr.getInt(it) }.toSet()
            }.getOrDefault(emptySet())
        }
        val isBookmarked = open.currentPage in bookmarks

        Column(modifier = Modifier.fillMaxSize().background(bg).padding(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { activeBook = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to library", tint = fg) }
                Text(open.title, color = fg, style = MaterialTheme.typography.titleSmall, maxLines = 1, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    val nextSet = if (isBookmarked) bookmarks - open.currentPage else bookmarks + open.currentPage
                    val updated = open.copy(bookmarksJson = JSONArray(nextSet.toList()).toString())
                    activeBook = updated; onUpsertBook(updated)
                    onToast(if (isBookmarked) "Removed bookmark" else "Bookmarked page ${open.currentPage + 1}")
                }) {
                    Icon(if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, "Bookmark", tint = fg)
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("LIGHT", "DARK", "SEPIA").forEach { t ->
                    FilterChip(selected = readerTheme == t, onClick = { onSetPrefs(t, fontSizeSp, lineSpacing) }, label = { Text(t) })
                }
                if (open.format != "PDF") {
                    Text("A", color = fg, fontSize = 12.sp)
                    Slider(value = fontSizeSp, onValueChange = { onSetPrefs(readerTheme, it, lineSpacing) }, valueRange = 12f..26f, modifier = Modifier.width(96.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Find") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        modifier = Modifier.width(130.dp),
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp)) {
                if (open.format == "PDF") {
                    pdfBitmap?.let { bmp ->
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "PDF page", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    }
                } else {
                    val pageText = textPages.getOrElse(open.currentPage.coerceIn(0, (textPages.size - 1).coerceAtLeast(0))) { "" }
                    Text(
                        text = pageText,
                        color = fg,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * lineSpacing).sp,
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(enabled = open.currentPage > 0, onClick = {
                    val u = open.copy(currentPage = (open.currentPage - 1).coerceAtLeast(0), lastReadMillis = System.currentTimeMillis())
                    activeBook = u; onUpsertBook(u)
                }) { Icon(Icons.Rounded.NavigateBefore, null, tint = fg); Text("Prev", color = fg) }
                Text("Page ${open.currentPage + 1} / ${open.totalPages}", color = fg, style = MaterialTheme.typography.labelMedium)
                OutlinedButton(enabled = open.currentPage < open.totalPages - 1, onClick = {
                    val u = open.copy(currentPage = (open.currentPage + 1).coerceAtMost((open.totalPages - 1).coerceAtLeast(0)), lastReadMillis = System.currentTimeMillis())
                    activeBook = u; onUpsertBook(u)
                }) { Text("Next", color = fg); Icon(Icons.Rounded.NavigateNext, null, tint = fg) }
            }
        }
    }
}

private fun renderPdfPage(context: Context, uri: Uri, pageIdx: Int): Pair<Bitmap, Int>? = runCatching {
    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
        PdfRenderer(pfd).use { renderer ->
            val safe = pageIdx.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
            renderer.openPage(safe).use { page ->
                val bmp = Bitmap.createBitmap(page.width.coerceAtMost(1200), page.height.coerceAtMost(1600), Bitmap.Config.ARGB_8888)
                bmp.eraseColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp to renderer.pageCount
            }
        }
    }
}.getOrNull()

private fun loadTextBookPages(context: Context, uri: Uri, format: String): List<String> = runCatching {
    val fullText = if (format == "EPUB") {
        val sb = StringBuilder()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val n = entry.name.lowercase()
                    if (!entry.isDirectory && (n.endsWith(".xhtml") || n.endsWith(".html") || n.endsWith(".htm"))) {
                        val raw = zis.bufferedReader().readText()
                        val clean = raw.replace(Regex("<script[^>]*>.*?</script>", RegexOption.DOT_MATCHES_ALL), "")
                            .replace(Regex("<style[^>]*>.*?</style>", RegexOption.DOT_MATCHES_ALL), "")
                            .replace(Regex("<[^>]+>"), " ")
                            .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                            .replace(Regex("\\s+"), " ").trim()
                        if (clean.length > 20) sb.append(clean).append("\n\n")
                    }
                    entry = zis.nextEntry
                }
            }
        }
        sb.toString()
    } else {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
    }
    fullText.chunked(1800).ifEmpty { listOf("(Empty book)") }
}.getOrDefault(emptyList())
