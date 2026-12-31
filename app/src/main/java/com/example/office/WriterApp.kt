package com.example.office

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.database.OfficeDocumentEntity
import org.json.JSONObject
import java.util.UUID

private data class WriterDocModel(
    val body: String = "",
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val headingLevel: Int = 0, // 0=Body, 1=H1, 2=H2
    val align: String = "LEFT", // LEFT, CENTER, RIGHT
)

private fun encodeWriterModel(m: WriterDocModel): String = JSONObject().apply {
    put("body", m.body); put("bold", m.isBold); put("italic", m.isItalic)
    put("underline", m.isUnderline); put("heading", m.headingLevel); put("align", m.align)
}.toString()

private fun decodeWriterModel(json: String): WriterDocModel = runCatching {
    val o = JSONObject(json)
    WriterDocModel(
        body = o.optString("body", ""),
        isBold = o.optBoolean("bold", false),
        isItalic = o.optBoolean("italic", false),
        isUnderline = o.optBoolean("underline", false),
        headingLevel = o.optInt("heading", 0),
        align = o.optString("align", "LEFT"),
    )
}.getOrDefault(WriterDocModel(body = json))

@Composable
fun WriterApp(
    documents: List<OfficeDocumentEntity>,
    onSaveDocument: (OfficeDocumentEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val writerDocs = remember(documents) { documents.filter { it.docType == "WRITER" } }
    var docId by remember { mutableStateOf(writerDocs.firstOrNull()?.id ?: UUID.randomUUID().toString()) }
    var title by remember { mutableStateOf(writerDocs.firstOrNull()?.title ?: "Untitled Document") }
    var model by remember {
        mutableStateOf(writerDocs.firstOrNull()?.let { decodeWriterModel(it.contentJson) } ?: WriterDocModel())
    }
    var showDocPicker by remember { mutableStateOf(false) }
    var showFindDialog by remember { mutableStateOf(false) }
    var findText by remember { mutableStateOf("") }
    var replaceText by remember { mutableStateOf("") }

    val exportHtml = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri ->
        if (uri != null) {
            runCatching {
                val html = buildWriterHtml(title, model)
                context.contentResolver.openOutputStream(uri)?.use { it.write(html.toByteArray(Charsets.UTF_8)) }
                onToast("Exported HTML document")
            }.onFailure { onToast("Export failed") }
        }
    }

    val wordCount = remember(model.body) {
        model.body.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun persist() {
        val entity = OfficeDocumentEntity(
            id = docId,
            title = title.trim().ifBlank { "Untitled Document" },
            docType = "WRITER",
            contentJson = encodeWriterModel(model),
            wordCount = wordCount,
            updatedAtMillis = System.currentTimeMillis(),
        )
        onSaveDocument(entity)
        onToast("Saved \"${entity.title}\"")
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp).testTag("writer_app")) {
        // Top action bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Document title") },
                modifier = Modifier.weight(1f),
            )
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                TextButton(onClick = { showDocPicker = true }) { Text("Docs (${writerDocs.size})") }
                DropdownMenu(expanded = showDocPicker, onDismissRequest = { showDocPicker = false }) {
                    DropdownMenuItem(
                        text = { Text("+ New Document") },
                        leadingIcon = { Icon(Icons.Rounded.Add, null) },
                        onClick = {
                            showDocPicker = false
                            docId = UUID.randomUUID().toString()
                            title = "Untitled Document ${writerDocs.size + 1}"
                            model = WriterDocModel()
                        },
                    )
                    writerDocs.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(d.title) },
                            onClick = {
                                showDocPicker = false
                                docId = d.id
                                title = d.title
                                model = decodeWriterModel(d.contentJson)
                            },
                        )
                    }
                }
            }
            IconButton(onClick = { persist() }) { Icon(Icons.Rounded.Save, "Save document") }
            IconButton(onClick = { showFindDialog = true }) { Icon(Icons.Rounded.FindReplace, "Find & replace") }
            IconButton(onClick = { exportHtml.launch("${title.replace(" ", "_")}.html") }) {
                Icon(Icons.Rounded.FileDownload, "Export HTML")
            }
            IconButton(onClick = { printWriterHtml(context, title, buildWriterHtml(title, model), onToast) }) {
                Icon(Icons.Rounded.Print, "Print document")
            }
        }

        Spacer(Modifier.height(6.dp))
        // Formatting toolbar
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(0 to "Body", 1 to "H1", 2 to "H2").forEach { (lvl, lbl) ->
                FilterChip(
                    selected = model.headingLevel == lvl,
                    onClick = { model = model.copy(headingLevel = lvl) },
                    label = { Text(lbl) },
                )
            }
            IconButton(onClick = { model = model.copy(isBold = !model.isBold) }) {
                Icon(Icons.Rounded.FormatBold, "Bold", tint = if (model.isBold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = { model = model.copy(isItalic = !model.isItalic) }) {
                Icon(Icons.Rounded.FormatItalic, "Italic", tint = if (model.isItalic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = { model = model.copy(isUnderline = !model.isUnderline) }) {
                Icon(Icons.Rounded.FormatUnderlined, "Underline", tint = if (model.isUnderline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = { model = model.copy(align = "LEFT") }) {
                Icon(Icons.AutoMirrored.Rounded.FormatAlignLeft, "Align left", tint = if (model.align == "LEFT") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = { model = model.copy(align = "CENTER") }) {
                Icon(Icons.Rounded.FormatAlignCenter, "Align center", tint = if (model.align == "CENTER") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = { model = model.copy(align = "RIGHT") }) {
                Icon(Icons.AutoMirrored.Rounded.FormatAlignRight, "Align right", tint = if (model.align == "RIGHT") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = { model = model.copy(body = if (model.body.isEmpty() || model.body.endsWith("\n")) model.body + "• " else model.body + "\n• ") }) {
                Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, "Insert bullet item")
            }
            IconButton(onClick = {
                val nextNum = model.body.lines().count { it.trim().matches(Regex("^\\d+\\..*")) } + 1
                model = model.copy(body = if (model.body.isEmpty() || model.body.endsWith("\n")) model.body + "$nextNum. " else model.body + "\n$nextNum. ")
            }) {
                Icon(Icons.Rounded.FormatListNumbered, "Insert numbered item")
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        // Document canvas
        val textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontSize = when (model.headingLevel) { 1 -> 24.sp; 2 -> 19.sp; else -> 15.sp },
            fontWeight = if (model.isBold || model.headingLevel > 0) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (model.isItalic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = if (model.isUnderline) TextDecoration.Underline else TextDecoration.None,
            textAlign = when (model.align) { "CENTER" -> TextAlign.Center; "RIGHT" -> TextAlign.End; else -> TextAlign.Start },
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = model.body,
                onValueChange = { model = model.copy(body = it) },
                placeholder = { Text("Start writing your document… Supports English, বাংলা & Banglish.") },
                textStyle = textStyle,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$wordCount words • ${model.body.length} chars", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Format: Local HTML / TXT / Print PDF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showFindDialog) {
        AlertDialog(
            onDismissRequest = { showFindDialog = false },
            title = { Text("Find & Replace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = findText, onValueChange = { findText = it }, label = { Text("Find") }, singleLine = true)
                    OutlinedTextField(value = replaceText, onValueChange = { replaceText = it }, label = { Text("Replace with") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (findText.isNotEmpty()) {
                        model = model.copy(body = model.body.replace(findText, replaceText))
                        onToast("Replaced occurrences of \"$findText\"")
                    }
                    showFindDialog = false
                }) { Text("Replace All") }
            },
            dismissButton = { TextButton(onClick = { showFindDialog = false }) { Text("Cancel") } },
        )
    }
}

private fun escapeHtml(raw: String): String =
    raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

private fun buildWriterHtml(title: String, m: WriterDocModel): String {
    val align = m.align.lowercase()
    val size = when (m.headingLevel) { 1 -> "26px"; 2 -> "21px"; else -> "15px" }
    val weight = if (m.isBold || m.headingLevel > 0) "bold" else "normal"
    val style = if (m.isItalic) "italic" else "normal"
    val deco = if (m.isUnderline) "underline" else "none"
    val bodyHtml = escapeHtml(m.body).replace("\n", "<br/>")
    return """<!DOCTYPE html><html><head><meta charset="utf-8"><title>${escapeHtml(title)}</title>
<style>body{font-family:sans-serif;margin:28px;color:#111827;} .doc{font-size:$size;font-weight:$weight;font-style:$style;text-decoration:$deco;text-align:$align;line-height:1.55;}</style>
</head><body><h1>${escapeHtml(title)}</h1><div class="doc">$bodyHtml</div></body></html>"""
}

private fun printWriterHtml(context: Context, title: String, html: String, onToast: (String) -> Unit) {
    runCatching {
        val wv = WebView(context)
        wv.settings.javaScriptEnabled = false
        wv.settings.allowFileAccess = false
        wv.settings.allowContentAccess = false
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
            override fun onPageFinished(view: WebView?, url: String?) {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = wv.createPrintDocumentAdapter(title.ifBlank { "LT_Writer_Doc" })
                pm.print(title.ifBlank { "LT_Writer_Doc" }, adapter, PrintAttributes.Builder().build())
            }
        }
        wv.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }.onFailure { onToast("Unable to start Android Print") }
}
