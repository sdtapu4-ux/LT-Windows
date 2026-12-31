package com.example.nearbyshare

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard
import com.example.database.NearbyTransferEntity
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val NSD_SERVICE_TYPE = "_ltwin11._tcp."
private const val PROTOCOL_MAGIC = 0x4C545731 // "LTW1"
private const val CHUNK_BYTES = 32 * 1024

private data class DiscoveredPeer(
    val serviceName: String,
    val host: String,
    val port: Int,
)

private data class IncomingOffer(
    val peerName: String,
    val fileName: String,
    val sizeBytes: Long,
    val decision: CompletableDeferred<Boolean>,
)

@Composable
fun NearbyShareApp(
    transfers: List<NearbyTransferEntity>,
    onLogTransfer: (direction: String, fileName: String, peerName: String, sizeBytes: Long, status: String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nsdManager = remember(context) { context.getSystemService(Context.NSD_SERVICE) as? NsdManager }

    val deviceLabel = remember {
        val raw = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "LT Android" }
        raw.take(24)
    }
    var pairingCode by remember { mutableStateOf(generatePairingCode()) }
    var manualHostPort by remember { mutableStateOf("") }
    var manualCode by remember { mutableStateOf("") }
    var receiveEnabled by remember { mutableStateOf(true) }
    var listenPort by remember { mutableIntStateOf(0) }
    val localIp = remember { findLocalWifiIpv4() ?: "Unavailable" }

    val peers = remember { mutableStateListOf<DiscoveredPeer>() }
    var selectedPeer by remember { mutableStateOf<DiscoveredPeer?>(null) }
    var incomingOffer by remember { mutableStateOf<IncomingOffer?>(null) }
    var transferLabel by remember { mutableStateOf<String?>(null) }
    var transferProgress by remember { mutableFloatStateOf(0f) }
    val cancelFlag = remember { AtomicBoolean(false) }

    val qrBitmap = remember(localIp, listenPort, pairingCode) {
        if (localIp != "Unavailable" && listenPort > 0) {
            generateQrBitmap("ltwin11://$localIp:$listenPort?pin=$pairingCode", 220)
        } else null
    }

    // Background TCP Server + NSD registration/discovery while window is open
    DisposableEffect(receiveEnabled, pairingCode) {
        var serverSocket: ServerSocket? = null
        var regListener: NsdManager.RegistrationListener? = null
        var discListener: NsdManager.DiscoveryListener? = null
        val active = AtomicBoolean(true)

        if (receiveEnabled && nsdManager != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val ss = ServerSocket(0)
                    serverSocket = ss
                    val port = ss.localPort
                    withContext(Dispatchers.Main) { listenPort = port }

                    val serviceInfo = NsdServiceInfo().apply {
                        serviceName = "LT-${deviceLabel.replace(" ", "_")}-${port}"
                        serviceType = NSD_SERVICE_TYPE
                        setPort(port)
                    }
                    val rl = object : NsdManager.RegistrationListener {
                        override fun onServiceRegistered(info: NsdServiceInfo) {}
                        override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceUnregistered(info: NsdServiceInfo) {}
                        override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                    }
                    regListener = rl
                    runCatching { nsdManager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, rl) }

                    val dl = object : NsdManager.DiscoveryListener {
                        override fun onDiscoveryStarted(regType: String) {}
                        override fun onServiceFound(info: NsdServiceInfo) {
                            if (info.serviceType != NSD_SERVICE_TYPE) return
                            if (info.serviceName.endsWith("-$port") && info.serviceName.contains(deviceLabel.replace(" ", "_"))) return
                            runCatching {
                                @Suppress("DEPRECATION")
                                nsdManager.resolveService(info, object : NsdManager.ResolveListener {
                                    override fun onResolveFailed(si: NsdServiceInfo, errorCode: Int) {}
                                    override fun onServiceResolved(si: NsdServiceInfo) {
                                        val host = si.host?.hostAddress ?: return
                                        if (host == localIp && si.port == port) return
                                        val peer = DiscoveredPeer(si.serviceName, host, si.port)
                                        scope.launch(Dispatchers.Main) {
                                            if (peers.none { it.host == peer.host && it.port == peer.port }) {
                                                peers.add(peer)
                                            }
                                        }
                                    }
                                })
                            }
                        }

                        override fun onServiceLost(info: NsdServiceInfo) {
                            scope.launch(Dispatchers.Main) { peers.removeAll { it.serviceName == info.serviceName } }
                        }

                        override fun onDiscoveryStopped(serviceType: String) {}
                        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                    }
                    discListener = dl
                    runCatching { nsdManager.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, dl) }

                    while (active.get() && !ss.isClosed) {
                        val client = runCatching { ss.accept() }.getOrNull() ?: break
                        launch(Dispatchers.IO) {
                            handleIncomingSocket(
                                context = context,
                                socket = client,
                                pairingCode = pairingCode,
                                cancelFlag = cancelFlag,
                                onOffer = { offer ->
                                    withContext(Dispatchers.Main) { incomingOffer = offer }
                                    val accepted = offer.decision.await()
                                    withContext(Dispatchers.Main) { incomingOffer = null }
                                    accepted
                                },
                                onProgress = { label, frac ->
                                    withContext(Dispatchers.Main) {
                                        transferLabel = label
                                        transferProgress = frac
                                    }
                                },
                                onComplete = { fileName, peerName, sizeBytes, status ->
                                    withContext(Dispatchers.Main) {
                                        transferLabel = null
                                        transferProgress = 0f
                                        onLogTransfer("RECEIVE", fileName, peerName, sizeBytes, status)
                                        onToast(
                                            if (status == "Completed") "Saved $fileName to Downloads"
                                            else "Transfer $status"
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        onDispose {
            active.set(false)
            runCatching { serverSocket?.close() }
            regListener?.let { runCatching { nsdManager?.unregisterService(it) } }
            discListener?.let { runCatching { nsdManager?.stopServiceDiscovery(it) } }
        }
    }

    val sendFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val peer = selectedPeer ?: parseManualPeer(manualHostPort)
        if (uri == null) return@rememberLauncherForActivityResult
        if (peer == null) {
            onToast("Select a nearby device or enter IP:Port")
            return@rememberLauncherForActivityResult
        }
        val codeToUse = manualCode.trim().ifBlank { pairingCode }
        cancelFlag.set(false)
        scope.launch(Dispatchers.IO) {
            sendFileToPeer(
                context = context,
                uri = uri,
                peer = peer,
                senderName = deviceLabel,
                pairingCode = codeToUse,
                cancelFlag = cancelFlag,
                onProgress = { label, frac ->
                    withContext(Dispatchers.Main) {
                        transferLabel = label
                        transferProgress = frac
                    }
                },
                onComplete = { fileName, sizeBytes, status ->
                    withContext(Dispatchers.Main) {
                        transferLabel = null
                        transferProgress = 0f
                        onLogTransfer("SEND", fileName, peer.serviceName, sizeBytes, status)
                        onToast("Send $fileName: $status")
                    }
                },
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("nearby_share_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Local Wi-Fi Sharing (Zero Cloud)") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Discoverable & Receive Files", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Both devices must run LT Nearby Share on the same Wi-Fi or hotspot. Encrypted with AES-256-GCM.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = receiveEnabled, onCheckedChange = { receiveEnabled = it })
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (qrBitmap != null) {
                        Surface(shape = RoundedCornerShape(10.dp), color = Color.White, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Nearby Share pairing QR code",
                                modifier = Modifier.size(104.dp).padding(6.dp),
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(104.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(36.dp))
                                Text("Waiting", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(deviceLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Address: $localIp:${if (listenPort > 0) listenPort else "..."}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "PIN: $pairingCode",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(onClick = { pairingCode = generatePairingCode() }) {
                                Icon(Icons.Rounded.Refresh, "Regenerate pairing PIN", modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            "No location or Bluetooth permissions needed.",
                            style = MaterialTheme.typography.labelSmall,
                            color = FluentSuccess,
                        )
                    }
                }
            }
        }

        if (transferLabel != null) {
            item {
                SettingsSectionCard(title = "Active Transfer") {
                    Text(transferLabel.orEmpty(), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { transferProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${(transferProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { cancelFlag.set(true) }) {
                            Icon(Icons.Rounded.Cancel, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cancel")
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Nearby Devices (${peers.size})") {
                if (peers.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WifiTethering, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Scanning same Wi-Fi network… or connect manually using IP:Port below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        peers.forEach { peer ->
                            val isSel = selectedPeer?.host == peer.host && selectedPeer?.port == peer.port
                            Surface(
                                onClick = { selectedPeer = peer },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Devices, null)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(peer.serviceName, style = MaterialTheme.typography.bodyMedium)
                                        Text("${peer.host}:${peer.port}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                                    }
                                    if (isSel) Text("Selected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = manualHostPort,
                    onValueChange = { manualHostPort = it },
                    label = { Text("Manual IP:Port (optional)") },
                    placeholder = { Text("e.g. 192.168.1.25:45210") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it.take(8) },
                    label = { Text("Receiver Pairing PIN") },
                    placeholder = { Text("Enter 6-digit PIN from receiver") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { sendFilePicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f).testTag("nearby_send_button"),
                    ) {
                        Icon(Icons.Rounded.Send, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose & Send File")
                    }
                    OutlinedButton(onClick = { peers.clear(); onToast("Refreshing nearby list…") }) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        item {
            Text("Transfer History (${transfers.size})", style = MaterialTheme.typography.titleSmall)
        }
        if (transfers.isEmpty()) {
            item {
                Text(
                    "Approved incoming files are saved in LT_Desktop_Files/Downloads/.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(transfers, key = { it.id }) { t ->
                val dateStr = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(t.timestampMillis))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${t.direction}: ${t.fileName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("${t.peerName} • ${LtWorkspaceFiles.formatBytes(t.sizeBytes)} • $dateStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(t.status, style = MaterialTheme.typography.labelSmall, color = if (t.status == "Completed") FluentSuccess else MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    val offer = incomingOffer
    if (offer != null) {
        AlertDialog(
            onDismissRequest = { offer.decision.complete(false) },
            title = { Text("Incoming Nearby File") },
            text = {
                Text("Accept \"${offer.fileName}\" (${LtWorkspaceFiles.formatBytes(offer.sizeBytes)}) from ${offer.peerName}?\n\nSaved to LT_Desktop_Files/Downloads/.")
            },
            confirmButton = {
                Button(onClick = { offer.decision.complete(true) }) { Text("Accept") }
            },
            dismissButton = {
                TextButton(onClick = { offer.decision.complete(false) }) { Text("Decline") }
            },
        )
    }
}

private suspend fun handleIncomingSocket(
    context: Context,
    socket: Socket,
    pairingCode: String,
    cancelFlag: AtomicBoolean,
    onOffer: suspend (IncomingOffer) -> Boolean,
    onProgress: suspend (String, Float) -> Unit,
    onComplete: suspend (String, String, Long, String) -> Unit,
) {
    var safeName = "unknown"
    var peerName = "Peer"
    var expectedSize = 0L
    try {
        socket.use { sock ->
            sock.soTimeout = 30_000
            val input = DataInputStream(BufferedInputStream(sock.getInputStream()))
            val output = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))

            val magic = input.readInt()
            if (magic != PROTOCOL_MAGIC) return
            peerName = input.readUTF().take(48)
            val rawFileName = input.readUTF()
            safeName = sanitizeFileName(rawFileName)
            expectedSize = input.readLong().coerceAtLeast(0L)
            val salt = ByteArray(16).also { input.readFully(it) }
            val iv = ByteArray(12).also { input.readFully(it) }

            val accepted = onOffer(IncomingOffer(peerName, safeName, expectedSize, CompletableDeferred()))
            if (!accepted) {
                output.writeByte(0); output.flush()
                onComplete(safeName, peerName, expectedSize, "Declined")
                return
            }
            output.writeByte(1); output.flush()

            val key = deriveAesKey(pairingCode, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            }
            val downloadsDir = File(LtWorkspaceFiles.rootDir(context), "Downloads").apply { mkdirs() }
            val outFile = uniqueTargetFile(downloadsDir, safeName)

            var receivedPlain = 0L
            outFile.outputStream().buffered().use { fos ->
                while (true) {
                    if (cancelFlag.get()) {
                        outFile.delete()
                        onComplete(safeName, peerName, expectedSize, "Cancelled")
                        return
                    }
                    val frameLen = input.readInt()
                    if (frameLen <= 0) break
                    val enc = ByteArray(frameLen)
                    input.readFully(enc)
                    val dec = cipher.update(enc)
                    if (dec != null && dec.isNotEmpty()) {
                        fos.write(dec)
                        receivedPlain += dec.size
                        val frac = if (expectedSize > 0) receivedPlain.toFloat() / expectedSize else 0f
                        onProgress("Receiving $safeName…", frac)
                    }
                }
                val finalBytes = cipher.doFinal()
                if (finalBytes != null && finalBytes.isNotEmpty()) fos.write(finalBytes)
            }
            onComplete(outFile.name, peerName, outFile.length(), "Completed")
        }
    } catch (_: Exception) {
        onComplete(safeName, peerName, expectedSize, "Failed (check PIN)")
    }
}

private suspend fun sendFileToPeer(
    context: Context,
    uri: Uri,
    peer: DiscoveredPeer,
    senderName: String,
    pairingCode: String,
    cancelFlag: AtomicBoolean,
    onProgress: suspend (String, Float) -> Unit,
    onComplete: suspend (String, Long, String) -> Unit,
) {
    var fileName = "file"
    var sizeBytes = 0L
    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                fileName = sanitizeFileName(c.getString(0) ?: "file")
                sizeBytes = c.getLong(1).coerceAtLeast(0L)
            }
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(pairingCode, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        }

        Socket(peer.host, peer.port).use { sock ->
            sock.soTimeout = 30_000
            val output = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
            val input = DataInputStream(BufferedInputStream(sock.getInputStream()))
            output.writeInt(PROTOCOL_MAGIC)
            output.writeUTF(senderName)
            output.writeUTF(fileName)
            output.writeLong(sizeBytes)
            output.write(salt)
            output.write(iv)
            output.flush()

            onProgress("Waiting for ${peer.serviceName} to accept…", 0f)
            val consent = input.readByte().toInt()
            if (consent != 1) {
                onComplete(fileName, sizeBytes, "Declined")
                return
            }

            var sent = 0L
            val buf = ByteArray(CHUNK_BYTES)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                while (true) {
                    if (cancelFlag.get()) {
                        onComplete(fileName, sizeBytes, "Cancelled")
                        return
                    }
                    val read = stream.read(buf)
                    if (read <= 0) break
                    val enc = cipher.update(buf, 0, read)
                    if (enc != null && enc.isNotEmpty()) {
                        output.writeInt(enc.size)
                        output.write(enc)
                    }
                    sent += read
                    val frac = if (sizeBytes > 0) sent.toFloat() / sizeBytes else 0f
                    onProgress("Sending $fileName…", frac)
                }
            }
            val finalEnc = cipher.doFinal()
            if (finalEnc != null && finalEnc.isNotEmpty()) {
                output.writeInt(finalEnc.size)
                output.write(finalEnc)
            }
            output.writeInt(0)
            output.flush()
            onComplete(fileName, sent, "Completed")
        }
    } catch (_: Exception) {
        onComplete(fileName, sizeBytes, "Failed")
    }
}

private fun deriveAesKey(pairingCode: String, salt: ByteArray): SecretKeySpec {
    val md = MessageDigest.getInstance("SHA-256")
    md.update(salt)
    md.update(pairingCode.toByteArray(Charsets.UTF_8))
    return SecretKeySpec(md.digest(), "AES")
}

private fun sanitizeFileName(raw: String): String =
    raw.substringAfterLast('/').substringAfterLast('\\')
        .replace(Regex("[^A-Za-z0-9._ -]"), "_")
        .trim()
        .ifBlank { "received_file" }
        .take(96)

private fun uniqueTargetFile(dir: File, name: String): File {
    var candidate = File(dir, name)
    if (!candidate.exists()) return candidate
    val dot = name.lastIndexOf('.')
    val base = if (dot > 0) name.substring(0, dot) else name
    val ext = if (dot > 0) name.substring(dot) else ""
    var i = 1
    while (candidate.exists()) {
        candidate = File(dir, "${base}_($i)$ext")
        i++
    }
    return candidate
}

private fun generatePairingCode(): String =
    "%06d".format(SecureRandom().nextInt(1_000_000))

private fun parseManualPeer(raw: String): DiscoveredPeer? {
    val clean = raw.trim()
    val colon = clean.lastIndexOf(':')
    if (colon <= 0) return null
    val host = clean.substring(0, colon).trim()
    val port = clean.substring(colon + 1).trim().toIntOrNull() ?: return null
    return if (host.isNotEmpty() && port in 1..65535) DiscoveredPeer(host, host, port) else null
}

private fun findLocalWifiIpv4(): String? = runCatching {
    val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
    while (ifaces.hasMoreElements()) {
        val ni = ifaces.nextElement()
        if (!ni.isUp || ni.isLoopback) continue
        val addrs = ni.inetAddresses
        while (addrs.hasMoreElements()) {
            val addr = addrs.nextElement()
            if (addr is Inet4Address && !addr.isLoopbackAddress) {
                return addr.hostAddress
            }
        }
    }
    null
}.getOrNull()

private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    bmp
}.getOrNull()
