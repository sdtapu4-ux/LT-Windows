package com.example.office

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard
import com.example.database.OfficeDocumentEntity
import com.example.ui.theme.FluentCoral
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.windowmanager.WindowType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OfficeHubApp(
    documents: List<OfficeDocumentEntity>,
    onOpenApp: (WindowType) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("ALL") }
    var deleteTarget by remember { mutableStateOf<OfficeDocumentEntity?>(null) }

    val filtered = remember(documents, query, filterType) {
        val q = query.trim().lowercase()
        documents.filter { doc ->
            val typeOk = filterType == "ALL" || doc.docType == filterType
            val qOk = q.isEmpty() || doc.title.lowercase().contains(q)
            typeOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("office_hub_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "LT Office Suite — Create New") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onOpenApp(WindowType.WRITER) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.EditNote, null, modifier = Modifier.size(20.dp))
                            Text("Writer", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Button(
                        onClick = { onOpenApp(WindowType.SHEETS) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(20.dp))
                            Text("Sheets", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Button(
                        onClick = { onOpenApp(WindowType.SLIDES) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Slideshow, null, modifier = Modifier.size(20.dp))
                            Text("Slides", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Local-first productivity suite storing metadata in Room. Exports HTML, TXT, CSV, and PDF (does not claim proprietary DOCX/XLSX/PPTX compatibility).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search local Office documents...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All", "WRITER" to "Documents", "SHEETS" to "Spreadsheets", "SLIDES" to "Presentations").forEach { (k, label) ->
                    FilterChip(selected = filterType == k, onClick = { filterType = k }, label = { Text(label) })
                }
            }
        }

        item {
            Text("Recent Documents (${filtered.size})", style = MaterialTheme.typography.titleSmall)
        }
        if (filtered.isEmpty()) {
            item {
                OutlinedButton(onClick = { onOpenApp(WindowType.WRITER) }, modifier = Modifier.fillMaxWidth()) {
                    Text("No saved documents yet — Create your first document")
                }
            }
        } else {
            items(filtered, key = { it.id }) { doc ->
                val dateStr = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(doc.updatedAtMillis))
                val (icon, tint) = when (doc.docType) {
                    "SHEETS" -> Icons.Rounded.TableChart to FluentSuccess
                    "SLIDES" -> Icons.Rounded.Slideshow to FluentCoral
                    else -> Icons.Rounded.EditNote to MaterialTheme.colorScheme.primary
                }
                Surface(
                    onClick = {
                        when (doc.docType) {
                            "SHEETS" -> onOpenApp(WindowType.SHEETS)
                            "SLIDES" -> onOpenApp(WindowType.SLIDES)
                            else -> onOpenApp(WindowType.WRITER)
                        }
                        onToast("Open \"${doc.title}\" from the document list")
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${doc.docType} • ${doc.wordCount} items/words • $dateStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { deleteTarget = doc }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete document", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    val del = deleteTarget
    if (del != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Document?") },
            text = { Text("Remove \"${del.title}\" from LT Office Hub?") },
            confirmButton = {
                Button(onClick = { onDeleteDocument(del.id); deleteTarget = null; onToast("Document deleted") }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
}
