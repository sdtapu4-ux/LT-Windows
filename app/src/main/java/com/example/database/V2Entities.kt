package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "office_documents")
data class OfficeDocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val docType: String, // WRITER, SHEETS, SLIDES
    val contentJson: String,
    val wordCount: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ebook_records")
data class EbookRecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val uriString: String,
    val format: String, // PDF, EPUB, TXT, MD
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val bookmarksJson: String = "[]",
    val lastReadMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ai_conversations")
data class AiConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: String,
    val role: String, // USER, ASSISTANT
    val text: String,
    val modeLabel: String = "Offline",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "studio_projects")
data class StudioProjectEntity(
    @PrimaryKey val id: String,
    val studioType: String, // DEV, WEB
    val name: String,
    val folderPath: String,
    val templateType: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "game_favorites")
data class GameFavoriteEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val category: String = "Action",
    val isFavorite: Boolean = false,
    val lastPlayedMillis: Long = 0L,
    val playCount: Int = 0,
    val accentHex: Long = 0xFF6366F1,
)

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val isBuiltIn: Boolean = false,
    val themeMode: String = "DARK",
    val accentPreset: String = "BLUE",
    val wallpaperPresetId: String = "azure",
    val iconSize: String = "MEDIUM",
    val taskbarAlignment: String = "CENTER",
    val taskbarAutoHide: Boolean = false,
    val showDesktopClock: Boolean = true,
    val windowOpacity: Float = 0.97f,
    val workspaceNotes: String = "",
    val pinnedAppsJson: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "desktop_timeline")
data class DesktopTimelineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // Profile, Wallpaper, Shortcut, Workspace, Theme, Taskbar, App, Note
    val title: String,
    val detail: String,
    val snapshotJson: String? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "diagnostic_reports")
data class DiagnosticReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val summary: String,
    val reportText: String,
    val passedChecks: Int,
    val totalChecks: Int,
    val timestampMillis: Long = System.currentTimeMillis(),
)
