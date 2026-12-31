package com.example.communication

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.CallLog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.commonui.QrBitmapHelper
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.MeetingEntity
import com.example.ui.theme.FluentDanger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun LtMeetingTab(
    meetings: List<MeetingEntity>,
    onUpsertMeeting: (MeetingEntity) -> Unit,
    onDeleteMeeting: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
            Text(
                "Honest notice: LT Meeting schedules agendas, notes & links and opens supported external meeting apps — it does not host fake video calls.",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(8.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Button(onClick = { showAdd = true }) {
            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Schedule Meeting")
        }
        Spacer(Modifier.height(8.dp))
        if (meetings.isEmpty()) {
            Text("No meetings scheduled yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(meetings, key = { it.id }) { m ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${m.dateIso} • ${m.timeLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Meeting", "${m.title}\n${m.dateIso} ${m.timeLabel}\n${m.agenda}\n${m.meetingUrl}"))
                                    onToast("Copied meeting details")
                                }) { Icon(Icons.Rounded.ContentCopy, "Copy", modifier = Modifier.size(18.dp)) }
                                if (m.meetingUrl.startsWith("http")) {
                                    IconButton(onClick = { onOpenUrl(m.meetingUrl) }) {
                                        Icon(Icons.Rounded.OpenInNew, "Open link", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { onDeleteMeeting(m.id) }) {
                                    Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (m.agenda.isNotBlank()) Text("Agenda: ${m.agenda}", style = MaterialTheme.typography.bodySmall)
                            if (m.notes.isNotBlank()) Text("Notes: ${m.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
        var time by remember { mutableStateOf("10:00 AM") }
        var agenda by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New Meeting") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(date, { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(time, { time = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(agenda, { agenda = it }, label = { Text("Agenda") })
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") })
                    OutlinedTextField(url, { url = it }, label = { Text("External Link (https://...)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onUpsertMeeting(MeetingEntity(UUID.randomUUID().toString(), title.trim(), date.trim(), time.trim(), agenda.trim(), notes.trim(), url.trim()))
                        showAdd = false
                        onToast("Meeting saved")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun LtQrConnectTab(
    onOpenScanner: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var qrType by remember { mutableStateOf("TEXT") }
    var primary by remember { mutableStateOf("") }
    var secondary by remember { mutableStateOf("") }
    val payload = remember(qrType, primary, secondary) {
        when (qrType) {
            "WIFI" -> "WIFI:T:WPA;S:${primary.trim()};P:${secondary.trim()};;"
            "URL" -> if (primary.isBlank() || primary.startsWith("http")) primary.trim() else "https://${primary.trim()}"
            "CONTACT" -> "BEGIN:VCARD\nVERSION:3.0\nFN:${primary.trim()}\nTEL:${secondary.trim()}\nEND:VCARD"
            else -> primary.trim()
        }
    }
    val bmp = remember(payload) { if (payload.isNotBlank()) QrBitmapHelper.generateQrBitmap(payload, 420) else null }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("TEXT", "URL", "WIFI", "CONTACT").forEach { t ->
                    FilterChip(selected = qrType == t, onClick = { qrType = t }, label = { Text(t, style = MaterialTheme.typography.labelSmall) })
                }
            }
        }
        item {
            OutlinedTextField(
                value = primary,
                onValueChange = { primary = it },
                label = {
                    Text(when (qrType) { "WIFI" -> "Wi-Fi Network (SSID)"; "URL" -> "Website URL"; "CONTACT" -> "Contact Name"; else -> "Text" })
                },
                singleLine = qrType != "TEXT",
                modifier = Modifier.fillMaxWidth(),
            )
            if (qrType == "WIFI" || qrType == "CONTACT") {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = secondary,
                    onValueChange = { secondary = it },
                    label = { Text(if (qrType == "WIFI") "Wi-Fi Password" else "Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenScanner) {
                    Icon(Icons.Rounded.QrCodeScanner, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan with CameraX")
                }
                if (bmp != null) {
                    OutlinedButton(onClick = {
                        val file = MediaUtils.saveBitmapToGalleryOrApp(context, bmp, "LT_QR_${System.currentTimeMillis()}.png", "QR", android.graphics.Bitmap.CompressFormat.PNG, 100)
                        if (file != null) LtPermissionManager.shareFile(context, file, "image/png", "Share QR Code")
                        else onToast("Could not export QR image")
                    }) {
                        Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share QR")
                    }
                }
            }
        }
        if (bmp != null) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "Generated QR code", modifier = Modifier.size(200.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(payload, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (qrType == "URL" && payload.startsWith("http")) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = { onOpenUrl(payload) }) { Text("Preview & Open Link") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LtMessageCenterTab(onToast: (String) -> Unit) {
    val context = LocalContext.current
    val enabled = LtPermissionManager.isNotificationListenerEnabled(context)
    val notifs by LtNotificationListenerService.notifications.collectAsStateWithLifecycle()
    var filterPkg by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    if (enabled) "Notification Access Active" else "Notification Access Not Enabled",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "LT Message Center only reads notifications after you explicitly grant Android Notification Access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = {
                    LtPermissionManager.openNotificationListenerSettings(context)
                    onToast("Toggle LT Message Center in System Notification Access")
                }) { Text(if (enabled) "Manage Access" else "Open Notification Access Settings") }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(filterPkg, { filterPkg = it }, label = { Text("Filter by app or text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        val shown = notifs.filter { filterPkg.isBlank() || it.packageName.contains(filterPkg, true) || it.title.contains(filterPkg, true) || it.text.contains(filterPkg, true) }
        if (shown.isEmpty()) {
            Text(if (enabled) "No active notifications." else "Enable Notification Access to view messages here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(shown, key = { it.key }) { n ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text(n.title.ifBlank { n.packageName }, style = MaterialTheme.typography.titleSmall)
                            if (n.text.isNotBlank()) Text(n.text, style = MaterialTheme.typography.bodySmall)
                            Text(n.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LtCallHistoryTab(onToast: (String) -> Unit) {
    val context = LocalContext.current
    var hasPerm by remember { mutableStateOf(LtPermissionManager.isGranted(context, Manifest.permission.READ_CALL_LOG)) }
    var calls by remember { mutableStateOf<List<Triple<String, String, String>>>(emptyList()) }
    var search by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        hasPerm = ok
        if (ok) {
            calls = readCallLog(context)
            onToast("Loaded ${calls.size} call log entries")
        } else onToast("Call log permission denied")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Call History (Permission-Gated)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Android restricts call-log access to user-authorized permissions. Nothing is read until you allow it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (hasPerm) {
                            calls = readCallLog(context)
                            onToast("Refreshed call log")
                        } else launcher.launch(Manifest.permission.READ_CALL_LOG)
                    }) { Text(if (hasPerm) "Refresh Call Log" else "Allow READ_CALL_LOG") }
                    if (!hasPerm) {
                        OutlinedButton(onClick = { LtPermissionManager.openAppSettings(context) }) { Text("App Settings") }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (calls.isNotEmpty()) {
            OutlinedTextField(search, { search = it }, label = { Text("Search number or name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            val filtered = calls.filter { search.isBlank() || it.first.contains(search, true) || it.second.contains(search, true) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered) { (label, typeLabel, dateLabel) ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleSmall)
                                Text("$typeLabel • $dateLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun readCallLog(context: Context): List<Triple<String, String, String>> = runCatching {
    val out = mutableListOf<Triple<String, String, String>>()
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    context.contentResolver.query(
        CallLog.Calls.CONTENT_URI,
        arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION),
        null,
        null,
        "${CallLog.Calls.DATE} DESC",
    )?.use { c ->
        var count = 0
        while (c.moveToNext() && count < 50) {
            val name = c.getString(0)?.takeIf { it.isNotBlank() } ?: c.getString(1) ?: "Unknown"
            val type = when (c.getInt(2)) {
                CallLog.Calls.INCOMING_TYPE -> "Incoming"
                CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
                CallLog.Calls.MISSED_TYPE -> "Missed"
                else -> "Other"
            }
            val date = fmt.format(Date(c.getLong(3)))
            val dur = c.getInt(4)
            out.add(Triple(name, "$type (${dur}s)", date))
            count++
        }
    }
    out
}.getOrDefault(emptyList())
