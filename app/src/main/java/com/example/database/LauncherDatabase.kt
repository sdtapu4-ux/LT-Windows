package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StickyNoteEntity::class,
        DesktopProfileEntity::class,
        AppUsageEntity::class,
        ActivityLogEntity::class,
        FocusSessionEntity::class,
        NearbyTransferEntity::class,
        OfficeDocumentEntity::class,
        EbookRecordEntity::class,
        AiConversationEntity::class,
        AiMessageEntity::class,
        StudioProjectEntity::class,
        GameFavoriteEntity::class,
        WorkspaceEntity::class,
        DesktopTimelineEntity::class,
        DiagnosticReportEntity::class,
        VaultFileEntity::class,
        BackupRecordEntity::class,
        PlannerTaskEntity::class,
        HabitEntity::class,
        HabitCheckinEntity::class,
        PomodoroSessionEntity::class,
        DesktopWidgetConfigEntity::class,
        WindowLayoutEntity::class,
        DiagramProjectEntity::class,
        MindMapProjectEntity::class,
        LocalServerLogEntity::class,
        MailAccountEntity::class,
        MailMessageEntity::class,
        LocalContactEntity::class,
        MeetingEntity::class,
        MediaProjectEntity::class,
        ScreenshotRecordEntity::class,
        ArchiveHistoryEntity::class,
        FileComparisonEntity::class,
        FlashcardEntity::class,
        QuizRecordEntity::class,
        VocabEntryEntity::class,
        FormulaEntryEntity::class,
        StudySessionEntity::class,
        ExamEntity::class,
        AutomationRuleEntity::class,
        AutomationLogEntity::class,
        WorkflowEntity::class,
        WorkflowLogEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun stickyNoteDao(): StickyNoteDao
    abstract fun desktopProfileDao(): DesktopProfileDao
    abstract fun appUsageDao(): AppUsageDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun nearbyTransferDao(): NearbyTransferDao
    abstract fun officeDocumentDao(): OfficeDocumentDao
    abstract fun ebookRecordDao(): EbookRecordDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun studioProjectDao(): StudioProjectDao
    abstract fun gameFavoriteDao(): GameFavoriteDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun desktopTimelineDao(): DesktopTimelineDao
    abstract fun diagnosticReportDao(): DiagnosticReportDao
    abstract fun vaultFileDao(): VaultFileDao
    abstract fun backupRecordDao(): BackupRecordDao
    abstract fun plannerTaskDao(): PlannerTaskDao
    abstract fun habitDao(): HabitDao
    abstract fun pomodoroSessionDao(): PomodoroSessionDao
    abstract fun desktopWidgetDao(): DesktopWidgetDao
    abstract fun windowLayoutDao(): WindowLayoutDao
    abstract fun diagramProjectDao(): DiagramProjectDao
    abstract fun mindMapProjectDao(): MindMapProjectDao
    abstract fun localServerLogDao(): LocalServerLogDao
    abstract fun mailDao(): MailDao
    abstract fun localContactDao(): LocalContactDao
    abstract fun meetingDao(): MeetingDao
    abstract fun mediaProjectDao(): MediaProjectDao
    abstract fun screenshotRecordDao(): ScreenshotRecordDao
    abstract fun archiveHistoryDao(): ArchiveHistoryDao
    abstract fun fileComparisonDao(): FileComparisonDao
    abstract fun educationDao(): EducationDao
    abstract fun automationDao(): AutomationDao
    abstract fun workflowDao(): WorkflowDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `office_documents` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `docType` TEXT NOT NULL,
                        `contentJson` TEXT NOT NULL,
                        `wordCount` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `ebook_records` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `uriString` TEXT NOT NULL,
                        `format` TEXT NOT NULL,
                        `currentPage` INTEGER NOT NULL,
                        `totalPages` INTEGER NOT NULL,
                        `bookmarksJson` TEXT NOT NULL,
                        `lastReadMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `ai_conversations` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `ai_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `conversationId` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `modeLabel` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `studio_projects` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `studioType` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `folderPath` TEXT NOT NULL,
                        `templateType` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `game_favorites` (
                        `packageName` TEXT NOT NULL PRIMARY KEY,
                        `label` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `lastPlayedMillis` INTEGER NOT NULL,
                        `playCount` INTEGER NOT NULL,
                        `accentHex` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `workspaces` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `isBuiltIn` INTEGER NOT NULL,
                        `themeMode` TEXT NOT NULL,
                        `accentPreset` TEXT NOT NULL,
                        `wallpaperPresetId` TEXT NOT NULL,
                        `iconSize` TEXT NOT NULL,
                        `taskbarAlignment` TEXT NOT NULL,
                        `taskbarAutoHide` INTEGER NOT NULL,
                        `showDesktopClock` INTEGER NOT NULL,
                        `windowOpacity` REAL NOT NULL,
                        `workspaceNotes` TEXT NOT NULL,
                        `pinnedAppsJson` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `desktop_timeline` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `snapshotJson` TEXT,
                        `timestampMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `diagnostic_reports` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `reportText` TEXT NOT NULL,
                        `passedChecks` INTEGER NOT NULL,
                        `totalChecks` INTEGER NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )"""
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `vault_files` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `displayName` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `encryptedFileName` TEXT NOT NULL,
                        `originalSizeBytes` INTEGER NOT NULL,
                        `ivBase64` TEXT NOT NULL,
                        `addedAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `backup_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `sha256Checksum` TEXT NOT NULL,
                        `itemSummary` TEXT NOT NULL,
                        `verified` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `planner_tasks` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `dueDateIso` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `completedAtMillis` INTEGER,
                        `reminderEnabled` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `habits` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `targetDaysPerWeek` INTEGER NOT NULL,
                        `reminderTimeLabel` TEXT NOT NULL,
                        `isPaused` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `habit_checkins` (
                        `habitId` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`habitId`, `dateIso`)
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `pomodoro_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `startedAtMillis` INTEGER NOT NULL,
                        `endedAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `desktop_widgets` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `widgetType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `customText` TEXT NOT NULL,
                        `xDp` REAL NOT NULL,
                        `yDp` REAL NOT NULL,
                        `widthDp` REAL NOT NULL,
                        `heightDp` REAL NOT NULL,
                        `backgroundHex` INTEGER NOT NULL,
                        `alpha` REAL NOT NULL,
                        `isVisible` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `window_layouts` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `windowsJson` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `diagram_projects` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `templateType` TEXT NOT NULL,
                        `elementsJson` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `mind_map_projects` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `templateType` TEXT NOT NULL,
                        `nodesJson` TEXT NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `local_server_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `level` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )"""
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mail_accounts` (`id` TEXT NOT NULL PRIMARY KEY, `displayName` TEXT NOT NULL, `emailAddress` TEXT NOT NULL, `imapHost` TEXT NOT NULL, `imapPort` INTEGER NOT NULL, `smtpHost` TEXT NOT NULL, `smtpPort` INTEGER NOT NULL, `username` TEXT NOT NULL, `encryptedPasswordBase64` TEXT NOT NULL, `passwordIvBase64` TEXT NOT NULL, `useSsl` INTEGER NOT NULL, `notificationsEnabled` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mail_messages` (`id` TEXT NOT NULL PRIMARY KEY, `accountId` TEXT NOT NULL, `folder` TEXT NOT NULL, `fromAddress` TEXT NOT NULL, `toAddress` TEXT NOT NULL, `ccAddress` TEXT NOT NULL, `subject` TEXT NOT NULL, `body` TEXT NOT NULL, `isRead` INTEGER NOT NULL, `attachmentNamesJson` TEXT NOT NULL, `timestampMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `local_contacts` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `phone` TEXT NOT NULL, `email` TEXT NOT NULL, `groupName` TEXT NOT NULL, `notes` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `meetings` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `dateIso` TEXT NOT NULL, `timeLabel` TEXT NOT NULL, `agenda` TEXT NOT NULL, `notes` TEXT NOT NULL, `meetingUrl` TEXT NOT NULL, `reminderEnabled` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `media_projects` (`id` TEXT NOT NULL PRIMARY KEY, `studioType` TEXT NOT NULL, `title` TEXT NOT NULL, `sourceUri` TEXT NOT NULL, `outputPath` TEXT NOT NULL, `metaSummary` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `screenshot_records` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `folderName` TEXT NOT NULL, `filePath` TEXT NOT NULL, `widthPx` INTEGER NOT NULL, `heightPx` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `archive_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `operation` TEXT NOT NULL, `archiveName` TEXT NOT NULL, `entryCount` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, `status` TEXT NOT NULL, `detail` TEXT NOT NULL, `timestampMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `file_comparisons` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `leftName` TEXT NOT NULL, `rightName` TEXT NOT NULL, `comparisonType` TEXT NOT NULL, `identical` INTEGER NOT NULL, `leftSha256` TEXT NOT NULL, `rightSha256` TEXT NOT NULL, `summary` TEXT NOT NULL, `timestampMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `flashcards` (`id` TEXT NOT NULL PRIMARY KEY, `deck` TEXT NOT NULL, `subject` TEXT NOT NULL, `front` TEXT NOT NULL, `back` TEXT NOT NULL, `easeFactor` REAL NOT NULL, `intervalDays` INTEGER NOT NULL, `repetitions` INTEGER NOT NULL, `nextReviewMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `quiz_records` (`id` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL, `subject` TEXT NOT NULL, `questionsJson` TEXT NOT NULL, `lastScore` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `takenAtMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `vocab_entries` (`id` TEXT NOT NULL PRIMARY KEY, `word` TEXT NOT NULL, `partOfSpeech` TEXT NOT NULL, `meaning` TEXT NOT NULL, `exampleSentence` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `mastered` INTEGER NOT NULL, `addedAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `formula_entries` (`id` TEXT NOT NULL PRIMARY KEY, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `expression` TEXT NOT NULL, `description` TEXT NOT NULL, `units` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `isBuiltIn` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `study_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `subject` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `dateIso` TEXT NOT NULL, `timestampMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `exams` (`id` TEXT NOT NULL PRIMARY KEY, `subject` TEXT NOT NULL, `title` TEXT NOT NULL, `examDateIso` TEXT NOT NULL, `chaptersJson` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `automation_rules` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `triggerType` TEXT NOT NULL, `triggerValue` TEXT NOT NULL, `conditionType` TEXT NOT NULL, `conditionValue` TEXT NOT NULL, `actionType` TEXT NOT NULL, `actionValue` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `lastRunMillis` INTEGER NOT NULL, `lastStatus` TEXT NOT NULL, `createdAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `automation_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `ruleName` TEXT NOT NULL, `status` TEXT NOT NULL, `detail` TEXT NOT NULL, `timestampMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `workflows` (`id` TEXT NOT NULL PRIMARY KEY, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `nodesJson` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `isTemplate` INTEGER NOT NULL, `lastRunMillis` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `workflow_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workflowName` TEXT NOT NULL, `status` TEXT NOT NULL, `summary` TEXT NOT NULL, `timestampMillis` INTEGER NOT NULL)""")
            }
        }

        fun getInstance(context: Context): LauncherDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "lt_win11_launcher_db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
