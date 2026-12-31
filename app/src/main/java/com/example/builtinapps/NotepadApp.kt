package com.example.builtinapps

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.datastore.NoteItem
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.UUID

@Composable
fun NotepadApp(
    notes: List<NoteItem>,
    onSaveNote: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onOpenUrlInBrowser: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var activeNoteId by remember(notes) { mutableStateOf(notes.firstOrNull()?.id ?: "") }
    val activeNote = notes.firstOrNull { it.id == activeNoteId }

    var titleText by remember(activeNoteId) { mutableStateOf(activeNote?.title ?: "Untitled Note") }
    var bodyText by remember(activeNoteId) { mutableStateOf(activeNote?.content ?: "") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val wordCount = remember(bodyText) {
        bodyText.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }
    val detectedUrl = remember(bodyText) {
        Regex("https?://[^\\s]+").find(bodyText)?.value
    }

    Column(modifier = Modifier.fillMaxSize().testTag("notepad_app")) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = {
                val id = UUID.randomUUID().toString()
                val newNote = NoteItem(id, "Untitled ${notes.size + 1}", "", System.currentTimeMillis())
                onSaveNote(newNote)
                activeNoteId = id
                titleText = newNote.title
                bodyText = ""
            }) {
                Icon(Icons.Rounded.Add, "New note")
            }
            IconButton(onClick = {
                val id = activeNoteId.ifBlank { UUID.randomUUID().toString() }
                onSaveNote(
                    NoteItem(
                        id = id,
                        title = titleText.ifBlank { "Untitled Note" },
                        content = bodyText,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                )
                activeNoteId = id
                onToast("Note saved locally")
            }) {
                Icon(Icons.Rounded.Save, "Save note", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, titleText)
                    putExtra(Intent.EXTRA_TEXT, "$titleText\n\n$bodyText")
                }
                context.startActivity(Intent.createChooser(share, "Share note"))
            }) {
                Icon(Icons.Rounded.Share, "Share note")
            }
            Spacer(Modifier.weight(1f))
            if (activeNote != null) {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Rounded.DeleteOutline, "Delete note")
                }
            }
        }

        // Open note tabs
        if (notes.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(notes, key = { it.id }) { note ->
                    FilterChip(
                        selected = note.id == activeNoteId,
                        onClick = {
                            activeNoteId = note.id
                            titleText = note.title
                            bodyText = note.content
                        },
                        label = { Text(note.title.take(18)) },
                    )
                }
            }
        }

        OutlinedTextField(
            value = titleText,
            onValueChange = { titleText = it },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )

        OutlinedTextField(
            value = bodyText,
            onValueChange = { bodyText = it },
            placeholder = { Text("Start typing your note...") },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        )

        HorizontalDivider(modifier = Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Words: $wordCount  •  Chars: ${bodyText.length}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (detectedUrl != null) {
                TextButton(onClick = { onOpenUrlInBrowser(detectedUrl) }) {
                    Icon(Icons.Rounded.Public, null, modifier = Modifier.padding(end = 4.dp))
                    Text("Open link in LT Browser", style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Text(
                    text = "Local UTF-8",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showDeleteConfirm && activeNote != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Note") },
            text = { Text("Delete \"${activeNote.title}\"?") },
            confirmButton = {
                Button(onClick = {
                    val toDelete = activeNote.id
                    onDeleteNote(toDelete)
                    val remaining = notes.filterNot { it.id == toDelete }
                    activeNoteId = remaining.firstOrNull()?.id ?: ""
                    titleText = remaining.firstOrNull()?.title ?: "Untitled Note"
                    bodyText = remaining.firstOrNull()?.content ?: ""
                    showDeleteConfirm = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }
}
