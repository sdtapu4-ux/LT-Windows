package com.example.filecomparator

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.FileComparisonEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FileComparatorApp(
    history: List<FileComparisonEntity>,
    onInsertComparison: (FileComparisonEntity) -> Unit,
    onClearHistory: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var leftUri by remember { mutableStateOf<Uri?>(null) }
    var rightUri by remember { mutableStateOf<Uri?>(null) }
    var leftName by remember { mutableStateOf("") }
    var rightName by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("BINARY") } // BINARY, TEXT
    var isComparing by remember { mutableStateOf(false) }
    var binResult by remember { mutableStateOf<BinaryCompareResult?>(null) }
    var textDiff by remember { mutableStateOf<List<TextDiffLine>>(emptyList()) }
    var showHistory by remember { mutableStateOf(false) }

    val pickLeft = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { leftUri = uri; leftName = MediaUtils.queryDisplayName(context, uri) }
    }
    val pickRight = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { rightUri = uri; rightName = MediaUtils.queryDisplayName(context, uri) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LT File Comparator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Streaming chunked binary/SHA-256 comparison & line-by-line text diff. Source files are never modified.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = !showHistory && mode == "BINARY", onClick = { showHistory = false; mode = "BINARY" }, label = { Text("Binary / SHA-256") })
            FilterChip(selected = !showHistory && mode == "TEXT", onClick = { showHistory = false; mode = "TEXT" }, label = { Text("Text Diff") })
            FilterChip(selected = showHistory, onClick = { showHistory = true }, label = { Text("History (${history.size})") })
        }

        if (!showHistory) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickLeft.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                    Text(leftName.ifBlank { "Select File A" }, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = { pickRight.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                    Text(rightName.ifBlank { "Select File B" }, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = leftUri != null && rightUri != null && !isComparing,
                    onClick = {
                        val a = leftUri ?: return@Button
                        val b = rightUri ?: return@Button
                        isComparing = true
                        scope.launch {
                            if (mode == "BINARY") {
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val s1 = context.contentResolver.openInputStream(a) ?: error("Cannot open File A")
                                        val s2 = context.contentResolver.openInputStream(b) ?: error("Cannot open File B")
                                        s1.use { i1 -> s2.use { i2 -> FileComparatorEngine.compareStreams(i1, i2) } }
                                    }
                                }
                                isComparing = false
                                res.onSuccess { r ->
                                    binResult = r
                                    val summary = if (r.identical) "Byte-for-byte identical (${MediaUtils.formatBytes(r.leftBytes)})" else "Different at offset ${r.firstDiffOffset}"
                                    onInsertComparison(FileComparisonEntity(leftName = leftName, rightName = rightName, comparisonType = "BINARY+SHA256", identical = r.identical, leftSha256 = r.leftSha256, rightSha256 = r.rightSha256, summary = summary))
                                    onToast(if (r.identical) "Files are identical!" else "Files differ")
                                }.onFailure { onToast("Compare error: ${it.localizedMessage}") }
                            } else {
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val tA = context.contentResolver.openInputStream(a)?.bufferedReader()?.use { it.readText().take(200_000) } ?: ""
                                        val tB = context.contentResolver.openInputStream(b)?.bufferedReader()?.use { it.readText().take(200_000) } ?: ""
                                        FileComparatorEngine.diffTextLines(tA, tB)
                                    }
                                }
                                isComparing = false
                                res.onSuccess { lines ->
                                    textDiff = lines
                                    val changes = lines.count { it.kind != DiffKind.SAME }
                                    onInsertComparison(FileComparisonEntity(leftName = leftName, rightName = rightName, comparisonType = "TEXT", identical = changes == 0, summary = "$changes differing line(s)"))
                                    onToast("Found $changes differing line(s)")
                                }.onFailure { onToast("Text diff error: ${it.localizedMessage}") }
                            }
                        }
                    },
                ) { Text(if (isComparing) "Comparing…" else "Compare Files") }
                if (binResult != null) {
                    OutlinedButton(onClick = {
                        val r = binResult!!
                        val report = "LT File Comparator Report\nFile A: $leftName (${r.leftBytes} B)\nSHA-256 A: ${r.leftSha256}\nFile B: $rightName (${r.rightBytes} B)\nSHA-256 B: ${r.rightSha256}\nResult: ${if (r.identical) "IDENTICAL" else "DIFFERENT at offset ${r.firstDiffOffset}"}"
                        LtPermissionManager.shareText(context, report, "Export Comparison Report")
                    }) { Text("Share Report") }
                }
            }
            if (isComparing) LinearProgressIndicator(Modifier.fillMaxWidth())

            if (mode == "BINARY" && binResult != null) {
                val r = binResult!!
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (r.identical) "✓ IDENTICAL FILES" else "✗ FILES DIFFER", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (r.identical) Color(0xFF16A34A) else Color(0xFFDC2626))
                        Text("File A size: ${MediaUtils.formatBytes(r.leftBytes)}", style = MaterialTheme.typography.labelSmall)
                        Text("File B size: ${MediaUtils.formatBytes(r.rightBytes)}", style = MaterialTheme.typography.labelSmall)
                        if (!r.identical) Text("First byte mismatch offset: ${r.firstDiffOffset}", style = MaterialTheme.typography.labelSmall)
                        Text("SHA-256 A: ${r.leftSha256}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        Text("SHA-256 B: ${r.rightSha256}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                    }
                }
            } else if (mode == "TEXT" && textDiff.isNotEmpty()) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    items(textDiff.filter { it.kind != DiffKind.SAME }.ifEmpty { textDiff.take(40) }) { d ->
                        val bg = when (d.kind) {
                            DiffKind.ADDED -> Color(0x2822C55E)
                            DiffKind.REMOVED -> Color(0x28EF4444)
                            DiffKind.MODIFIED -> Color(0x28F59E0B)
                            DiffKind.SAME -> Color.Transparent
                        }
                        Column(Modifier.fillMaxWidth().background(bg, RoundedCornerShape(4.dp)).padding(6.dp)) {
                            Text("L${d.lineNumber} [${d.kind.name}]", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            if (d.leftText.isNotBlank()) Text("- ${d.leftText}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                            if (d.rightText.isNotBlank()) Text("+ ${d.rightText}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(enabled = history.isNotEmpty(), onClick = onClearHistory) { Text("Clear History") }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(history, key = { it.id }) { h ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Text("${h.leftName} vs ${h.rightName}", style = MaterialTheme.typography.titleSmall)
                            Text("${h.comparisonType} • ${if (h.identical) "IDENTICAL" else "DIFFERENT"} • ${h.summary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
