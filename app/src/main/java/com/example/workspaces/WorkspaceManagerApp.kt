package com.example.workspaces

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.database.WorkspaceEntity
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.LocalAcrylicColors

@Composable
fun WorkspaceManagerApp(
    workspaces: List<WorkspaceEntity>,
    activeWorkspaceId: String,
    onApplyWorkspace: (WorkspaceEntity) -> Unit,
    onSaveCurrentAsWorkspace: (name: String, description: String) -> Unit,
    onRenameWorkspace: (WorkspaceEntity, String, String) -> Unit,
    onUpdateWorkspaceNotes: (WorkspaceEntity, String) -> Unit,
    onSaveSnapshotToWorkspace: (WorkspaceEntity) -> Unit,
    onDeleteCustomWorkspace: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingWorkspace by remember { mutableStateOf<WorkspaceEntity?>(null) }
    var notesWorkspace by remember { mutableStateOf<WorkspaceEntity?>(null) }
    var deletingWorkspace by remember { mutableStateOf<WorkspaceEntity?>(null) }

    Column(modifier = modifier.fillMaxSize().padding(14.dp)) {
        // Honest explanation banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, acrylic.panelBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Info, contentDescription = "Info", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Launcher workspaces switch themes, wallpapers, taskbar layout & notes instantly. These are local launcher environments — not Android multi-user accounts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${workspaces.size} Workspaces",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Button(
                onClick = { showCreateDialog = true },
                modifier = Modifier.height(48.dp).testTag("workspace_create_btn"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create workspace", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Current")
            }
        }

        Spacer(Modifier.height(10.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(workspaces, key = { it.id }) { ws ->
                val isActive = ws.id == activeWorkspaceId
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else acrylic.panelBackground,
                    ),
                    border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) MaterialTheme.colorScheme.primary else acrylic.panelBorder),
                    modifier = Modifier.fillMaxWidth().testTag("workspace_card_${ws.id}"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.Workspaces,
                                contentDescription = ws.name,
                                tint = if (isActive) FluentSuccess else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ws.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    ws.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (ws.isBuiltIn) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                ) {
                                    Text(
                                        "Built-in",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Theme: ${ws.themeMode} • Accent: ${ws.accentPreset} • Taskbar: ${ws.taskbarAlignment}${if (ws.taskbarAutoHide) " (Auto-hide)" else ""} • Opacity: ${(ws.windowOpacity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (ws.workspaceNotes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Note: ${ws.workspaceNotes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (isActive) {
                                FilledTonalButton(
                                    onClick = { onSaveSnapshotToWorkspace(ws) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("workspace_snapshot_${ws.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = "Save layout snapshot", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Update Layout", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            } else {
                                Button(
                                    onClick = { onApplyWorkspace(ws) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("workspace_apply_${ws.id}"),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = "Switch workspace", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Switch", maxLines = 1)
                                }
                            }
                            IconButton(
                                onClick = { notesWorkspace = ws },
                                modifier = Modifier.testTag("workspace_notes_${ws.id}"),
                            ) {
                                Icon(Icons.Rounded.Notes, contentDescription = "Workspace notes")
                            }
                            IconButton(
                                onClick = { editingWorkspace = ws },
                                modifier = Modifier.testTag("workspace_edit_${ws.id}"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename workspace")
                            }
                            if (!ws.isBuiltIn) {
                                IconButton(
                                    onClick = { deletingWorkspace = ws },
                                    modifier = Modifier.testTag("workspace_delete_${ws.id}"),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete workspace", tint = FluentDanger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Save Current Layout as Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Workspace name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("workspace_name_input"),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveCurrentAsWorkspace(name.trim(), desc.trim().ifBlank { "Custom launcher workspace" })
                            showCreateDialog = false
                        }
                    },
                    modifier = Modifier.testTag("workspace_confirm_create_btn"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            },
        )
    }

    editingWorkspace?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        var desc by remember(target.id) { mutableStateOf(target.description) }
        AlertDialog(
            onDismissRequest = { editingWorkspace = null },
            title = { Text("Edit Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) onRenameWorkspace(target, name.trim(), desc.trim())
                    editingWorkspace = null
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { editingWorkspace = null }) { Text("Cancel") } },
        )
    }

    notesWorkspace?.let { target ->
        var noteText by remember(target.id) { mutableStateOf(target.workspaceNotes) }
        AlertDialog(
            onDismissRequest = { notesWorkspace = null },
            title = { Text("${target.name} Notes") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Quick notes for this workspace") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateWorkspaceNotes(target, noteText.trim())
                    notesWorkspace = null
                }) { Text("Save Notes") }
            },
            dismissButton = { TextButton(onClick = { notesWorkspace = null }) { Text("Cancel") } },
        )
    }

    deletingWorkspace?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingWorkspace = null },
            title = { Text("Delete Workspace?") },
            text = { Text("Remove custom workspace \"${target.name}\"? Your installed apps and files are untouched.") },
            confirmButton = {
                OutlinedButton(onClick = {
                    onDeleteCustomWorkspace(target.id)
                    deletingWorkspace = null
                }) { Text("Delete", color = FluentDanger) }
            },
            dismissButton = { TextButton(onClick = { deletingWorkspace = null }) { Text("Cancel") } },
        )
    }
}
