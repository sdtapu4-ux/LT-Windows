package com.example.localserver

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.commonui.QrBitmapHelper
import com.example.database.LocalServerLogEntity
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.LocalAcrylicColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class EmbeddedStaticHttpServer(
    private val rootDir: File,
    private val bindHost: String,
    private val port: Int,
    private val onLog: (level: String, msg: String) -> Unit,
) {
    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val canonicalRoot = rootDir.canonicalFile
    private val maxRequestLineBytes = 4096

    fun start() {
        val bindAddr = InetAddress.getByName(bindHost)
        serverSocket = ServerSocket(port, 16, bindAddr)
        onLog("INFO", "Server started at http://$bindHost:$port serving ${rootDir.name}")
        serverJob = scope.launch {
            while (serverSocket?.isClosed == false) {
                val socket = runCatching { serverSocket?.accept() }.getOrNull() ?: break
                launch {
                    socket.use { client ->
                        runCatching {
                            client.soTimeout = 5000
                            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                            val reqLine = reader.readLine() ?: return@runCatching
                            if (reqLine.length > maxRequestLineBytes) {
                                sendText(client.getOutputStream(), 414, "URI Too Long"); return@runCatching
                            }
                            val parts = reqLine.split(" ")
                            if (parts.size < 2 || parts[0] != "GET") {
                                sendText(client.getOutputStream(), 405, "Method Not Allowed"); return@runCatching
                            }
                            val rawPath = URLDecoder.decode(parts[1].substringBefore("?"), "UTF-8")
                            val relPath = if (rawPath == "/" || rawPath.isBlank()) "index.html" else rawPath.removePrefix("/")
                            // Strict directory traversal defense
                            val target = File(canonicalRoot, relPath).canonicalFile
                            if (!target.path.startsWith(canonicalRoot.path + File.separator) && target.path != canonicalRoot.path) {
                                onLog("ERROR", "Blocked traversal attempt: $rawPath")
                                sendText(client.getOutputStream(), 403, "Forbidden"); return@runCatching
                            }
                            if (!target.exists() || !target.isFile) {
                                onLog("REQUEST", "404 $rawPath")
                                sendText(client.getOutputStream(), 404, "Not Found"); return@runCatching
                            }
                            val mime = guessMime(target.name)
                            val bytes = target.readBytes()
                            val header = "HTTP/1.1 200 OK\r\nContent-Type: $mime\r\nContent-Length: ${bytes.size}\r\nX-Content-Type-Options: nosniff\r\nConnection: close\r\n\r\n"
                            client.getOutputStream().apply {
                                write(header.toByteArray(Charsets.US_ASCII))
                                write(bytes)
                                flush()
                            }
                            onLog("REQUEST", "200 $rawPath (${bytes.size} B)")
                        }.onFailure {
                            onLog("ERROR", "Request error: ${it.localizedMessage ?: "io"}")
                        }
                    }
                }
            }
        }
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverJob?.cancel()
        serverSocket = null
        onLog("INFO", "Server stopped")
    }

    private fun sendText(out: java.io.OutputStream, code: Int, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val header = "HTTP/1.1 $code $body\r\nContent-Type: text/plain\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(header.toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }

    private fun guessMime(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html; charset=utf-8"
        "css" -> "text/css; charset=utf-8"
        "js", "mjs" -> "application/javascript; charset=utf-8"
        "json" -> "application/json; charset=utf-8"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "woff2" -> "font/woff2"
        "txt", "md" -> "text/plain; charset=utf-8"
        else -> "application/octet-stream"
    }
}

@Composable
fun LocalServerApp(
    logs: List<LocalServerLogEntity>,
    configuredPort: Int,
    autoStop: Boolean,
    onSaveConfig: (port: Int, autoStop: Boolean) -> Unit,
    onLog: (level: String, msg: String) -> Unit,
    onClearLogs: () -> Unit,
    onOpenUrlInBrowser: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val projectDir = remember(context) {
        File(LtWorkspaceFiles.documentsDir(context), "LocalWebProject").apply {
            mkdirs()
            val idx = File(this, "index.html")
            if (!idx.exists()) {
                idx.writeText(
                    """<!doctype html><html><head><meta charset="utf-8"><title>LT Local Server</title></head>
<body style="font-family:sans-serif;background:#0f172a;color:#f8fafc;padding:24px;">
<h1>LT Local Server Ready</h1><p>Edit files inside <code>LT_Desktop_Files/Documents/LocalWebProject</code> to preview live.</p>
</body></html>"""
                )
            }
        }
    }

    var portText by remember(configuredPort) { mutableStateOf(configuredPort.toString()) }
    var lanEnabled by remember { mutableStateOf(false) }
    var showLanWarning by remember { mutableStateOf(false) }
    var isRunning by remember { mutableStateOf(false) }
    var activeUrl by remember { mutableStateOf("") }
    var serverInstance by remember { mutableStateOf<EmbeddedStaticHttpServer?>(null) }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    DisposableEffect(Unit) {
        onDispose {
            if (autoStop) serverInstance?.stop()
        }
    }

    fun startServer() {
        val port = portText.toIntOrNull()?.coerceIn(1024, 65535) ?: 8080
        onSaveConfig(port, autoStop)
        val bindHost = if (lanEnabled) "0.0.0.0" else "127.0.0.1"
        val displayIp = if (lanEnabled) getLocalLanIp() ?: "127.0.0.1" else "127.0.0.1"
        runCatching {
            val srv = EmbeddedStaticHttpServer(projectDir, bindHost, port, onLog)
            srv.start()
            serverInstance = srv
            isRunning = true
            activeUrl = "http://$displayIp:$port/"
            onToast("Server running at $activeUrl")
        }.onFailure {
            onLog("ERROR", "Failed to bind port $port: ${it.localizedMessage ?: "error"}")
            onToast("Port $port unavailable")
        }
    }

    fun stopServer() {
        serverInstance?.stop()
        serverInstance = null
        isRunning = false
        activeUrl = ""
        onToast("Local server stopped")
    }

    val qrBmp = remember(activeUrl) { if (activeUrl.isNotBlank()) QrBitmapHelper.generateQrBitmap(activeUrl, 360) else null }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = if (isRunning) FluentSuccess.copy(alpha = 0.14f) else acrylic.panelBackground),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Dns, contentDescription = "Local Server", tint = if (isRunning) FluentSuccess else MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isRunning) "Server Running" else "Server Stopped", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Root: ${projectDir.name} (strict traversal protection)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    OutlinedTextField(value = portText, onValueChange = { portText = it.filter(Char::isDigit).take(5) }, label = { Text("Port (1024-65535)") }, singleLine = true, enabled = !isRunning, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Allow LAN access (opt-in warning)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = lanEnabled, enabled = !isRunning, onCheckedChange = { want -> if (want) showLanWarning = true else lanEnabled = false })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-stop when window closes", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = autoStop, onCheckedChange = { onSaveConfig(portText.toIntOrNull() ?: 8080, it) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isRunning) {
                            Button(onClick = { startServer() }, modifier = Modifier.weight(1f).height(48.dp).testTag("localserver_start_btn"), shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Start server", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Start Server")
                            }
                        } else {
                            Button(onClick = { stopServer() }, colors = ButtonDefaults.buttonColors(containerColor = FluentDanger), modifier = Modifier.weight(1f).height(48.dp).testTag("localserver_stop_btn"), shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop server", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Stop Server")
                            }
                            OutlinedButton(onClick = { onOpenUrlInBrowser(activeUrl) }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(10.dp)) {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = "Open in LT Browser")
                            }
                        }
                    }
                }
            }
        }

        if (isRunning && activeUrl.isNotBlank()) {
            item {
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = acrylic.panelBackground), border = BorderStroke(1.dp, acrylic.panelBorder)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(activeUrl, style = MaterialTheme.typography.titleMedium, color = FluentSuccess, fontWeight = FontWeight.Bold)
                        if (qrBmp != null) {
                            Image(bitmap = qrBmp.asImageBitmap(), contentDescription = "Local Server Preview QR", modifier = Modifier.size(160.dp))
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Request & Error Log (${logs.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (logs.isNotEmpty()) {
                    IconButton(onClick = onClearLogs) { Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear logs", tint = FluentDanger) }
                }
            }
        }
        items(logs.take(40), key = { it.id }) { log ->
            Surface(shape = RoundedCornerShape(10.dp), color = acrylic.panelBackground, border = BorderStroke(1.dp, acrylic.panelBorder), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(timeFmt.format(Date(log.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("[${log.level}] ${log.message}", style = MaterialTheme.typography.bodySmall, color = if (log.level == "ERROR") FluentDanger else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }

    if (showLanWarning) {
        AlertDialog(
            onDismissRequest = { showLanWarning = false },
            icon = { Icon(Icons.Rounded.Warning, contentDescription = "Warning", tint = FluentDanger) },
            title = { Text("Enable Local Network Access?") },
            text = { Text("Devices on the same Wi-Fi network will be able to read files inside LocalWebProject. Private phone storage and databases are strictly blocked. Only enable on trusted networks.") },
            confirmButton = { Button(onClick = { lanEnabled = true; showLanWarning = false }) { Text("I Approve") } },
            dismissButton = { TextButton(onClick = { showLanWarning = false }) { Text("Keep Localhost Only") } },
        )
    }
}

private fun getLocalLanIp(): String? = runCatching {
    NetworkInterface.getNetworkInterfaces().toList()
        .flatMap { it.inetAddresses.toList() }
        .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
        ?.hostAddress
}.getOrNull()
