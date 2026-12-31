package com.example.education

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.ExamEntity
import com.example.database.FlashcardEntity
import com.example.database.FormulaEntryEntity
import com.example.database.QuizRecordEntity
import com.example.database.StudySessionEntity
import com.example.database.VocabEntryEntity
import com.example.ui.theme.FluentDanger
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private enum class EduTab(val label: String) {
    DASHBOARD("Dashboard"),
    FLASHCARDS("Flashcards"),
    QUIZ("Quiz Maker"),
    VOCAB("Dictionary"),
    FORMULAS("Formulas"),
    TIMER("Study Timer"),
    EXAMS("Exams"),
    HANDWRITING("Handwriting"),
}

@Composable
fun EducationCenterApp(
    flashcards: List<FlashcardEntity>,
    quizzes: List<QuizRecordEntity>,
    vocab: List<VocabEntryEntity>,
    formulas: List<FormulaEntryEntity>,
    studySessions: List<StudySessionEntity>,
    exams: List<ExamEntity>,
    onUpsertFlashcard: (FlashcardEntity) -> Unit,
    onDeleteFlashcard: (String) -> Unit,
    onUpsertQuiz: (QuizRecordEntity) -> Unit,
    onDeleteQuiz: (String) -> Unit,
    onUpsertVocab: (VocabEntryEntity) -> Unit,
    onDeleteVocab: (String) -> Unit,
    onUpsertFormula: (FormulaEntryEntity) -> Unit,
    onDeleteCustomFormula: (String) -> Unit,
    onInsertStudySession: (StudySessionEntity) -> Unit,
    onUpsertExam: (ExamEntity) -> Unit,
    onDeleteExam: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var tab by remember { mutableStateOf(EduTab.DASHBOARD) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text("LT Education Center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Offline-first study suite — no mandatory login or paid AI required.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EduTab.entries.forEach { t ->
                FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(t.label, style = MaterialTheme.typography.labelSmall) })
            }
        }
        Spacer(Modifier.height(8.dp))
        when (tab) {
            EduTab.DASHBOARD -> EduDashboardTab(flashcards, quizzes, vocab, studySessions, exams) { tab = it }
            EduTab.FLASHCARDS -> EduFlashcardsTab(flashcards, onUpsertFlashcard, onDeleteFlashcard, onToast)
            EduTab.QUIZ -> EduQuizTab(quizzes, onUpsertQuiz, onDeleteQuiz, onToast)
            EduTab.VOCAB -> EduVocabTab(vocab, onUpsertVocab, onDeleteVocab, onToast)
            EduTab.FORMULAS -> EduFormulasTab(formulas, onUpsertFormula, onDeleteCustomFormula, onToast)
            EduTab.TIMER -> EduStudyTimerTab(studySessions, onInsertStudySession, onToast)
            EduTab.EXAMS -> EduExamsTab(exams, onUpsertExam, onDeleteExam, onToast)
            EduTab.HANDWRITING -> EduHandwritingTab(onToast)
        }
    }
}

@Composable
private fun EduDashboardTab(
    flashcards: List<FlashcardEntity>,
    quizzes: List<QuizRecordEntity>,
    vocab: List<VocabEntryEntity>,
    sessions: List<StudySessionEntity>,
    exams: List<ExamEntity>,
    onGo: (EduTab) -> Unit,
) {
    val dueCards = flashcards.count { it.nextReviewMillis <= System.currentTimeMillis() }
    val totalStudyMin = sessions.filter { it.completed }.sumOf { it.durationMinutes }
    val mastered = vocab.count { it.mastered }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Due Cards", "$dueCards", Modifier.weight(1f)) { onGo(EduTab.FLASHCARDS) }
                StatTile("Study Time", "${totalStudyMin}m", Modifier.weight(1f)) { onGo(EduTab.TIMER) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Quizzes", "${quizzes.size}", Modifier.weight(1f)) { onGo(EduTab.QUIZ) }
                StatTile("Vocab Mastered", "$mastered/${vocab.size}", Modifier.weight(1f)) { onGo(EduTab.VOCAB) }
            }
        }
        if (exams.isNotEmpty()) {
            item { Text("Upcoming Exams", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
            items(exams.take(5), key = { it.id }) { ex ->
                val days = EducationLogic.daysUntilIso(ex.examDateIso)
                Card(Modifier.fillMaxWidth().clickable { onGo(EduTab.EXAMS) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${ex.subject}: ${ex.title}", style = MaterialTheme.typography.titleSmall)
                            Text(ex.examDateIso, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if (days != null) (if (days >= 0) "${days}d left" else "Past") else "", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item { Text("Recent Study Sessions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
        if (sessions.isEmpty()) {
            item { Text("No study sessions logged yet. Start one in Study Timer!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(sessions.take(6), key = { it.id }) { s ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp)) {
                        Text(s.subject, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("${s.durationMinutes}m • ${s.dateIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.clickable { onClick() }) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EduFlashcardsTab(
    cards: List<FlashcardEntity>,
    onUpsert: (FlashcardEntity) -> Unit,
    onDelete: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var reviewCard by remember { mutableStateOf<FlashcardEntity?>(null) }
    var showBack by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { showAdd = true }) {
                Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("New Card")
            }
            val nextDue = cards.firstOrNull { it.nextReviewMillis <= System.currentTimeMillis() } ?: cards.firstOrNull()
            if (nextDue != null) {
                OutlinedButton(onClick = { reviewCard = nextDue; showBack = false }) { Text("Review Now") }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(cards, key = { it.id }) { c ->
                Card(Modifier.fillMaxWidth().clickable { reviewCard = c; showBack = false }) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.front, style = MaterialTheme.typography.titleSmall)
                            Text("${c.deck} • Interval: ${c.intervalDays}d • Reps: ${c.repetitions}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDelete(c.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete card", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    reviewCard?.let { c ->
        AlertDialog(
            onDismissRequest = { reviewCard = null },
            title = { Text(c.deck) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(c.front, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (showBack) {
                        Text(c.back, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        OutlinedButton(onClick = { showBack = true }) { Text("Show Answer") }
                    }
                }
            },
            confirmButton = {
                if (showBack) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            val next = EducationLogic.scheduleSm2(c.easeFactor, c.intervalDays, c.repetitions, 1)
                            onUpsert(c.copy(easeFactor = next.easeFactor, intervalDays = next.intervalDays, repetitions = next.repetitions, nextReviewMillis = next.nextReviewMillis))
                            reviewCard = null; onToast("Scheduled in ${next.intervalDays}d")
                        }) { Text("Again") }
                        Button(onClick = {
                            val next = EducationLogic.scheduleSm2(c.easeFactor, c.intervalDays, c.repetitions, 4)
                            onUpsert(c.copy(easeFactor = next.easeFactor, intervalDays = next.intervalDays, repetitions = next.repetitions, nextReviewMillis = next.nextReviewMillis))
                            reviewCard = null; onToast("Good! Next review in ${next.intervalDays}d")
                        }) { Text("Known") }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { reviewCard = null }) { Text("Close") } },
        )
    }

    if (showAdd) {
        var deck by remember { mutableStateOf("General") }
        var front by remember { mutableStateOf("") }
        var back by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Create Flashcard") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(deck, { deck = it }, label = { Text("Deck / Subject") }, singleLine = true)
                    OutlinedTextField(front, { front = it }, label = { Text("Front (Question)") })
                    OutlinedTextField(back, { back = it }, label = { Text("Back (Answer)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (front.isNotBlank() && back.isNotBlank()) {
                        onUpsert(FlashcardEntity(UUID.randomUUID().toString(), deck.ifBlank { "General" }, deck.ifBlank { "General" }, front.trim(), back.trim()))
                        showAdd = false; onToast("Flashcard saved")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EduQuizTab(
    quizzes: List<QuizRecordEntity>,
    onUpsert: (QuizRecordEntity) -> Unit,
    onDelete: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    var activeQuiz by remember { mutableStateOf<QuizRecordEntity?>(null) }
    var currentQIdx by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var answerInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { showCreate = true }) {
            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Create Quiz")
        }
        if (activeQuiz != null) {
            val qz = activeQuiz!!
            val arr = remember(qz) { runCatching { JSONArray(qz.questionsJson) }.getOrDefault(JSONArray()) }
            if (currentQIdx < arr.length()) {
                val obj = arr.getJSONObject(currentQIdx)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${qz.title} • Q${currentQIdx + 1}/${arr.length()}", style = MaterialTheme.typography.labelSmall)
                        Text(obj.optString("q"), style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(answerInput, { answerInput = it }, label = { Text("Your Answer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val expected = obj.optString("a").trim()
                                val correct = answerInput.trim().equals(expected, ignoreCase = true)
                                if (correct) score++
                                onToast(if (correct) "Correct!" else "Answer: $expected")
                                answerInput = ""
                                currentQIdx++
                                if (currentQIdx >= arr.length()) {
                                    onUpsert(qz.copy(lastScore = score, totalQuestions = arr.length(), takenAtMillis = System.currentTimeMillis()))
                                }
                            }) { Text("Submit") }
                            TextButton(onClick = { activeQuiz = null }) { Text("Exit") }
                        }
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Quiz Complete: $score / ${arr.length()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Button(onClick = { activeQuiz = null }) { Text("Done") }
                    }
                }
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quizzes, key = { it.id }) { q ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(q.title, style = MaterialTheme.typography.titleSmall)
                            val scoreTxt = if (q.lastScore >= 0) "Last: ${q.lastScore}/${q.totalQuestions}" else "Not taken yet"
                            Text("${q.subject} • ${q.totalQuestions} Q • $scoreTxt", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { activeQuiz = q; currentQIdx = 0; score = 0; answerInput = "" }) { Text("Start") }
                        IconButton(onClick = { onDelete(q.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("General") }
        var q1 by remember { mutableStateOf("") }
        var a1 by remember { mutableStateOf("") }
        var q2 by remember { mutableStateOf("") }
        var a2 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Short-Answer Quiz") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Quiz Title") }, singleLine = true)
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(q1, { q1 = it }, label = { Text("Question 1") }, singleLine = true)
                    OutlinedTextField(a1, { a1 = it }, label = { Text("Answer 1") }, singleLine = true)
                    OutlinedTextField(q2, { q2 = it }, label = { Text("Question 2 (optional)") }, singleLine = true)
                    OutlinedTextField(a2, { a2 = it }, label = { Text("Answer 2 (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && q1.isNotBlank() && a1.isNotBlank()) {
                        val arr = JSONArray()
                        arr.put(JSONObject().put("q", q1.trim()).put("a", a1.trim()))
                        if (q2.isNotBlank() && a2.isNotBlank()) arr.put(JSONObject().put("q", q2.trim()).put("a", a2.trim()))
                        onUpsert(QuizRecordEntity(UUID.randomUUID().toString(), title.trim(), subject.ifBlank { "General" }, arr.toString(), totalQuestions = arr.length()))
                        showCreate = false; onToast("Quiz saved")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EduVocabTab(
    vocab: List<VocabEntryEntity>,
    onUpsert: (VocabEntryEntity) -> Unit,
    onDelete: (String) -> Unit,
    onToast: (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(search, { search = it }, label = { Text("Search offline dictionary") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(onClick = { showAdd = true }) { Text("Add") }
        }
        val filtered = vocab.filter { search.isBlank() || it.word.contains(search, true) || it.meaning.contains(search, true) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.id }) { v ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${v.word} (${v.partOfSpeech})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(v.meaning, style = MaterialTheme.typography.bodySmall)
                            if (v.exampleSentence.isNotBlank()) Text("\"${v.exampleSentence}\"", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onUpsert(v.copy(isFavorite = !v.isFavorite)) }) {
                            Icon(if (v.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline, "Favorite", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(v.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var word by remember { mutableStateOf("") }
        var pos by remember { mutableStateOf("noun") }
        var meaning by remember { mutableStateOf("") }
        var example by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Vocabulary Word") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(word, { word = it }, label = { Text("Word") }, singleLine = true)
                    OutlinedTextField(pos, { pos = it }, label = { Text("Part of speech") }, singleLine = true)
                    OutlinedTextField(meaning, { meaning = it }, label = { Text("Meaning") })
                    OutlinedTextField(example, { example = it }, label = { Text("Example sentence") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (word.isNotBlank() && meaning.isNotBlank()) {
                        onUpsert(VocabEntryEntity(UUID.randomUUID().toString(), word.trim(), pos.ifBlank { "word" }, meaning.trim(), example.trim()))
                        showAdd = false; onToast("Word added")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}
