package com.example.aidesktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.database.AiConversationEntity
import com.example.database.AiMessageEntity
import com.example.database.OfficeDocumentEntity
import com.example.database.StickyNoteEntity
import com.example.datastore.LauncherSettings
import com.example.datastore.NoteItem
import com.example.ui.theme.FluentSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

@Composable
fun AiDesktopApp(
    settings: LauncherSettings,
    conversations: List<AiConversationEntity>,
    notes: List<NoteItem>,
    stickyNotes: List<StickyNoteEntity>,
    officeDocs: List<OfficeDocumentEntity>,
    observeMessages: (String) -> Flow<List<AiMessageEntity>>,
    onCreateConversation: (AiConversationEntity) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onInsertMessage: (AiMessageEntity) -> Unit,
    onSaveAiConfig: (onlineEnabled: Boolean, endpointUrl: String, apiKey: String, modelName: String) -> Unit,
    onToast: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var activeConvId by remember(conversations.firstOrNull()?.id) {
        mutableStateOf(conversations.firstOrNull()?.id)
    }
    var prompt by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var showConfigDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val messages by remember(activeConvId) {
        activeConvId?.let { observeMessages(it) } ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    val onlineReady = settings.aiOnlineEnabled && settings.aiApiKey.isNotBlank() && settings.aiEndpointUrl.startsWith("https://")

    fun ensureConversation(seedTitle: String): String {
        val existing = activeConvId
        if (existing != null && conversations.any { it.id == existing }) return existing
        val id = UUID.randomUUID().toString()
        val conv = AiConversationEntity(id = id, title = seedTitle.take(36).ifBlank { "New Chat" })
        onCreateConversation(conv)
        activeConvId = id
        return id
    }

    fun sendPrompt(rawText: String) {
        val clean = rawText.trim()
        if (clean.isEmpty() || isSending) return
        val convId = ensureConversation(clean)
        prompt = ""
        isSending = true
        onInsertMessage(AiMessageEntity(conversationId = convId, role = "USER", text = clean, modeLabel = if (onlineReady) "Online" else "Offline"))
        scope.launch {
            val (reply, modeLabel) = if (onlineReady) {
                val remote = withContext(Dispatchers.IO) {
                    callOptionalOnlineAi(settings.aiEndpointUrl, settings.aiApiKey, settings.aiModelName, clean)
                }
                if (remote != null) remote to "Online (${settings.aiModelName})"
                else "Online provider returned an error or unreachable endpoint. Falling back to Offline mode:\n\n" +
                    generateOfflineReply(clean, notes, stickyNotes, officeDocs) to "Offline Fallback"
            } else {
                generateOfflineReply(clean, notes, stickyNotes, officeDocs) to "Offline"
            }
            onInsertMessage(AiMessageEntity(conversationId = convId, role = "ASSISTANT", text = reply, modeLabel = modeLabel))
            isSending = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp).testTag("ai_desktop_app")) {
        // Header with clear Offline/Online indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (onlineReady) FluentSuccess.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (onlineReady) FluentSuccess else MaterialTheme.colorScheme.outline),
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (onlineReady) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff, null, modifier = Modifier.size(16.dp), tint = if (onlineReady) FluentSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(if (onlineReady) "Online (BYO Key)" else "Offline Mode", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                val id = UUID.randomUUID().toString()
                onCreateConversation(AiConversationEntity(id = id, title = "Chat ${conversations.size + 1}"))
                activeConvId = id
            }) { Icon(Icons.Rounded.Add, "New conversation") }
            if (activeConvId != null) {
                IconButton(onClick = {
                    val target = activeConvId ?: return@IconButton
                    onDeleteConversation(target)
                    activeConvId = conversations.firstOrNull { it.id != target }?.id
                    onToast("Conversation deleted")
                }) { Icon(Icons.Rounded.DeleteOutline, "Delete conversation") }
            }
            IconButton(onClick = { showConfigDialog = true }) { Icon(Icons.Rounded.Settings, "Configure optional online provider") }
        }

        // Conversation tabs
        if (conversations.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                conversations.forEach { conv ->
                    FilterChip(selected = conv.id == activeConvId, onClick = { activeConvId = conv.id }, label = { Text(conv.title, maxLines = 1) })
                }
            }
        }

        // Quick action chips (English / বাংলা / Banglish)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "Calc: (125 * 8) + 40",
                "Search notes",
                "Launcher help",
                "Summarize: LT Windows 11 Launcher brings Writer, Sheets, Slides, AI Desktop, Dev Studio and more offline to Android.",
                "bangla help",
            ).forEach { chip ->
                SuggestionChip(onClick = { sendPrompt(chip) }, label = { Text(chip.take(18), style = MaterialTheme.typography.labelSmall) })
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("LT AI Desktop — Ready Offline", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Ask in English, বাংলা, or Banglish!\n• Math: \"calc 25 * 4 + 10\"\n• Search: \"search notes <word>\"\n• Summarize: \"summarize: <paragraph>\"\n• Format: \"upper: text\" / \"lower: text\" / \"title: text\"\n• Translate basics: \"translate: hello / thank you / good morning\"\n• Optional: tap Settings to add your own HTTPS AI API key (no key is hardcoded).",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { m ->
                val isUser = m.role == "USER"
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(0.88f),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(m.text, style = MaterialTheme.typography.bodySmall, color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(2.dp))
                            Text(m.modeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Input row
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Ask in English, বাংলা, or Banglish...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(enabled = !isSending, onClick = { sendPrompt(prompt) }, modifier = Modifier.testTag("ai_send_button")) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Send message")
            }
        }
    }

    if (showConfigDialog) {
        var en by remember { mutableStateOf(settings.aiOnlineEnabled) }
        var url by remember { mutableStateOf(settings.aiEndpointUrl) }
        var key by remember { mutableStateOf(settings.aiApiKey) }
        var model by remember { mutableStateOf(settings.aiModelName) }

        AlertDialog(
            onDismissRequest = { showConfigDialog = false },
            title = { Text("Optional Online AI Provider") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Leave off to use Offline Mode completely free. Advanced cloud responses require your own compatible HTTPS endpoint and API key (stored locally in DataStore).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Online Mode")
                        Switch(checked = en, onCheckedChange = { en = it })
                    }
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("HTTPS Endpoint URL") }, singleLine = true)
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model Name") }, singleLine = true)
                    OutlinedTextField(
                        value = key,
                        onValueChange = { key = it },
                        label = { Text("Your API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAiConfig(en, url, key, model)
                    showConfigDialog = false
                    onToast("AI provider preferences saved")
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showConfigDialog = false }) { Text("Cancel") } },
        )
    }
}

private fun generateOfflineReply(
    raw: String,
    notes: List<NoteItem>,
    stickyNotes: List<StickyNoteEntity>,
    officeDocs: List<OfficeDocumentEntity>,
): String {
    val q = raw.trim()
    val low = q.lowercase()
    return when {
        low.startsWith("calc:") || low.startsWith("calc ") || q.matches(Regex("^[0-9+\\-*/().\\s^]+$")) -> {
            val expr = q.replace(Regex("(?i)^calc:?\\s*"), "")
            val result = evalSimpleMath(expr)
            if (result != null) "Result of `$expr` = **$result**" else "Could not parse math expression `$expr`."
        }
        low.startsWith("upper:") -> q.substringAfter(":").trim().uppercase()
        low.startsWith("lower:") -> q.substringAfter(":").trim().lowercase()
        low.startsWith("title:") -> q.substringAfter(":").trim().split(Regex("\\s+")).joinToString(" ") { w -> w.lowercase().replaceFirstChar(Char::uppercase) }
        low.startsWith("summarize:") -> {
            val body = q.substringAfter(":").trim()
            val sentences = body.split(Regex("(?<=[.!?।])\\s+")).filter { it.isNotBlank() }
            val words = body.split(Regex("\\s+")).count { it.isNotBlank() }
            val summary = sentences.take(2).joinToString(" ").ifBlank { body.take(180) }
            "Summary ($words words -> ${sentences.take(2).size} key sentence(s)):\n$summary"
        }
        low.startsWith("translate:") -> {
            val phrase = q.substringAfter(":").trim().lowercase()
            val dict = mapOf(
                "hello" to "হ্যালো / নমস্কার (Nomoshkar / Hello)",
                "thank you" to "ধন্যবাদ (Dhonnobad)",
                "good morning" to "সুপ্রভাত (Shubho Shokal)",
                "good night" to "শুভ রাত্রি (Shubho Ratri)",
                "how are you" to "আপনি কেমন আছেন? (Apni kemon achen?)",
                "ধন্যবাদ" to "Thank you",
                "সুপ্রভাত" to "Good morning",
            )
            dict[phrase] ?: "Offline dictionary covers common EN↔BN phrases (hello, thank you, good morning, good night, how are you). Enable your own API key in Settings for full translation."
        }
        low.contains("search notes") || low.startsWith("find ") -> {
            val term = low.removePrefix("search notes").removePrefix("find ").trim()
            val nHits = notes.filter { term.isEmpty() || it.title.lowercase().contains(term) || it.content.lowercase().contains(term) }.take(4)
            val sHits = stickyNotes.filter { term.isEmpty() || it.title.lowercase().contains(term) || it.content.lowercase().contains(term) }.take(4)
            val dHits = officeDocs.filter { term.isEmpty() || it.title.lowercase().contains(term) }.take(4)
            buildString {
                appendLine("Local search results${if (term.isNotEmpty()) " for \"$term\"" else ""}:")
                if (nHits.isEmpty() && sHits.isEmpty() && dHits.isEmpty()) append("No local matches found.")
                nHits.forEach { appendLine("• Note: ${it.title}") }
                sHits.forEach { appendLine("• Sticky: ${it.title}") }
                dHits.forEach { appendLine("• Office (${it.docType}): ${it.title}") }
            }.trim()
        }
        low.contains("bangla") || low.contains("kemon") || low.contains("ki kor") || q.any { it in '\u0980'..'\u09FF' } -> {
            "হ্যালো! আমি LT AI Desktop (Offline Mode)।\nআমি বাংলা, English ও Banglish বুঝতে পারি:\n• হিসাব: `calc: 120 * 5`\n• নোট খোঁজা: `search notes`\n• সারসংক্ষেপ: `summarize: আপনার টেক্সট`\n• লঞ্চার গাইড: Start Menu থেকে LT Office Hub, Dev Studio, Web Studio, E-book Reader বা Workspace Manager খুলুন।"
        }
        low.contains("help") || low.contains("launcher") -> {
            "LT Windows 11 Launcher v2.0 Guide:\n• Office Suite: LT Office Hub, Writer (print/HTML), Sheets (SUM/AVERAGE/CSV), Slides (PDF).\n• Coding: LT Dev Studio & LT Web Studio (sandboxed HTML/CSS/JS preview).\n• System: Command Center, Storage Analyzer, System Diagnostics, Network Monitor.\n• Workspace: Switch Personal, Study, Work, Development, Entertainment & Gaming modes in LT Workspaces."
        }
        low.contains("study") -> {
            "Study Assistant Checklist:\n1. Switch to the 'Study' workspace in LT Workspaces.\n2. Start a 25-minute timer in Focus Mode.\n3. Open notes in LT Writer or books in LT E-book Reader (Sepia theme).\n4. Pin key reminders in LT Sticky Notes."
        }
        else -> {
            "Offline response ready (no cloud key needed):\nI received: \"$q\"\n\nTry:\n• `calc: (45 + 15) * 3`\n• `search notes`\n• `summarize: <paste paragraph>`\n• `upper: <text>` / `lower: <text>` / `title: <text>`\n• `launcher help` or `study`"
        }
    }
}

private fun evalSimpleMath(expr: String): String? = runCatching {
    val clean = expr.replace(" ", "")
    val parser = object {
        var pos = 0
        fun parseExpr(): Double {
            var x = parseTerm()
            while (pos < clean.length) {
                when (clean[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
            return x
        }
        fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < clean.length) {
                when (clean[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> { pos++; x /= parseFactor() }
                    else -> return x
                }
            }
            return x
        }
        fun parseFactor(): Double {
            if (pos < clean.length && clean[pos] == '(') {
                pos++
                val v = parseExpr()
                if (pos < clean.length && clean[pos] == ')') pos++
                return v
            }
            if (pos < clean.length && clean[pos] == '-') {
                pos++
                return -parseFactor()
            }
            val start = pos
            while (pos < clean.length && (clean[pos].isDigit() || clean[pos] == '.')) pos++
            return clean.substring(start, pos).toDouble()
        }
    }
    val res = parser.parseExpr()
    if (res.isNaN() || res.isInfinite()) null
    else if (res % 1.0 == 0.0) res.toLong().toString() else "%.4f".format(res).trimEnd('0').trimEnd('.')
}.getOrNull()

private fun callOptionalOnlineAi(endpointUrl: String, apiKey: String, model: String, userPrompt: String): String? = runCatching {
    if (!endpointUrl.startsWith("https://")) return null
    val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 10_000
        readTimeout = 20_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("Authorization", "Bearer $apiKey")
    }
    val payload = JSONObject().apply {
        put("model", model)
        put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", userPrompt)))
    }.toString()
    conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
    val code = conn.responseCode
    if (code !in 200..299) return null
    val body = conn.inputStream.bufferedReader().use { it.readText() }
    val obj = JSONObject(body)
    obj.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
}.getOrNull()
