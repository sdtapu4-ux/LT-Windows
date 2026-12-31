package com.example.codeeditor

import android.annotation.SuppressLint
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID

private data class EditorTab(
    val id: String = UUID.randomUUID().toString(),
    val fileName: String,
    val content: String,
    val savedContent: String,
    val uri: Uri? = null,
    val undoStack: List<String> = emptyList(),
    val redoStack: List<String> = emptyList(),
) {
    val extension: String get() = fileName.substringAfterLast('.', "txt").lowercase()
    val isDirty: Boolean get() = content != savedContent
}

@Composable
fun CodeEditorApp(
    onToast: (String) -> Unit,
    onLogActivity: (String, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val starterHtml = """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>LT Demo</title>
  <style>
    body { font-family: sans-serif; padding: 16px; background: #0f172a; color: #e2e8f0; }
    h1 { color: #38bdf8; }
  </style>
</head>
<body>
  <h1>LT Code Editor</h1>
  <p>Offline sandboxed preview (JavaScript disabled for safety).</p>
</body>
</html>"""

    val tabs = remember {
        mutableStateListOf(EditorTab(fileName = "index.html", content = starterHtml, savedContent = starterHtml))
    }
    var activeIndex by remember { mutableIntStateOf(0) }
    var darkTheme by remember { mutableStateOf(true) }
    var wordWrap by remember { mutableStateOf(true) }
    var fontSizeSp by remember { mutableFloatStateOf(13f) }
    var showFindDialog by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var showHtmlPreview by remember { mutableStateOf(false) }

    val activeTab = tabs.getOrNull(activeIndex)

    fun updateActive(transform: (EditorTab) -> EditorTab) {
        val idx = activeIndex
        if (idx in tabs.indices) tabs[idx] = transform(tabs[idx])
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                } ?: uri.lastPathSegment ?: "file.txt"
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                tabs.add(EditorTab(fileName = name, content = text, savedContent = text, uri = uri))
                activeIndex = tabs.lastIndex
                onLogActivity("Opened $name", "LT Code Editor")
                onToast("Opened $name")
            }.onFailure { onToast("Could not open file") }
        }
    }

    val saveAsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val current = activeTab ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(current.content.toByteArray(Charsets.UTF_8)) }
                val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                } ?: current.fileName
                updateActive { it.copy(fileName = name, uri = uri, savedContent = it.content) }
                onLogActivity("Saved $name", "LT Code Editor")
                onToast("Saved $name")
            }.onFailure { onToast("Save As failed") }
        }
    }

    val bg = if (darkTheme) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    val gutterBg = if (darkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    val textColor = if (darkTheme) Color(0xFFE2E8F0) else Color(0xFF0F172A)

    Column(modifier = Modifier.fillMaxSize().testTag("code_editor_app")) {
        // Toolbar
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                tabs.add(EditorTab(fileName = "untitled_${tabs.size + 1}.txt", content = "", savedContent = ""))
                activeIndex = tabs.lastIndex
            }) { Icon(Icons.Rounded.Add, "New file") }
            IconButton(onClick = { openLauncher.launch(arrayOf("text/*", "application/json", "application/xml", "*/*")) }) {
                Icon(Icons.Rounded.FolderOpen, "Open file via SAF")
            }
            IconButton(onClick = {
                val cur = activeTab ?: return@IconButton
                if (cur.uri != null) {
                    runCatching {
                        context.contentResolver.openOutputStream(cur.uri, "wt")?.use { it.write(cur.content.toByteArray(Charsets.UTF_8)) }
                            ?: error("Stream null")
                        updateActive { it.copy(savedContent = it.content) }
                        onLogActivity("Saved ${cur.fileName}", "LT Code Editor")
                        onToast("Saved ${cur.fileName}")
                    }.onFailure { saveAsLauncher.launch(cur.fileName) }
                } else {
                    saveAsLauncher.launch(cur.fileName)
                }
            }) { Icon(Icons.Rounded.Save, "Save") }
            IconButton(onClick = { activeTab?.let { saveAsLauncher.launch(it.fileName) } }) {
                Icon(Icons.Rounded.SaveAs, "Save As")
            }
            IconButton(
                enabled = activeTab?.undoStack?.isNotEmpty() == true,
                onClick = {
                    updateActive { t ->
                        val prev = t.undoStack.lastOrNull() ?: return@updateActive t
                        t.copy(content = prev, undoStack = t.undoStack.dropLast(1), redoStack = t.redoStack + t.content)
                    }
                },
            ) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
            IconButton(
                enabled = activeTab?.redoStack?.isNotEmpty() == true,
                onClick = {
                    updateActive { t ->
                        val next = t.redoStack.lastOrNull() ?: return@updateActive t
                        t.copy(content = next, redoStack = t.redoStack.dropLast(1), undoStack = t.undoStack + t.content)
                    }
                },
            ) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
            IconButton(onClick = { showFindDialog = true }) { Icon(Icons.Rounded.FindReplace, "Find and Replace") }
            IconButton(onClick = { wordWrap = !wordWrap }) {
                Icon(Icons.AutoMirrored.Rounded.WrapText, "Toggle word wrap", tint = if (wordWrap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { darkTheme = !darkTheme }) {
                Icon(if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, "Toggle editor theme")
            }
            if (activeTab?.extension in listOf("html", "htm")) {
                FilterChip(
                    selected = showHtmlPreview,
                    onClick = { showHtmlPreview = !showHtmlPreview },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Preview") },
                )
            }
        }

        // File Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEachIndexed { idx, tab ->
                val selected = idx == activeIndex
                Surface(
                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
                    color = if (selected) bg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable { activeIndex = idx },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)) {
                        Text(
                            "${if (tab.isDirty) "• " else ""}${tab.fileName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) textColor else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (tabs.size > 1) {
                            IconButton(
                                onClick = {
                                    tabs.removeAt(idx)
                                    activeIndex = activeIndex.coerceIn(0, tabs.lastIndex)
                                },
                                modifier = Modifier.size(32.dp),
                            ) { Icon(Icons.Rounded.Close, "Close tab", modifier = Modifier.size(14.dp), tint = if (selected) textColor else MaterialTheme.colorScheme.onSurface) }
                        } else {
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Editor or Sandboxed HTML Preview
        val current = activeTab
        if (current != null) {
            if (showHtmlPreview && current.extension in listOf("html", "htm")) {
                SandboxedHtmlPreview(html = current.content, modifier = Modifier.weight(1f).fillMaxWidth())
            } else {
                val lines = remember(current.content) { current.content.split('\n').size.coerceAtLeast(1) }
                val vScroll = rememberScrollState()
                val hScroll = rememberScrollState()
                val transformation = remember(current.extension, darkTheme) {
                    SyntaxVisualTransformation(current.extension, darkTheme)
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth().background(bg).verticalScroll(vScroll),
                ) {
                    // Line numbers gutter
                    Column(
                        modifier = Modifier.background(gutterBg).fillMaxHeight().padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        for (i in 1..lines) {
                            Text(
                                i.toString(),
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = fontSizeSp.sp,
                                    lineHeight = (fontSizeSp * 1.45f).sp,
                                    color = if (darkTheme) Color(0xFF64748B) else Color(0xFF64748B),
                                ),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (!wordWrap) Modifier.horizontalScroll(hScroll) else Modifier)
                            .padding(10.dp),
                    ) {
                        BasicTextField(
                            value = current.content,
                            onValueChange = { next ->
                                // Simple auto-indentation when inserting newline
                                val processed = if (next.length == current.content.length + 1 && next.endsWith("\n")) {
                                    val prevLine = current.content.substringAfterLast('\n')
                                    val indent = prevLine.takeWhile { it == ' ' || it == '\t' }
                                    val extra = if (prevLine.trimEnd().endsWith("{")) "  " else ""
                                    next + indent + extra
                                } else next
                                updateActive { t ->
                                    t.copy(
                                        content = processed,
                                        undoStack = (t.undoStack + t.content).takeLast(40),
                                        redoStack = emptyList(),
                                    )
                                }
                            },
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.45f).sp,
                                color = textColor,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            visualTransformation = transformation,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            // Status bar
            Row(
                modifier = Modifier.fillMaxWidth().background(gutterBg).padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${current.extension.uppercase()} • ${current.content.lines().size} lines • ${if (current.isDirty) "Unsaved" else "Saved"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.8f),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("A-", style = MaterialTheme.typography.labelSmall, color = textColor, modifier = Modifier.clickable { fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(10f) }.padding(4.dp))
                    Text("${fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelSmall, color = textColor)
                    Text("A+", style = MaterialTheme.typography.labelSmall, color = textColor, modifier = Modifier.clickable { fontSizeSp = (fontSizeSp + 1f).coerceAtMost(22f) }.padding(4.dp))
                }
            }
        }
    }

    if (showFindDialog) {
        AlertDialog(
            onDismissRequest = { showFindDialog = false },
            title = { Text("Find & Replace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = findQuery, onValueChange = { findQuery = it }, label = { Text("Find") }, singleLine = true)
                    OutlinedTextField(value = replaceQuery, onValueChange = { replaceQuery = it }, label = { Text("Replace with") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cur = activeTab
                    if (cur != null && findQuery.isNotEmpty()) {
                        val count = cur.content.windowed(findQuery.length).count { it == findQuery }
                        if (count > 0) {
                            updateActive { t -> t.copy(content = t.content.replace(findQuery, replaceQuery), undoStack = t.undoStack + t.content, redoStack = emptyList()) }
                            onToast("Replaced $count occurrence(s)")
                        } else {
                            onToast("No matches found")
                        }
                    }
                    showFindDialog = false
                }) { Text("Replace All") }
            },
            dismissButton = { TextButton(onClick = { showFindDialog = false }) { Text("Close") } },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedHtmlPreview(html: String, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
        },
        update = { wv ->
            wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        },
        modifier = modifier,
    )
}

private class SyntaxVisualTransformation(
    private val ext: String,
    private val dark: Boolean,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val src = text.text
        val kwColor = if (dark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
        val strColor = if (dark) Color(0xFF86EFAC) else Color(0xFF15803D)
        val numColor = if (dark) Color(0xFFFCD34D) else Color(0xFFB45309)
        val commentColor = Color(0xFF94A3B8)

        val annotated = buildAnnotatedString {
            append(src)
            // Strings
            Regex("""("[^"\n]*"|'[^'\n]*')""").findAll(src).forEach {
                addStyle(SpanStyle(color = strColor), it.range.first, it.range.last + 1)
            }
            // Numbers
            Regex("""\b\d+(\.\d+)?\b""").findAll(src).forEach {
                addStyle(SpanStyle(color = numColor), it.range.first, it.range.last + 1)
            }
            // Language keywords / tags
            val pattern = when (ext) {
                "html", "htm", "xml" -> Regex("""</?[a-zA-Z0-9_-]+|/?>""")
                "css" -> Regex("""\b(color|background|padding|margin|display|flex|font-family|font-size|border|width|height)\b""")
                "json" -> Regex("""\b(true|false|null)\b""")
                else -> Regex("""\b(function|const|let|var|return|if|else|for|while|class|import|export|fun|val|true|false|null)\b""")
            }
            pattern.findAll(src).forEach {
                addStyle(SpanStyle(color = kwColor), it.range.first, it.range.last + 1)
            }
            // Comments
            Regex("""(//[^\n]*|/\*[\s\S]*?\*/|<!--[\s\S]*?-->)""").findAll(src).forEach {
                addStyle(SpanStyle(color = commentColor), it.range.first, it.range.last + 1)
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}
