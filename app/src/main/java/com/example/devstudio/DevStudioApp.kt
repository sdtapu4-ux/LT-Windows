package com.example.devstudio

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.codeeditor.CodeEditorApp
import com.example.database.StudioProjectEntity
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.JetBrainsMonoFontFamily
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

@Composable
fun DevStudioApp(
    projects: List<StudioProjectEntity>,
    onUpsertProject: (StudioProjectEntity) -> Unit,
    onDeleteProject: (String) -> Unit,
    onToast: (String) -> Unit,
    onLogActivity: (String, String) -> Unit,
) {
    val context = LocalContext.current
    val devProjects = remember(projects) { projects.filter { it.studioType == "DEV" } }
    var activeProject by remember(devProjects) { mutableStateOf(devProjects.firstOrNull()) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var mode by remember { mutableStateOf("EXPLORER") } // EXPLORER, EDITOR, VIEWER
    var searchInProject by remember { mutableStateOf("") }
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<File?>(null) }
    var deleteTarget by remember { mutableStateOf<File?>(null) }

    val projectRoot = remember(activeProject, refreshTick) {
        activeProject?.let { File(it.folderPath).apply { mkdirs() } }
    }
    val projectFiles = remember(projectRoot, refreshTick, searchInProject) {
        val q = searchInProject.trim().lowercase()
        projectRoot?.listFiles().orEmpty()
            .filter { it.isFile }
            .filter { f ->
                q.isEmpty() || f.name.lowercase().contains(q) ||
                    runCatching { f.readText().lowercase().contains(q) }.getOrDefault(false)
            }
            .sortedBy { it.name.lowercase() }
    }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp).testTag("dev_studio_app"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Workspace header
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("EXPLORER" to "Projects & Files", "EDITOR" to "LT Code Editor", "VIEWER" to "JSON/XML/MD Viewer").forEach { (k, lbl) ->
                FilterChip(selected = mode == k, onClick = { mode = k }, label = { Text(lbl) })
            }
        }
        Text(
            "Lightweight workspace for HTML, CSS, JS, JSON, XML, Markdown & TXT (no native Gradle/APK compiler inside app).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when (mode) {
            "EDITOR" -> {
                // Directly reuses the existing LT Code Editor module — zero duplicate code!
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    CodeEditorApp(onToast = onToast, onLogActivity = onLogActivity)
                }
            }
            "VIEWER" -> {
                val f = selectedFile ?: projectFiles.firstOrNull()
                if (f == null) {
                    Text("Select a JSON, XML, or Markdown file from Explorer to preview.", style = MaterialTheme.typography.bodySmall)
                } else {
                    val raw = remember(f, refreshTick) { runCatching { f.readText() }.getOrDefault("") }
                    val ext = f.extension.lowercase()
                    val formatted = remember(raw, ext) {
                        when (ext) {
                            "json" -> runCatching { JSONObject(raw).toString(2) }.getOrElse {
                                runCatching { JSONArray(raw).toString(2) }.getOrDefault(raw)
                            }
                            "md", "markdown" -> raw.lines().joinToString("\n") { l ->
                                when {
                                    l.startsWith("### ") -> "   ▪ ${l.drop(4)}"
                                    l.startsWith("## ") -> "  ▸ ${l.drop(3)}"
                                    l.startsWith("# ") -> "■ ${l.drop(2).uppercase()}"
                                    else -> l
                                }
                            }
                            "xml", "html" -> raw.replace("><", ">\n<")
                            else -> raw
                        }
                    }
                    Text("Previewing: ${f.name} (${ext.uppercase()})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        Text(
                            formatted,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
                        )
                    }
                }
            }
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showNewProjectDialog = true }) {
                        Icon(Icons.Rounded.CreateNewFolder, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("New Project")
                    }
                    if (activeProject != null) {
                        OutlinedButton(onClick = { showNewFileDialog = true }) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp)); Text("New File")
                        }
                    }
                }

                if (devProjects.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        devProjects.forEach { p ->
                            FilterChip(
                                selected = activeProject?.id == p.id,
                                onClick = { activeProject = p; selectedFile = null; refreshTick++ },
                                leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) },
                                label = { Text(p.name) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = searchInProject,
                    onValueChange = { searchInProject = it },
                    placeholder = { Text("Search files & contents in project...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (projectFiles.isEmpty()) {
                        item {
                            Text(
                                if (activeProject == null) "Create a project template (HTML, JSON, XML, or Markdown) to start."
                                else "No matching files in ${activeProject?.name}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(projectFiles, key = { it.absolutePath }) { file ->
                            Surface(
                                onClick = { selectedFile = file; mode = "VIEWER" },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (selectedFile?.absolutePath == file.absolutePath) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Description, null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(LtWorkspaceFiles.formatBytes(file.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { renameTarget = file }) { Icon(Icons.Rounded.Edit, "Rename", modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { deleteTarget = file }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp)) }
                                    IconButton(onClick = { mode = "EDITOR" }) { Icon(Icons.Rounded.Code, "Open editor", modifier = Modifier.size(18.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        var name by remember { mutableStateOf("") }
        var tpl by remember { mutableStateOf("HTML") }
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            title = { Text("Create Dev Project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project name") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HTML", "JSON", "XML", "MD").forEach { t ->
                            FilterChip(selected = tpl == t, onClick = { tpl = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val safeName = name.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "project_${System.currentTimeMillis() % 1000}" }
                    val dir = createDevProjectTemplate(context, safeName, tpl)
                    val entity = StudioProjectEntity(UUID.randomUUID().toString(), "DEV", safeName, dir.absolutePath, tpl)
                    onUpsertProject(entity)
                    activeProject = entity
                    refreshTick++
                    showNewProjectDialog = false
                    onToast("Created $tpl project \"$safeName\"")
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewProjectDialog = false }) { Text("Cancel") } },
        )
    }

    if (showNewFileDialog && projectRoot != null) {
        var fileName by remember { mutableStateOf("notes.md") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create File") },
            text = { OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("Filename (e.g. app.js, data.json)") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    val safe = fileName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "untitled.txt" }
                    File(projectRoot, safe).writeText("// $safe\n")
                    refreshTick++
                    showNewFileDialog = false
                    onToast("Created $safe")
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") } },
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename File") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    val safe = newName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
                    if (safe.isNotEmpty()) { target.renameTo(File(target.parentFile, safe)); refreshTick++ }
                    renameTarget = null
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This deletes the project file from local workspace storage.") },
            confirmButton = {
                Button(onClick = { target.delete(); refreshTick++; deleteTarget = null; onToast("Deleted ${target.name}") }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
}

private fun createDevProjectTemplate(context: Context, name: String, template: String): File {
    val dir = File(File(LtWorkspaceFiles.rootDir(context), "Projects"), name).apply { mkdirs() }
    when (template) {
        "JSON" -> File(dir, "config.json").writeText("""{"project":"$name","version":"1.0.0","offline":true}""")
        "XML" -> File(dir, "layout.xml").writeText("""<screen name="$name"><title>LT Dev Studio</title></screen>""")
        "MD" -> File(dir, "README.md").writeText("""# $name\n\n## Overview\nCreated in LT Dev Studio.\n""")
        else -> {
            File(dir, "index.html").writeText("<!DOCTYPE html><html><head><title>$name</title></head><body><h1>$name</h1></body></html>")
            File(dir, "style.css").writeText("body { font-family: sans-serif; padding: 16px; }")
            File(dir, "app.js").writeText("console.log('Loaded $name');")
        }
    }
    return dir
}
