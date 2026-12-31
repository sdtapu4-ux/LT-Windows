package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

// ==================== COMMUNICATION SUITE ====================
@Entity(tableName = "mail_accounts")
data class MailAccountEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val emailAddress: String,
    val imapHost: String,
    val imapPort: Int = 993,
    val smtpHost: String,
    val smtpPort: Int = 465,
    val username: String,
    /** Encrypted with AndroidKeyStore AES-256-GCM via VaultCrypto. */
    val encryptedPasswordBase64: String,
    val passwordIvBase64: String,
    val useSsl: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "mail_messages")
data class MailMessageEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val folder: String, // INBOX, SENT, DRAFTS, ARCHIVE, TRASH
    val fromAddress: String,
    val toAddress: String,
    val ccAddress: String = "",
    val subject: String,
    val body: String,
    val isRead: Boolean = true,
    val attachmentNamesJson: String = "[]",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "local_contacts")
data class LocalContactEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val groupName: String = "General",
    val notes: String = "",
    val isFavorite: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "meetings")
data class MeetingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dateIso: String,
    val timeLabel: String,
    val agenda: String = "",
    val notes: String = "",
    val meetingUrl: String = "",
    val reminderEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

// ==================== MEDIA, SCREENSHOT & FILE UTILITIES ====================
@Entity(tableName = "media_projects")
data class MediaProjectEntity(
    @PrimaryKey val id: String,
    val studioType: String, // PHOTO, VIDEO, AUDIO, GIF, SCREEN_RECORD
    val title: String,
    val sourceUri: String = "",
    val outputPath: String = "",
    val metaSummary: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "screenshot_records")
data class ScreenshotRecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val folderName: String = "General",
    val filePath: String,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val sizeBytes: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "archive_history")
data class ArchiveHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operation: String, // CREATE, EXTRACT, GZIP, GUNZIP
    val archiveName: String,
    val entryCount: Int = 0,
    val sizeBytes: Long = 0L,
    val status: String = "SUCCESS",
    val detail: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "file_comparisons")
data class FileComparisonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val leftName: String,
    val rightName: String,
    val comparisonType: String, // BINARY, SHA256, TEXT, FOLDER
    val identical: Boolean,
    val leftSha256: String = "",
    val rightSha256: String = "",
    val summary: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

// ==================== EDUCATION CENTER ====================
@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val deck: String,
    val subject: String,
    val front: String,
    val back: String,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val nextReviewMillis: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quiz_records")
data class QuizRecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val questionsJson: String,
    val lastScore: Int = -1,
    val totalQuestions: Int = 0,
    val takenAtMillis: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "vocab_entries")
data class VocabEntryEntity(
    @PrimaryKey val id: String,
    val word: String,
    val partOfSpeech: String = "noun",
    val meaning: String,
    val exampleSentence: String = "",
    val isFavorite: Boolean = false,
    val mastered: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "formula_entries")
data class FormulaEntryEntity(
    @PrimaryKey val id: String,
    val category: String, // Math, Physics, Chemistry, CS
    val title: String,
    val expression: String,
    val description: String = "",
    val units: String = "",
    val isFavorite: Boolean = false,
    val isBuiltIn: Boolean = false,
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val durationMinutes: Int,
    val completed: Boolean = true,
    val dateIso: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val title: String,
    val examDateIso: String,
    val chaptersJson: String = "[]",
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

// ==================== SMART AUTOMATION & WORKFLOW BUILDER ====================
@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val triggerType: String, // MANUAL, TIME, DATE, BATTERY_LOW, NETWORK_CONNECTED, MODULE_OPEN
    val triggerValue: String = "",
    val conditionType: String = "NONE", // NONE, TIME_WINDOW, BATTERY_MIN, REQUIRE_CONFIRM, NETWORK_REQUIRED
    val conditionValue: String = "",
    val actionType: String, // OPEN_MODULE, SHOW_NOTIFICATION, SET_THEME, CREATE_REMINDER, START_TIMER, DESKTOP_MESSAGE
    val actionValue: String = "",
    val enabled: Boolean = false,
    val lastRunMillis: Long = 0L,
    val lastStatus: String = "Never run",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "automation_logs")
data class AutomationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleName: String,
    val status: String, // SUCCESS, SKIPPED, FAILED
    val detail: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "workflows")
data class WorkflowEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val nodesJson: String,
    val enabled: Boolean = false,
    val isTemplate: Boolean = false,
    val lastRunMillis: Long = 0L,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "workflow_logs")
data class WorkflowLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workflowName: String,
    val status: String, // SUCCESS, CANCELLED, FAILED
    val summary: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)
