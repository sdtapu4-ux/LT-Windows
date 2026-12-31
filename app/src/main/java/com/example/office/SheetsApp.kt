package com.example.office

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.OfficeDocumentEntity
import com.example.ui.theme.JetBrainsMonoFontFamily
import org.json.JSONObject
import java.util.UUID

private fun colLabel(idx: Int): String = ('A' + idx).toString()
private fun cellKey(col: Int, row: Int): String = "${colLabel(col)}${row + 1}"

@Composable
fun SheetsApp(
    documents: List<OfficeDocumentEntity>,
    onSaveDocument: (OfficeDocumentEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val sheetDocs = remember(documents) { documents.filter { it.docType == "SHEETS" } }
    var docId by remember { mutableStateOf(sheetDocs.firstOrNull()?.id ?: UUID.randomUUID().toString()) }
    var title by remember { mutableStateOf(sheetDocs.firstOrNull()?.title ?: "Budget Sheet") }
    val cells = remember { mutableStateMapOf<String, String>() }
    val boldCells = remember { mutableStateMapOf<String, Boolean>() }
    var rowCount by remember { mutableIntStateOf(16) }
    var colCount by remember { mutableIntStateOf(6) }
    var selectedCol by remember { mutableIntStateOf(0) }
    var selectedRow by remember { mutableIntStateOf(0) }
    var showDocPicker by remember { mutableStateOf(false) }

    fun loadFromJson(json: String) {
        cells.clear(); boldCells.clear()
        runCatching {
            val obj = JSONObject(json)
            rowCount = obj.optInt("rows", 16).coerceIn(5, 40)
            colCount = obj.optInt("cols", 6).coerceIn(3, 12)
            obj.optJSONObject("cells")?.let { cObj -> cObj.keys().forEach { k -> cells[k] = cObj.getString(k) } }
            obj.optJSONObject("bold")?.let { bObj -> bObj.keys().forEach { k -> boldCells[k] = bObj.getBoolean(k) } }
        }
    }

    remember(sheetDocs.firstOrNull()?.id) {
        sheetDocs.firstOrNull()?.let { loadFromJson(it.contentJson) }
        true
    }

    fun exportCsvText(): String = buildString {
        for (r in 0 until rowCount) {
            val rowVals = (0 until colCount).map { c ->
                val raw = cells[cellKey(c, r)].orEmpty()
                if (raw.contains(",") || raw.contains("\"")) "\"${raw.replace("\"", "\"\"")}\"" else raw
            }
            appendLine(rowVals.joinToString(","))
        }
    }

    val importCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val lines = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readLines().orEmpty()
                cells.clear()
                rowCount = lines.size.coerceIn(10, 40)
                var maxCols = 6
                lines.forEachIndexed { r, line ->
                    val parts = line.split(",")
                    maxCols = maxOf(maxCols, parts.size)
                    parts.forEachIndexed { c, v -> if (c < 12) cells[cellKey(c, r)] = v.trim().trim('"') }
                }
                colCount = maxCols.coerceIn(4, 12)
                onToast("Imported ${lines.size} CSV rows")
            }.onFailure { onToast("CSV import failed") }
        }
    }

    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(exportCsvText().toByteArray(Charsets.UTF_8)) }
                onToast("Exported CSV spreadsheet")
            }.onFailure { onToast("CSV export failed") }
        }
    }

    val activeKey = cellKey(selectedCol, selectedRow)
    val formulaInput = cells[activeKey].orEmpty()

    Column(modifier = Modifier.fillMaxSize().padding(10.dp).testTag("sheets_app")) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true, label = { Text("Sheet title") }, modifier = Modifier.weight(1f))
            Box {
                TextButton(onClick = { showDocPicker = true }) { Text("Sheets (${sheetDocs.size})") }
                DropdownMenu(expanded = showDocPicker, onDismissRequest = { showDocPicker = false }) {
                    DropdownMenuItem(text = { Text("+ New Sheet") }, leadingIcon = { Icon(Icons.Rounded.Add, null) }, onClick = {
                        showDocPicker = false; docId = UUID.randomUUID().toString(); title = "Sheet ${sheetDocs.size + 1}"; cells.clear(); boldCells.clear()
                    })
                    sheetDocs.forEach { d ->
                        DropdownMenuItem(text = { Text(d.title) }, onClick = {
                            showDocPicker = false; docId = d.id; title = d.title; loadFromJson(d.contentJson)
                        })
                    }
                }
            }
            IconButton(onClick = {
                val json = JSONObject().apply {
                    put("rows", rowCount); put("cols", colCount)
                    put("cells", JSONObject().apply { cells.forEach { (k, v) -> put(k, v) } })
                    put("bold", JSONObject().apply { boldCells.forEach { (k, v) -> put(k, v) } })
                }.toString()
                onSaveDocument(OfficeDocumentEntity(docId, title.trim().ifBlank { "Untitled Sheet" }, "SHEETS", json, cells.size))
                onToast("Saved spreadsheet")
            }) { Icon(Icons.Rounded.Save, "Save sheet") }
            IconButton(onClick = { importCsv.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) }) { Icon(Icons.Rounded.FileUpload, "Import CSV") }
            IconButton(onClick = { exportCsv.launch("${title.replace(" ", "_")}.csv") }) { Icon(Icons.Rounded.FileDownload, "Export CSV") }
        }

        Spacer(Modifier.height(6.dp))
        // Formula Bar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                Text(activeKey, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily), color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp))
            }
            OutlinedTextField(
                value = formulaInput,
                onValueChange = { cells[activeKey] = it },
                placeholder = { Text("Value or =SUM(A1:A5)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { boldCells[activeKey] = !(boldCells[activeKey] ?: false) }) {
                Icon(Icons.Rounded.FormatBold, "Toggle bold", tint = if (boldCells[activeKey] == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("=SUM(A1:A5)", "=AVERAGE(A1:A5)", "=MIN(A1:A5)", "=MAX(A1:A5)", "=COUNT(A1:A5)").forEach { f ->
                FilterChip(selected = false, onClick = { cells[activeKey] = f }, label = { Text(f, style = MaterialTheme.typography.labelSmall) })
            }
            OutlinedButton(onClick = { if (rowCount < 40) rowCount += 4 }) { Text("+Rows") }
            OutlinedButton(onClick = { if (colCount < 12) colCount += 1 }) { Text("+Col") }
        }

        Spacer(Modifier.height(4.dp))
        // Scrollable Grid
        val hScroll = rememberScrollState()
        val vScroll = rememberScrollState()
        Box(modifier = Modifier.weight(1f).fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))) {
            Column(modifier = Modifier.verticalScroll(vScroll).horizontalScroll(hScroll)) {
                Row(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(modifier = Modifier.width(38.dp).height(32.dp).border(0.5.dp, MaterialTheme.colorScheme.outline))
                    for (c in 0 until colCount) {
                        Box(
                            modifier = Modifier.width(88.dp).height(32.dp).border(0.5.dp, MaterialTheme.colorScheme.outline),
                            contentAlignment = Alignment.Center,
                        ) { Text(colLabel(c), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                    }
                }
                for (r in 0 until rowCount) {
                    Row {
                        Box(
                            modifier = Modifier.width(38.dp).height(34.dp).background(MaterialTheme.colorScheme.surfaceVariant).border(0.5.dp, MaterialTheme.colorScheme.outline),
                            contentAlignment = Alignment.Center,
                        ) { Text("${r + 1}", style = MaterialTheme.typography.labelSmall) }
                        for (c in 0 until colCount) {
                            val k = cellKey(c, r)
                            val isSel = c == selectedCol && r == selectedRow
                            val displayVal = evaluateCellDisplay(cells[k].orEmpty(), cells)
                            Box(
                                modifier = Modifier
                                    .width(88.dp)
                                    .height(34.dp)
                                    .background(if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                                    .border(if (isSel) 1.5.dp else 0.5.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                    .clickable { selectedCol = c; selectedRow = r }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    text = displayVal,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    fontWeight = if (boldCells[k] == true) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun evaluateCellDisplay(raw: String, cells: Map<String, String>): String {
    if (!raw.startsWith("=")) return raw
    val expr = raw.drop(1).trim().uppercase()
    val match = Regex("^(SUM|AVERAGE|MIN|MAX|COUNT)\\((.+)\\)$").find(expr) ?: return "#ERR"
    val fn = match.groupValues[1]
    val arg = match.groupValues[2].trim()
    val values = resolveRangeNumbers(arg, cells)
    if (fn == "COUNT") return values.size.toString()
    if (values.isEmpty()) return "0"
    val result = when (fn) {
        "SUM" -> values.sum()
        "AVERAGE" -> values.average()
        "MIN" -> values.minOrNull() ?: 0.0
        "MAX" -> values.maxOrNull() ?: 0.0
        else -> 0.0
    }
    return if (result % 1.0 == 0.0) result.toLong().toString() else "%.2f".format(result)
}

private fun resolveRangeNumbers(arg: String, cells: Map<String, String>): List<Double> {
    val out = mutableListOf<Double>()
    arg.split(",").map { it.trim() }.forEach { part ->
        if (part.contains(":")) {
            val bounds = part.split(":")
            val start = parseCellRef(bounds.getOrNull(0).orEmpty())
            val end = parseCellRef(bounds.getOrNull(1).orEmpty())
            if (start != null && end != null) {
                for (c in minOf(start.first, end.first)..maxOf(start.first, end.first)) {
                    for (r in minOf(start.second, end.second)..maxOf(start.second, end.second)) {
                        cells[cellKey(c, r)]?.toDoubleOrNull()?.let { out.add(it) }
                    }
                }
            }
        } else {
            cells[part]?.toDoubleOrNull()?.let { out.add(it) } ?: part.toDoubleOrNull()?.let { out.add(it) }
        }
    }
    return out
}

private fun parseCellRef(ref: String): Pair<Int, Int>? {
    val m = Regex("^([A-Z]+)(\\d+)$").find(ref) ?: return null
    val col = m.groupValues[1].first() - 'A'
    val row = m.groupValues[2].toIntOrNull()?.minus(1) ?: return null
    return col to row
}
