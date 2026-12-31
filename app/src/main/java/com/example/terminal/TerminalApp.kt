package com.example.terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.launcher.DeviceHardwareSummary
import com.example.launcher.LiveSystemStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.windowmanager.WindowType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val SupportedCommands = listOf(
    "help", "clear", "date", "time", "device", "storage", "memory",
    "battery", "version", "apps", "notes", "calculator", "exit",
)

private data class TerminalTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val lines: List<String> = listOf(
        "LT Windows 11 Terminal [Safe Built-In Interpreter]",
        "Developer: LT Tapu Sutradhar • Type 'help' for supported commands.",
        "",
    ),
    val history: List<String> = emptyList(),
)

@Composable
fun TerminalApp(
    systemStatus: LiveSystemStatus,
    readHardware: () -> DeviceHardwareSummary,
    installedAppsCount: Int,
    onOpenWindow: (WindowType) -> Unit,
    onCloseSelf: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val cm = remember(context) { context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager }
    val tabs = remember { mutableStateListOf(TerminalTab(title = "Shell 1")) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var historyCursor by remember { mutableIntStateOf(-1) }
    var fontSizeSp by remember { mutableFloatStateOf(12.5f) }
    val listState = rememberLazyListState()

    val currentTab = tabs.getOrNull(activeIndex) ?: tabs.first()
    LaunchedEffect(currentTab.lines.size) {
        if (currentTab.lines.isNotEmpty()) listState.animateScrollToItem(currentTab.lines.lastIndex)
    }

    fun executeCommand(raw: String) {
        val cmd = raw.trim().lowercase(Locale.US)
        if (cmd.isEmpty()) return
        val tab = tabs.getOrNull(activeIndex) ?: return
        val promptLine = "LT> $raw"
        if (cmd == "clear") {
            tabs[activeIndex] = tab.copy(lines = emptyList(), history = (tab.history + raw).takeLast(40))
            input = ""
            historyCursor = -1
            return
        }
        if (cmd == "exit") {
            onCloseSelf()
            return
        }
        val output: List<String> = when (cmd) {
            "help" -> listOf(
                "Supported safe commands (no root, no unrestricted shell):",
                "  help       Show this list",
                "  clear      Clear terminal screen",
                "  date       Show current date",
                "  time       Show current time",
                "  device     Show device hardware info",
                "  storage    Show internal storage usage",
                "  memory     Show RAM usage",
                "  battery    Show battery status",
                "  version    Show launcher & Android version",
                "  apps       Show launchable app count",
                "  notes      Open LT Sticky Notes",
                "  calculator Open Calculator",
                "  exit       Close LT Terminal",
            )
            "date" -> listOf(SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date()))
            "time" -> listOf(SimpleDateFormat("HH:mm:ss z", Locale.getDefault()).format(Date()))
            "device" -> {
                val hw = readHardware()
                listOf("Manufacturer: ${hw.manufacturer}", "Model: ${hw.model}", "CPU ABI: ${hw.cpuAbi}", "Screen: ${hw.screenResolution} @ ${hw.screenDensityDpi} dpi")
            }
            "storage" -> {
                val hw = readHardware()
                val used = (hw.totalStorageGb - hw.freeStorageGb).coerceAtLeast(0f)
                listOf("Internal Storage: %.1f GB used / %.1f GB total (%.1f GB free)".format(used, hw.totalStorageGb, hw.freeStorageGb))
            }
            "memory" -> {
                val hw = readHardware()
                val used = (hw.totalRamMb - hw.availableRamMb).coerceAtLeast(0L)
                listOf("RAM: $used MB used / ${hw.totalRamMb} MB total ($${hw.availableRamMb} MB free)".replace("$$", ""))
            }
            "battery" -> listOf(
                "Battery: ${systemStatus.batteryPercent}%${if (systemStatus.isCharging) " (Charging)" else ""}",
                "Health: ${systemStatus.batteryHealth} • Temp: %.1f °C".format(systemStatus.batteryTempCelsius),
            )
            "version" -> listOf(
                "LT Windows 11 Launcher v${BuildConfig.VERSION_NAME}",
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            )
            "apps" -> listOf("Launchable Android apps detected: $installedAppsCount", "Built-in LT modules: ${WindowType.entries.size}")
            "notes" -> { onOpenWindow(WindowType.STICKY_NOTES); listOf("Opening LT Sticky Notes...") }
            "calculator" -> { onOpenWindow(WindowType.CALCULATOR); listOf("Opening Calculator...") }
            else -> listOf("Unknown command '$raw'. Type 'help' to see safe built-in commands.")
        }
        tabs[activeIndex] = tab.copy(
            lines = (tab.lines + promptLine + output + "").takeLast(300),
            history = (tab.history + raw).takeLast(40),
        )
        input = ""
        historyCursor = -1
    }

    val suggestions = remember(input) {
        val q = input.trim().lowercase()
        if (q.isEmpty()) SupportedCommands.take(6)
        else SupportedCommands.filter { it.startsWith(q) && it != q }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C111D))
            .testTag("terminal_app"),
    ) {
        // Tabs & controls
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFF161D2D)).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == activeIndex
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (selected) Color(0xFF0C111D) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, Color(0xFF38BDF8)) else null,
                        modifier = Modifier.clickable { activeIndex = idx },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)) {
                            Text(tab.title, color = Color.White, style = MaterialTheme.typography.labelSmall)
                            if (tabs.size > 1) {
                                IconButton(
                                    onClick = { tabs.removeAt(idx); activeIndex = activeIndex.coerceIn(0, tabs.lastIndex) },
                                    modifier = Modifier.size(28.dp),
                                ) { Icon(Icons.Rounded.Close, "Close tab", tint = Color.White, modifier = Modifier.size(14.dp)) }
                            } else Spacer(Modifier.width(8.dp))
                        }
                    }
                }
            }
            IconButton(onClick = {
                tabs.add(TerminalTab(title = "Shell ${tabs.size + 1}"))
                activeIndex = tabs.lastIndex
            }) { Icon(Icons.Rounded.Add, "New terminal tab", tint = Color.White) }
            IconButton(onClick = {
                val transcript = currentTab.lines.joinToString("\n")
                cm?.setPrimaryClip(ClipData.newPlainText("LT Terminal", transcript))
                onToast("Copied terminal output")
            }) { Icon(Icons.Rounded.ContentCopy, "Copy output", tint = Color.White, modifier = Modifier.size(18.dp)) }
            IconButton(onClick = {
                val clip = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (clip.isNotBlank()) input += clip.lines().first()
            }) { Icon(Icons.Rounded.ContentPaste, "Paste command", tint = Color.White, modifier = Modifier.size(18.dp)) }
            Text("A-", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.clickable { fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(10f) }.padding(6.dp))
            Text("A+", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.clickable { fontSizeSp = (fontSizeSp + 1f).coerceAtMost(20f) }.padding(6.dp))
        }

        // Terminal output
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            items(currentTab.lines) { line ->
                Text(
                    line,
                    color = if (line.startsWith("LT>")) Color(0xFF38BDF8) else Color(0xFFE2E8F0),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.4f).sp,
                )
            }
        }

        // Autocomplete & History bar
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (currentTab.history.isNotEmpty()) {
                FilterChip(
                    selected = false,
                    onClick = {
                        val h = currentTab.history
                        val nextIdx = if (historyCursor == -1) h.lastIndex else (historyCursor - 1).coerceAtLeast(0)
                        historyCursor = nextIdx
                        input = h[nextIdx]
                    },
                    label = { Text("Prev", fontSize = 11.sp) },
                )
            }
            suggestions.forEach { cmd ->
                SuggestionChip(onClick = { input = cmd }, label = { Text(cmd, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp) })
            }
        }

        HorizontalDivider(color = Color(0xFF1E293B))
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("LT>", color = Color(0xFF38BDF8), fontFamily = JetBrainsMonoFontFamily, modifier = Modifier.padding(end = 6.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Enter safe command...", color = Color(0xFF64748B)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White, fontFamily = JetBrainsMonoFontFamily),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF38BDF8),
                    unfocusedBorderColor = Color(0xFF334155),
                    cursorColor = Color(0xFF38BDF8),
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { executeCommand(input) }),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { executeCommand(input) }) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Run command", tint = Color(0xFF38BDF8))
            }
        }
    }
}
