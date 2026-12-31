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
    ],
    version = 2,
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

        fun getInstance(context: Context): LauncherDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "lt_win11_launcher_db",
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
