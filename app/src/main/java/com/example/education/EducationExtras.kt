package com.example.education

import android.graphics.Bitmap
import android.graphics.Canvas as ACanvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Path as APath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MediaUtils
import com.example.database.ExamEntity
import com.example.database.FormulaEntryEntity
import com.example.database.StudySessionEntity
import com.example.ui.theme.FluentDanger
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun EduFormulasTab(
    formulas: List<FormulaEntryEntity>,
    onUpsert: (FormulaEntryEntity) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var category by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Math", "Physics", "Chemistry", "CS").forEach { c ->
                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, style = MaterialTheme.typography.labelSmall) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(search, { search = it }, label = { Text("Search formulas") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { showAdd = true }) { Text("Add") }
        }
        val shown = formulas.filter {
            (category == "All" || it.category == category) &&
                (search.isBlank() || it.title.contains(search, true) || it.expression.contains(search, true))
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(shown, key = { it.id }) { f ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${f.title} • ${f.category}", style = MaterialTheme.typography.titleSmall)
                            Text(f.expression, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                            if (f.description.isNotBlank()) Text("${f.description}${if (f.units.isNotBlank()) " [${f.units}]" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onUpsert(f.copy(isFavorite = !f.isFavorite)) }) {
                            Icon(if (f.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline, "Favorite", modifier = Modifier.size(18.dp))
                        }
                        if (!f.isBuiltIn) {
                            IconButton(onClick = { onDeleteCustom(f.id) }) {
                                Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var cat by remember { mutableStateOf("Math") }
        var title by remember { mutableStateOf("") }
        var expr by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Custom Formula") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(cat, { cat = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(expr, { expr = it }, label = { Text("Formula Expression") }, singleLine = true)
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && expr.isNotBlank()) {
                        onUpsert(FormulaEntryEntity(UUID.randomUUID().toString(), cat.ifBlank { "Math" }, title.trim(), expr.trim(), desc.trim(), isBuiltIn = false))
                        showAdd = false; onToast("Formula saved")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun EduStudyTimerTab(
    sessions: List<StudySessionEntity>,
    onInsertSession: (StudySessionEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    var subject by remember { mutableStateOf("Mathematics") }
    var targetMin by remember { mutableIntStateOf(25) }
    var remainingSec by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSec > 0) {
            delay(1000L)
            remainingSec--
        }
        if (isRunning && remainingSec == 0) {
            isRunning = false
            val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            onInsertSession(StudySessionEntity(subject = subject.ifBlank { "Study" }, durationMinutes = targetMin, completed = true, dateIso = dateIso))
            onToast("Completed ${targetMin}m study session!")
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("%02d:%02d".format(remainingSec / 60, remainingSec % 60), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 45, 60).forEach { m ->
                        FilterChip(selected = targetMin == m, enabled = !isRunning, onClick = { targetMin = m; remainingSec = m * 60 }, label = { Text("${m}m") })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { isRunning = !isRunning }) { Text(if (isRunning) "Pause" else "Start") }
                    OutlinedButton(onClick = { isRunning = false; remainingSec = targetMin * 60 }) { Text("Reset") }
                    OutlinedButton(onClick = {
                        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        onInsertSession(StudySessionEntity(subject = subject.ifBlank { "Study" }, durationMinutes = targetMin, completed = true, dateIso = dateIso))
                        onToast("Logged ${targetMin}m session")
                    }) { Text("Log Now") }
                }
            }
        }
        Text("Total logged: ${sessions.sumOf { it.durationMinutes }} min across ${sessions.size} session(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EduExamsTab(
    exams: List<ExamEntity>,
    onUpsert: (ExamEntity) -> Unit,
    onDelete: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { showAdd = true }) {
            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Add Exam")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(exams, key = { it.id }) { ex ->
                val days = EducationLogic.daysUntilIso(ex.examDateIso)
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${ex.subject}: ${ex.title}", style = MaterialTheme.typography.titleSmall)
                            Text("${ex.examDateIso} • ${if (days != null) (if (days >= 0) "$days days remaining" else "Completed") else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            if (ex.notes.isNotBlank()) Text(ex.notes, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDelete(ex.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete exam", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var subject by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var dateIso by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Exam") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(title, { title = it }, label = { Text("Exam Title") }, singleLine = true)
                    OutlinedTextField(dateIso, { dateIso = it }, label = { Text("Date (yyyy-MM-dd)") }, singleLine = true)
                    OutlinedTextField(notes, { notes = it }, label = { Text("Chapters / Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.isNotBlank() && title.isNotBlank()) {
                        onUpsert(ExamEntity(UUID.randomUUID().toString(), subject.trim(), title.trim(), dateIso.trim(), notes = notes.trim()))
                        showAdd = false; onToast("Exam saved")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

private data class HandwritingStroke(val pts: List<Offset>, val color: Int, val width: Float)

@Composable
fun EduHandwritingTab(onToast: (String) -> Unit) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<HandwritingStroke>() }
    var activePts by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var inkColor by remember { mutableIntStateOf(AColor.BLACK) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = inkColor == AColor.BLACK, onClick = { inkColor = AColor.BLACK }, label = { Text("Black") })
            FilterChip(selected = inkColor == AColor.BLUE, onClick = { inkColor = AColor.BLUE }, label = { Text("Blue") })
            FilterChip(selected = inkColor == AColor.WHITE, onClick = { inkColor = AColor.WHITE }, label = { Text("Eraser") })
            IconButton(enabled = strokes.isNotEmpty(), onClick = { strokes.removeAt(strokes.lastIndex) }) {
                Icon(Icons.Rounded.Undo, "Undo", modifier = Modifier.size(18.dp))
            }
            OutlinedButton(onClick = { strokes.clear() }) { Text("Clear", style = MaterialTheme.typography.labelSmall) }
            Button(onClick = {
                val bmp = Bitmap.createBitmap(800, 500, Bitmap.Config.ARGB_8888)
                val c = ACanvas(bmp).apply { drawColor(AColor.WHITE) }
                strokes.forEach { s ->
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = s.color; strokeWidth = s.width; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
                    }
                    val path = APath()
                    s.pts.forEachIndexed { i, pt -> if (i == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y) }
                    c.drawPath(path, p)
                }
                val file = MediaUtils.saveBitmapToGalleryOrApp(context, bmp, "LT_Handwriting_${System.currentTimeMillis()}.png", "Handwriting", Bitmap.CompressFormat.PNG, 100)
                bmp.recycle()
                onToast(if (file != null) "Saved ${file.name}" else "Save failed")
            }) { Text("Save", style = MaterialTheme.typography.labelSmall) }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.White, RoundedCornerShape(12.dp))
                .pointerInput(inkColor) {
                    detectDragGestures(
                        onDragStart = { activePts = listOf(it) },
                        onDrag = { ch, _ -> ch.consume(); activePts = activePts + ch.position },
                        onDragEnd = {
                            if (activePts.size > 1) strokes.add(HandwritingStroke(activePts, inkColor, if (inkColor == AColor.WHITE) 24f else 6f))
                            activePts = emptyList()
                        },
                    )
                },
        ) {
            fun draw(st: HandwritingStroke) {
                val p = Path()
                st.pts.forEachIndexed { i, pt -> if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y) }
                drawPath(p, Color(st.color), style = Stroke(st.width, cap = StrokeCap.Round))
            }
            strokes.forEach(::draw)
            if (activePts.size > 1) draw(HandwritingStroke(activePts, inkColor, if (inkColor == AColor.WHITE) 24f else 6f))
        }
    }
}
