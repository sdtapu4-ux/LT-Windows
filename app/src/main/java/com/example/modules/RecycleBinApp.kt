package com.example.modules

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FluentDanger
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class RecycleBinEntry(
    val id: String,
    val name: String,
    val originalPath: String,
    val storedName: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val deletedAtMillis: Long,
)

object RecycleBinStore {
    private const val INDEX_FILE = "recycle_bin_index.json"

    private fun indexFile(context: Context): File = File(LtWorkspaceFiles.recycleBinDir(context), INDEX_FILE)

    fun listEntries(context: Context): List<RecycleBinEntry> = runCatching {
        val f = indexFile(context)
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            RecycleBinEntry(
                id = o.getString("id"),
                name = o.getString("name"),
                originalPath = o.getString("originalPath"),
                storedName = o.getString("storedName"),
                isDirectory = o.optBoolean("isDirectory", false),
                sizeBytes = o.optLong("sizeBytes", 0L),
                deletedAtMillis = o.optLong("deletedAtMillis", 0L),
            )
        }.sortedByDescending { it.deletedAtMillis }
    }.getOrDefault(emptyList())

    private fun saveEntries(context: Context, entries: List<RecycleBinEntry>) {
        val arr = JSONArray().apply {
            entries.forEach { e ->
                put(
                    JSONObject().apply {
                        put("id", e.id); put("name", e.name); put("originalPath", e.originalPath)
                        put("storedName", e.storedName); put("isDirectory", e.isDirectory)
                        put("sizeBytes", e.sizeBytes); put("deletedAtMillis", e.deletedAtMillis)
                    }
                )
            }
        }
        indexFile(context).writeText(arr.toString(2))
    }

    fun moveToBin(context: Context, file: File): Boolean = runCatching {
        if (!file.exists()) return false
        val id = UUID.randomUUID().toString()
        val storedName = "${id}_${file.name}"
        val dest = File(LtWorkspaceFiles.recycleBinDir(context), storedName)
        val size = if (file.isFile) file.length() else file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val moved = file.renameTo(dest) || (file.copyRecursively(dest, true) && file.deleteRecursively())
        if (!moved) return false
        val entry = RecycleBinEntry(id, file.name, file.absolutePath, storedName, file.isDirectory, size, System.currentTimeMillis())
        saveEntries(context, listOf(entry) + listEntries(context))
        true
    }.getOrDefault(false)

    fun restore(context: Context, id: String): Boolean = runCatching {
        val entries = listEntries(context)
        val target = entries.firstOrNull { it.id == id } ?: return false
        val stored = File(LtWorkspaceFiles.recycleBinDir(context), target.storedName)
        if (!stored.exists()) {
            saveEntries(context, entries.filterNot { it.id == id })
            return false
        }
        var dest = File(target.originalPath)
        dest.parentFile?.mkdirs()
        if (dest.exists()) {
            dest = File(dest.parentFile, "${dest.nameWithoutExtension}_restored_${System.currentTimeMillis() % 1000}.${dest.extension}".trimEnd('.'))
        }
        val ok = stored.renameTo(dest) || (stored.copyRecursively(dest, true) && stored.deleteRecursively())
        if (ok) saveEntries(context, entries.filterNot { it.id == id })
        ok
    }.getOrDefault(false)

    fun deletePermanently(context: Context, id: String): Boolean = runCatching {
        val entries = listEntries(context)
        val target = entries.firstOrNull { it.id == id } ?: return false
        File(LtWorkspaceFiles.recycleBinDir(context), target.storedName).deleteRecursively()
        saveEntries(context, entries.filterNot { it.id == id })
        true
    }.getOrDefault(false)

    fun empty(context: Context) {
        listEntries(context).forEach { e ->
            File(LtWorkspaceFiles.recycleBinDir(context), e.storedName).deleteRecursively()
        }
        saveEntries(context, emptyList())
    }
}

@Composable
fun RecycleBinApp(
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val entries = remember(tick) { RecycleBinStore.listEntries(context) }
    var confirmEmpty by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<RecycleBinEntry?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp).testTag("recycle_bin_app")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Recycle Bin (${entries.size})", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { confirmEmpty = true }, enabled = entries.isNotEmpty()) {
                Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Empty Bin")
            }
        }
        Spacer(Modifier.height(10.dp))

        if (entries.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Recycle Bin is empty", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Items deleted safely in File Explorer appear here.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(entries, key = { it.id }) { entry ->
                    val dateStr = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(entry.deletedAtMillis))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${if (entry.isDirectory) "Folder" else LtWorkspaceFiles.formatBytes(entry.sizeBytes)} • Deleted $dateStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                val ok = RecycleBinStore.restore(context, entry.id)
                                onToast(if (ok) "Restored ${entry.name}" else "Restore failed")
                                tick++
                            }) { Icon(Icons.Rounded.RestoreFromTrash, "Restore", tint = MaterialTheme.colorScheme.primary) }
                            IconButton(onClick = { deleteTarget = entry }) {
                                Icon(Icons.Rounded.DeleteForever, "Delete forever", tint = FluentDanger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text("Empty Recycle Bin?") },
            text = { Text("Permanently remove all ${entries.size} item(s)? This cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    RecycleBinStore.empty(context)
                    onToast("Recycle Bin emptied")
                    tick++
                    confirmEmpty = false
                }) { Text("Empty") }
            },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text("Cancel") } },
        )
    }

    val dt = deleteTarget
    if (dt != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Permanently?") },
            text = { Text("Remove \"${dt.name}\" permanently from the Recycle Bin?") },
            confirmButton = {
                Button(onClick = {
                    RecycleBinStore.deletePermanently(context, dt.id)
                    onToast("Deleted ${dt.name} permanently")
                    tick++
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
}
