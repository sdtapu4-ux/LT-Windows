package com.example.communication

import android.Manifest
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.LocalContactEntity
import com.example.database.MailAccountEntity
import com.example.database.MailMessageEntity
import com.example.database.MeetingEntity
import com.example.datastore.CalendarEventItem
import com.example.security.VaultCrypto
import com.example.ui.theme.FluentDanger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class CommTab(val label: String) {
    MAIL("Mail"),
    CONTACTS("Contacts"),
    CALENDAR("Calendar Pro"),
    MEETING("Meetings"),
    QR("QR Connect"),
    MESSAGES("Messages"),
    CALLS("Calls"),
}

@Composable
fun CommunicationSuiteApp(
    mailAccounts: List<MailAccountEntity>,
    mailMessages: List<MailMessageEntity>,
    localContacts: List<LocalContactEntity>,
    calendarEvents: List<CalendarEventItem>,
    meetings: List<MeetingEntity>,
    onUpsertMailAccount: (MailAccountEntity) -> Unit,
    onDeleteMailAccount: (String) -> Unit,
    onUpsertMailMessage: (MailMessageEntity) -> Unit,
    onUpsertMailMessages: (List<MailMessageEntity>) -> Unit,
    onDeleteMailMessage: (String) -> Unit,
    onUpsertContact: (LocalContactEntity) -> Unit,
    onDeleteContact: (String) -> Unit,
    onAddCalendarEvent: (String, String) -> Unit,
    onDeleteCalendarEvent: (String) -> Unit,
    onUpsertMeeting: (MeetingEntity) -> Unit,
    onDeleteMeeting: (String) -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenUrlInBrowser: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var activeTab by remember { mutableStateOf(CommTab.MAIL) }
    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text("LT Communication Suite", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "Local-first mail, contacts, calendar, meetings, QR connect, message center & call log.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CommTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        when (activeTab) {
            CommTab.MAIL -> LtMailTab(
                accounts = mailAccounts,
                messages = mailMessages,
                onUpsertAccount = onUpsertMailAccount,
                onDeleteAccount = onDeleteMailAccount,
                onUpsertMessage = onUpsertMailMessage,
                onUpsertMessages = onUpsertMailMessages,
                onDeleteMessage = onDeleteMailMessage,
                onToast = onToast,
            )
            CommTab.CONTACTS -> LtContactsTab(
                localContacts = localContacts,
                onUpsertContact = onUpsertContact,
                onDeleteContact = onDeleteContact,
                onToast = onToast,
            )
            CommTab.CALENDAR -> LtCalendarProTab(
                events = calendarEvents,
                onAddEvent = onAddCalendarEvent,
                onDeleteEvent = onDeleteCalendarEvent,
                onToast = onToast,
            )
            CommTab.MEETING -> LtMeetingTab(
                meetings = meetings,
                onUpsertMeeting = onUpsertMeeting,
                onDeleteMeeting = onDeleteMeeting,
                onOpenUrl = onOpenUrlInBrowser,
                onToast = onToast,
            )
            CommTab.QR -> LtQrConnectTab(
                onOpenScanner = onOpenQrScanner,
                onOpenUrl = onOpenUrlInBrowser,
                onToast = onToast,
            )
            CommTab.MESSAGES -> LtMessageCenterTab(onToast = onToast)
            CommTab.CALLS -> LtCallHistoryTab(onToast = onToast)
        }
    }
}

@Composable
private fun LtMailTab(
    accounts: List<MailAccountEntity>,
    messages: List<MailMessageEntity>,
    onUpsertAccount: (MailAccountEntity) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onUpsertMessage: (MailMessageEntity) -> Unit,
    onUpsertMessages: (List<MailMessageEntity>) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var folder by remember { mutableStateOf("INBOX") }
    var search by remember { mutableStateOf("") }
    var selectedAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showComposeDialog by remember { mutableStateOf(false) }
    var draftTo by remember { mutableStateOf("") }
    var draftCc by remember { mutableStateOf("") }
    var draftSubject by remember { mutableStateOf("") }
    var draftBody by remember { mutableStateOf("") }
    var draftAttachments by remember { mutableStateOf<List<String>>(emptyList()) }
    var isSyncing by remember { mutableStateOf(false) }
    var viewingMessage by remember { mutableStateOf<MailMessageEntity?>(null) }

    val attachPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = MediaUtils.queryDisplayName(context, uri)
            draftAttachments = draftAttachments + name
            onToast("Attached $name")
        }
    }

    val filtered = remember(messages, folder, search, selectedAccountId) {
        messages.filter { msg ->
            msg.folder == folder &&
                (selectedAccountId.isBlank() || msg.accountId == selectedAccountId) &&
                (search.isBlank() || msg.subject.contains(search, true) || msg.fromAddress.contains(search, true) || msg.body.contains(search, true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
            Text(
                "Uses standard IMAPS/SMTPS with AndroidKeyStore AES-256-GCM password encryption. Gmail/Outlook require app passwords; no automatic OAuth access is claimed.",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(8.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { showAccountDialog = true }) {
                Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (accounts.isEmpty()) "Setup Account" else "Account", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = {
                draftTo = ""; draftCc = ""; draftSubject = ""; draftBody = ""; draftAttachments = emptyList()
                showComposeDialog = true
            }) {
                Icon(Icons.Rounded.Email, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Compose", style = MaterialTheme.typography.labelSmall)
            }
            val activeAcc = accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.firstOrNull()
            OutlinedButton(
                enabled = activeAcc != null && !isSyncing,
                onClick = {
                    val acc = activeAcc ?: return@OutlinedButton
                    isSyncing = true
                    scope.launch {
                        val pwd = runCatching { VaultCrypto.decryptString(acc.encryptedPasswordBase64, acc.passwordIvBase64) }.getOrDefault("")
                        val res = MailProtocolClient.fetchRecentInbox(acc.imapHost, acc.imapPort, acc.username, pwd, acc.useSsl)
                        isSyncing = false
                        res.onSuccess { list ->
                            val entities = list.mapIndexed { idx, h ->
                                MailMessageEntity(
                                    id = "imap_${acc.id}_${h.subject.hashCode()}_${idx}",
                                    accountId = acc.id,
                                    folder = "INBOX",
                                    fromAddress = h.from,
                                    toAddress = acc.emailAddress,
                                    subject = h.subject,
                                    body = "${h.snippet}\nDate: ${h.date}",
                                    isRead = false,
                                )
                            }
                            if (entities.isNotEmpty()) onUpsertMessages(entities)
                            onToast("Synced ${entities.size} IMAP header(s)")
                        }.onFailure { onToast(it.localizedMessage ?: "IMAP sync failed") }
                    }
                },
            ) {
                Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isSyncing) "Syncing…" else "Sync", style = MaterialTheme.typography.labelSmall)
            }
        }
        if (accounts.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                accounts.forEach { acc ->
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = { selectedAccountId = acc.id },
                        label = { Text(acc.emailAddress, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("INBOX", "SENT", "DRAFTS", "ARCHIVE", "TRASH").forEach { f ->
                val unread = messages.count { it.folder == f && !it.isRead }
                FilterChip(
                    selected = folder == f,
                    onClick = { folder = f },
                    label = { Text(if (unread > 0) "$f ($unread)" else f, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Search mail") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        if (filtered.isEmpty()) {
            Text("No messages in $folder. Save drafts locally or configure an IMAPS/SMTPS account.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.id }) { msg ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            viewingMessage = msg
                            if (!msg.isRead) onUpsertMessage(msg.copy(isRead = true))
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(msg.subject.ifBlank { "(No Subject)" }, style = MaterialTheme.typography.titleSmall, fontWeight = if (msg.isRead) FontWeight.Normal else FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (folder == "SENT") "To: ${msg.toAddress}" else "From: ${msg.fromAddress}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            IconButton(onClick = { onDeleteMessage(msg.id) }) {
                                Icon(Icons.Rounded.Delete, "Delete mail", tint = FluentDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var imapHost by remember { mutableStateOf("imap.gmail.com") }
        var smtpHost by remember { mutableStateOf("smtp.gmail.com") }
        var password by remember { mutableStateOf("") }
        var useSsl by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("Add IMAP/SMTP Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(email, { email = it }, label = { Text("Email Address") }, singleLine = true)
                    OutlinedTextField(imapHost, { imapHost = it }, label = { Text("IMAP Host (993)") }, singleLine = true)
                    OutlinedTextField(smtpHost, { smtpHost = it }, label = { Text("SMTP Host (465)") }, singleLine = true)
                    OutlinedTextField(password, { password = it }, label = { Text("App Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Use SSL/TLS", modifier = Modifier.weight(1f))
                        Switch(checked = useSsl, onCheckedChange = { useSsl = it })
                    }
                    if (accounts.isNotEmpty()) {
                        Text("Remove existing:", style = MaterialTheme.typography.labelSmall)
                        accounts.forEach { acc ->
                            TextButton(onClick = { onDeleteAccount(acc.id); onToast("Removed ${acc.emailAddress}") }) {
                                Text("Remove ${acc.emailAddress}", color = FluentDanger)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (email.contains("@") && password.isNotBlank()) {
                        val enc = runCatching { VaultCrypto.encryptString(password) }.getOrNull()
                        if (enc != null) {
                            val id = UUID.randomUUID().toString()
                            onUpsertAccount(
                                MailAccountEntity(
                                    id = id,
                                    displayName = name.ifBlank { email.substringBefore("@") },
                                    emailAddress = email.trim(),
                                    imapHost = imapHost.trim(),
                                    smtpHost = smtpHost.trim(),
                                    username = email.trim(),
                                    encryptedPasswordBase64 = enc.first,
                                    passwordIvBase64 = enc.second,
                                    useSsl = useSsl,
                                )
                            )
                            selectedAccountId = id
                            onToast("Account saved with Keystore encryption")
                            showAccountDialog = false
                        } else onToast("Keystore encryption failed")
                    } else onToast("Enter valid email & app password")
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAccountDialog = false }) { Text("Cancel") } },
        )
    }

    if (showComposeDialog) {
        val activeAcc = accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.firstOrNull()
        AlertDialog(
            onDismissRequest = { showComposeDialog = false },
            title = { Text("Compose Email") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(draftTo, { draftTo = it }, label = { Text("To") }, singleLine = true)
                    OutlinedTextField(draftCc, { draftCc = it }, label = { Text("CC (optional)") }, singleLine = true)
                    OutlinedTextField(draftSubject, { draftSubject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(draftBody, { draftBody = it }, label = { Text("Message") }, minLines = 4)
                    OutlinedButton(onClick = { attachPicker.launch(arrayOf("*/*")) }) {
                        Text(if (draftAttachments.isEmpty()) "Attach File (SAF)" else "Attachments: ${draftAttachments.size}")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val acc = activeAcc
                    val msgId = UUID.randomUUID().toString()
                    if (acc == null) {
                        onUpsertMessage(MailMessageEntity(msgId, "local", "DRAFTS", "local", draftTo, draftCc, draftSubject, draftBody))
                        onToast("No account configured — saved to Drafts")
                        showComposeDialog = false
                    } else {
                        scope.launch {
                            val pwd = runCatching { VaultCrypto.decryptString(acc.encryptedPasswordBase64, acc.passwordIvBase64) }.getOrDefault("")
                            val res = MailProtocolClient.sendSmtpMail(acc.smtpHost, acc.smtpPort, acc.username, pwd, acc.emailAddress, draftTo, draftCc, draftSubject, draftBody, acc.useSsl)
                            res.onSuccess {
                                onUpsertMessage(MailMessageEntity(msgId, acc.id, "SENT", acc.emailAddress, draftTo, draftCc, draftSubject, draftBody))
                                onToast("Sent via SMTP")
                                showComposeDialog = false
                            }.onFailure {
                                onUpsertMessage(MailMessageEntity(msgId, acc.id, "DRAFTS", acc.emailAddress, draftTo, draftCc, draftSubject, draftBody))
                                onToast("${it.localizedMessage ?: "Send failed"} — saved draft")
                                showComposeDialog = false
                            }
                        }
                    }
                }) {
                    Icon(Icons.Rounded.Send, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Send")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onUpsertMessage(MailMessageEntity(UUID.randomUUID().toString(), activeAcc?.id ?: "local", "DRAFTS", activeAcc?.emailAddress ?: "local", draftTo, draftCc, draftSubject, draftBody))
                    onToast("Saved to Drafts")
                    showComposeDialog = false
                }) { Text("Save Draft") }
            },
        )
    }

    viewingMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewingMessage = null },
            title = { Text(msg.subject.ifBlank { "(No Subject)" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("From: ${msg.fromAddress}", style = MaterialTheme.typography.labelSmall)
                    Text("To: ${msg.toAddress}", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(msg.body, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    draftTo = msg.fromAddress
                    draftSubject = "Re: ${msg.subject}"
                    draftBody = "\n\n--- Original ---\n${msg.body}"
                    viewingMessage = null
                    showComposeDialog = true
                }) {
                    Icon(Icons.Rounded.Reply, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reply")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onUpsertMessage(msg.copy(folder = "ARCHIVE"))
                    viewingMessage = null
                    onToast("Archived")
                }) { Text("Archive") }
            },
        )
    }
}

@Composable
private fun LtContactsTab(
    localContacts: List<LocalContactEntity>,
    onUpsertContact: (LocalContactEntity) -> Unit,
    onDeleteContact: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var deviceContacts by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            deviceContacts = readDeviceContacts(context.contentResolver)
            onToast("Loaded ${deviceContacts.size} device contact(s)")
        } else onToast("Contacts permission denied — using local contacts")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { showAddDialog = true }) {
                Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Contact", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = {
                if (LtPermissionManager.isGranted(context, Manifest.permission.READ_CONTACTS)) {
                    deviceContacts = readDeviceContacts(context.contentResolver)
                    onToast("Refreshed ${deviceContacts.size} device contact(s)")
                } else permLauncher.launch(Manifest.permission.READ_CONTACTS)
            }) {
                Icon(Icons.Rounded.Contacts, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Load Device", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(query, { query = it }, label = { Text("Search contacts") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        val filteredLocal = localContacts.filter { query.isBlank() || it.name.contains(query, true) || it.phone.contains(query, true) || it.email.contains(query, true) }
        val filteredDevice = deviceContacts.filter { query.isBlank() || it.first.contains(query, true) || it.second.contains(query, true) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filteredLocal, key = { "loc_${it.id}" }) { c ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleSmall)
                            Text("${c.phone} ${c.email}".trim().ifBlank { c.groupName }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onUpsertContact(c.copy(isFavorite = !c.isFavorite)) }) {
                            Icon(if (c.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline, "Favorite", modifier = Modifier.size(18.dp))
                        }
                        if (c.phone.isNotBlank()) {
                            IconButton(onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }) { Icon(Icons.Rounded.Call, "Dial", modifier = Modifier.size(18.dp)) }
                        }
                        IconButton(onClick = { onDeleteContact(c.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            if (filteredDevice.isNotEmpty()) {
                item { Text("Device Contacts (${filteredDevice.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
                items(filteredDevice.take(60)) { (name, phone) ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.bodyMedium)
                                Text(phone, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }) { Icon(Icons.Rounded.Call, "Dial", modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var group by remember { mutableStateOf("General") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Local Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(group, { group = it }, label = { Text("Group") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onUpsertContact(LocalContactEntity(UUID.randomUUID().toString(), name.trim(), phone.trim(), email.trim(), group.trim().ifBlank { "General" }))
                        showAddDialog = false
                        onToast("Saved contact")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
        )
    }
}

private fun readDeviceContacts(cr: ContentResolver): List<Pair<String, String>> = runCatching {
    val result = mutableListOf<Pair<String, String>>()
    cr.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
        null,
        null,
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
    )?.use { c ->
        while (c.moveToNext()) {
            val n = c.getString(0) ?: continue
            val p = c.getString(1) ?: ""
            result.add(n to p)
        }
    }
    result
}.getOrDefault(emptyList())

@Composable
private fun LtCalendarProTab(
    events: List<CalendarEventItem>,
    onAddEvent: (String, String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var dateInput by remember { mutableStateOf(today) }
    var titleInput by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var deviceEvents by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) {
            scope.launch {
                deviceEvents = withContext(Dispatchers.IO) { readDeviceCalendar(context.contentResolver) }
                onToast("Synced ${deviceEvents.size} Android calendar event(s)")
            }
        } else onToast("Calendar permission denied — local events stay available")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(dateInput, { dateInput = it }, label = { Text("Date (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(titleInput, { titleInput = it }, label = { Text("Event title") }, singleLine = true, modifier = Modifier.weight(1.4f))
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (titleInput.isNotBlank()) {
                    onAddEvent(dateInput.trim(), titleInput.trim())
                    titleInput = ""
                    onToast("Event added")
                }
            }) { Text("Add Event") }
            OutlinedButton(onClick = {
                if (LtPermissionManager.isGranted(context, Manifest.permission.READ_CALENDAR)) {
                    scope.launch {
                        deviceEvents = withContext(Dispatchers.IO) { readDeviceCalendar(context.contentResolver) }
                        onToast("Loaded ${deviceEvents.size} system event(s)")
                    }
                } else permLauncher.launch(Manifest.permission.READ_CALENDAR)
            }) {
                Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("System Calendar", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(query, { query = it }, label = { Text("Search events") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        val filtered = events.filter { query.isBlank() || it.title.contains(query, true) || it.dateIso.contains(query, true) }
            .sortedBy { it.dateIso }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { ev ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                            Text(ev.dateIso, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onDeleteEvent(ev.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete event", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            if (deviceEvents.isNotEmpty()) {
                item { Text("Android Calendar Events", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
                items(deviceEvents) { (title, dateLabel) ->
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(Modifier.padding(10.dp)) {
                            Text(title, style = MaterialTheme.typography.bodyMedium)
                            Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

private fun readDeviceCalendar(cr: ContentResolver): List<Pair<String, String>> = runCatching {
    val out = mutableListOf<Pair<String, String>>()
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    cr.query(
        CalendarContract.Events.CONTENT_URI,
        arrayOf(CalendarContract.Events.TITLE, CalendarContract.Events.DTSTART),
        null,
        null,
        "${CalendarContract.Events.DTSTART} DESC",
    )?.use { c ->
        var count = 0
        while (c.moveToNext() && count < 30) {
            val t = c.getString(0) ?: continue
            val ts = c.getLong(1)
            out.add(t to fmt.format(Date(ts)))
            count++
        }
    }
    out
}.getOrDefault(emptyList())
