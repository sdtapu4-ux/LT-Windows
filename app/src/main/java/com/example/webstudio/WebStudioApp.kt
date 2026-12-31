package com.example.webstudio

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.database.StudioProjectEntity
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.io.File
import java.util.UUID

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebStudioApp(
    projects: List<StudioProjectEntity>,
    onUpsertProject: (StudioProjectEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf("HTML") } // HTML, CSS, JS, PREVIEW
    var projectName by remember { mutableStateOf("MyWebApp") }
    var htmlCode by remember {
        mutableStateOf(
            """<div class="card">
  <h1>LT Web Studio</h1>
  <p id="msg">Live offline HTML + CSS + JS preview.</p>
  <button onclick="greet()">Say Hello</button>
</div>"""
        )
    }
    var cssCode by remember {
        mutableStateOf(
            """body { font-family: sans-serif; padding: 20px; background: #0f172a; color: #f8fafc; }
.card { background: #1e293b; padding: 18px; border-radius: 12px; }
button { background: #38bdf8; color: #0f172a; border: none; padding: 10px 16px; border-radius: 8px; font-weight: bold; }"""
        )
    }
    var jsCode by remember {
        mutableStateOf(
            """function greet() {
  document.getElementById('msg').innerText = 'Hello from LT Web Studio!';
  console.log('Button clicked successfully');
}"""
        )
    }
    var mobilePreview by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val consoleLogs = remember { mutableStateListOf<String>() }

    val exportHtml = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(combineWebDoc(htmlCode, cssCode, jsCode).toByteArray(Charsets.UTF_8)) }
                onToast("Exported bundled HTML")
            }
        }
    }
    val importHtml = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                htmlCode = text
                onToast("Imported HTML file")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp).testTag("web_studio_app"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedTextField(value = projectName, onValueChange = { projectName = it }, singleLine = true, label = { Text("Web project") }, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                val safe = projectName.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "webapp" }
                val dir = File(File(LtWorkspaceFiles.rootDir(context), "WebProjects"), safe).apply { mkdirs() }
                File(dir, "index.html").writeText(htmlCode)
                File(dir, "style.css").writeText(cssCode)
                File(dir, "app.js").writeText(jsCode)
                onUpsertProject(StudioProjectEntity(UUID.randomUUID().toString(), "WEB", safe, dir.absolutePath, "WEB"))
                onToast("Saved web project \"$safe\"")
            }) { Icon(Icons.Rounded.Save, "Save web project") }
            IconButton(onClick = { importHtml.launch(arrayOf("text/html", "text/plain")) }) { Icon(Icons.Rounded.FileUpload, "Import HTML") }
            IconButton(onClick = { exportHtml.launch("${projectName.replace(" ", "_")}.html") }) { Icon(Icons.Rounded.FileDownload, "Export HTML") }
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("HTML", "CSS", "JS", "PREVIEW").forEach { tab ->
                FilterChip(selected = activeTab == tab, onClick = { activeTab = tab; if (tab == "PREVIEW") { consoleLogs.clear(); refreshKey++ } }, label = { Text(tab) })
            }
            if (activeTab == "PREVIEW") {
                IconButton(onClick = { mobilePreview = !mobilePreview }) {
                    Icon(if (mobilePreview) Icons.Rounded.PhoneAndroid else Icons.Rounded.DesktopWindows, "Toggle responsive preview")
                }
                IconButton(onClick = { consoleLogs.clear(); refreshKey++ }) {
                    Icon(Icons.Rounded.Refresh, "Refresh preview")
                }
            }
        }

        if (activeTab == "PREVIEW") {
            val combined = remember(htmlCode, cssCode, jsCode, refreshKey) { combineWebDoc(htmlCode, cssCode, jsCode) }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = if (mobilePreview) Modifier.width(340.dp).fillMaxSize() else Modifier.fillMaxSize(),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.domStorageEnabled = false
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                                }
                                webChromeClient = object : WebChromeClient() {
                                    override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                                        consoleLogs.add("[${msg.messageLevel()}] ${msg.message()} (L${msg.lineNumber()})")
                                        return true
                                    }
                                }
                            }
                        },
                        update = { wv -> wv.loadDataWithBaseURL(null, combined, "text/html", "UTF-8", null) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            // Console output bar
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0F172A),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().height(92.dp),
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
                    Text("Console (${consoleLogs.size})", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                    if (consoleLogs.isEmpty()) {
                        Text("No console output yet. Tap buttons in preview or use console.log().", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = Color(0xFF94A3B8))
                    } else {
                        consoleLogs.forEach { line ->
                            Text(line, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = if (line.contains("ERROR")) Color(0xFFFCA5A5) else Color(0xFFE2E8F0))
                        }
                    }
                }
            }
        } else {
            val value = when (activeTab) { "CSS" -> cssCode; "JS" -> jsCode; else -> htmlCode }
            OutlinedTextField(
                value = value,
                onValueChange = { when (activeTab) { "CSS" -> cssCode = it; "JS" -> jsCode = it; else -> htmlCode = it } },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                label = { Text("$activeTab Source (Sandboxed preview — no native bridge)") },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

private fun combineWebDoc(html: String, css: String, js: String): String = """<!DOCTYPE html>
<html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<style>$css</style></head><body>$html
<script>try{$js}catch(e){console.error(e.message);}</script></body></html>"""
