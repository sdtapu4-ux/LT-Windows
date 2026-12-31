package com.example.stickynotes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.database.StickyNoteEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

enum class StickyColor(val label: String, val bg: Color, val ink: Color) {
    AMBER("Yellow", Color(0xFFFEF08A), Color(0xFF422006)),
    MINT("Mint", Color(0xFFBBF7D0), Color(0xFF052E16)),
    SKY("Sky", Color(0xFFBAE6FD), Color(0xFF082F49)),
    ROSE("Rose", Color(0xFFFECDD3), Color(0xFF4C0519)),
    LAVENDER("Violet", Color(0xFFDDD6FE), Color(0xFF2E1065)),
}

enum class StickySize(val label: String, val widthDp: Float, val heightDp: Float) {
    SMALL("Small", 148f, 118f),
    MEDIUM("Medium", 184f, 148f),
    LARGE("Large", 224f, 186f),
}

private fun colorForKey(key: String): StickyColor = runCatching { StickyColor.valueOf(key) }.getOrDefault(StickyColor.AMBER)
private fun sizeForKey(key: String): StickySize = runCatching { StickySize.valueOf(key) }.getOrDefault(StickySize.MEDIUM)

@Composable
fun StickyNotesApp(
    notes: List<StickyNoteEntity>,
    onUpsert: (StickyNoteEntity) -> Unit,
    onDelete: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(notes.firstOrNull()?.id) }
    val activeNote = notes.firstOrNull { it.id == editingId }

    val filtered = remember(notes, search) {
        val q = search.trim().lowercase()
        notes.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp).testTag("sticky_notes_app")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search sticky notes...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = {
                val created = StickyNoteEntity(
                    id = UUID.randomUUID().toString(),
                    title = "Sticky Note ${notes.size + 1}",
                    content = "",
                    colorKey = StickyColor.entries[notes.size % StickyColor.entries.size].name,
                    sizeKey = StickySize.MEDIUM.name,
                    isPinnedToDesktop = true,
                    xDp = 24f + (notes.size % 4) * 20f,
                    yDp = 120f + (notes.size % 4) * 24f,
                )
                onUpsert(created)
                editingId = created.id
                onToast("Created sticky note pinned to desktop")
            }) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New")
            }
        }

        Spacer(Modifier.height(10.dp))

        if (activeNote != null) {
            val sc = colorForKey(activeNote.colorKey)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = sc.bg,
                border = BorderStroke(1.dp, sc.ink.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = activeNote.title,
                            onValueChange = { onUpsert(activeNote.copy(title = it, updatedAtMillis = System.currentTimeMillis())) },
                            label = { Text("Title") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onUpsert(activeNote.copy(isPinnedToDesktop = !activeNote.isPinnedToDesktop, updatedAtMillis = System.currentTimeMillis())) }) {
                            Icon(Icons.Rounded.PushPin, "Pin to desktop", tint = if (activeNote.isPinnedToDesktop) sc.ink else sc.ink.copy(alpha = 0.35f))
                        }
                        IconButton(onClick = { onDelete(activeNote.id); editingId = null; onToast("Sticky note deleted") }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = sc.ink)
                        }
                    }
                    OutlinedTextField(
                        value = activeNote.content,
                        onValueChange = { onUpsert(activeNote.copy(content = it, updatedAtMillis = System.currentTimeMillis())) },
                        placeholder = { Text("Write note (auto-saved to Room)...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StickyColor.entries.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(c.bg)
                                    .border(if (activeNote.colorKey == c.name) 2.dp else 1.dp, c.ink.copy(alpha = 0.6f), CircleShape)
                                    .clickable { onUpsert(activeNote.copy(colorKey = c.name, updatedAtMillis = System.currentTimeMillis())) },
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        StickySize.entries.forEach { sz ->
                            FilterChip(
                                selected = activeNote.sizeKey == sz.name,
                                onClick = { onUpsert(activeNote.copy(sizeKey = sz.name, updatedAtMillis = System.currentTimeMillis())) },
                                label = { Text(sz.label) },
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = sc.ink, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Private note", color = sc.ink, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = activeNote.isPrivate,
                            onCheckedChange = { onUpsert(activeNote.copy(isPrivate = it, updatedAtMillis = System.currentTimeMillis())) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Text("All Sticky Notes (${filtered.size})", style = MaterialTheme.typography.titleSmall)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.id }) { note ->
                val sc = colorForKey(note.colorKey)
                val dateStr = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(note.updatedAtMillis))
                Surface(
                    onClick = { editingId = note.id },
                    shape = RoundedCornerShape(10.dp),
                    color = sc.bg,
                    border = BorderStroke(if (editingId == note.id) 2.dp else 1.dp, sc.ink.copy(alpha = if (editingId == note.id) 0.7f else 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(note.title.ifBlank { "Untitled" }, color = sc.ink, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (note.isPrivate) Icon(Icons.Rounded.Lock, "Private", tint = sc.ink, modifier = Modifier.size(14.dp))
                            if (note.isPinnedToDesktop) Icon(Icons.Rounded.PushPin, "Pinned", tint = sc.ink, modifier = Modifier.size(14.dp))
                        }
                        if (note.content.isNotBlank()) {
                            Text(note.content, color = sc.ink.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text(dateStr, color = sc.ink.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopPinnedStickyNote(
    note: StickyNoteEntity,
    containerWidthDp: Float,
    containerHeightDp: Float,
    onMoveCommit: (Float, Float) -> Unit,
    onUnpin: () -> Unit,
    onOpenEditor: () -> Unit,
) {
    val density = LocalDensity.current
    val sc = colorForKey(note.colorKey)
    val sz = sizeForKey(note.sizeKey)
    var ox by remember(note.id, note.xDp) { mutableFloatStateOf(note.xDp) }
    var oy by remember(note.id, note.yDp) { mutableFloatStateOf(note.yDp) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = sc.bg.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, sc.ink.copy(alpha = 0.28f)),
        modifier = Modifier
            .offset {
                with(density) {
                    IntOffset(
                        ox.coerceIn(4f, (containerWidthDp - sz.widthDp).coerceAtLeast(4f)).dp.toPx().roundToInt(),
                        oy.coerceIn(8f, (containerHeightDp - sz.heightDp).coerceAtLeast(8f)).dp.toPx().roundToInt(),
                    )
                }
            }
            .width(sz.widthDp.dp)
            .height(sz.heightDp.dp)
            .shadow(8.dp, RoundedCornerShape(10.dp))
            .pointerInput(note.id, containerWidthDp, containerHeightDp) {
                detectDragGestures(
                    onDragEnd = { onMoveCommit(ox, oy) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        ox = (ox + dragAmount.x / density.density).coerceIn(4f, (containerWidthDp - sz.widthDp).coerceAtLeast(4f))
                        oy = (oy + dragAmount.y / density.density).coerceIn(8f, (containerHeightDp - sz.heightDp).coerceAtLeast(8f))
                    },
                )
            }
            .clickable { onOpenEditor() },
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(note.title.ifBlank { "Note" }, color = sc.ink, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = onUnpin, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, "Unpin sticky note", tint = sc.ink, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                note.content.ifBlank { "Tap to write..." },
                color = sc.ink.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodySmall,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
