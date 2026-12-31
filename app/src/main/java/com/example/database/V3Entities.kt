package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_files")
data class VaultFileEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val mimeType: String,
    val category: String, // FILE, IMAGE, DOCUMENT
    val encryptedFileName: String,
    val originalSizeBytes: Long,
    val ivBase64: String,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val fileName: String,
    val sizeBytes: Long,
    val sha256Checksum: String,
    val itemSummary: String,
    val verified: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "planner_tasks")
data class PlannerTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String = "",
    val category: String = "Personal", // Study, Work, Personal, Development, Other
    val priority: String = "Medium", // High, Medium, Low
    val dueDateIso: String, // YYYY-MM-DD
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val reminderEnabled: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String = "Personal",
    val colorHex: Long = 0xFF3B82F6,
    val targetDaysPerWeek: Int = 7,
    val reminderTimeLabel: String = "",
    val isPaused: Boolean = false,
    val isArchived: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "habit_checkins", primaryKeys = ["habitId", "dateIso"])
data class HabitCheckinEntity(
    val habitId: String,
    val dateIso: String, // YYYY-MM-DD
    val completedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "pomodoro_sessions")
data class PomodoroSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String, // FOCUS, SHORT_BREAK, LONG_BREAK
    val durationMinutes: Int,
    val completed: Boolean,
    val dateIso: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
)

@Entity(tableName = "desktop_widgets")
data class DesktopWidgetConfigEntity(
    @PrimaryKey val id: String,
    val widgetType: String, // DIGITAL_CLOCK, ANALOG_CLOCK, CALENDAR, WEATHER, STICKY_NOTES, BATTERY, STORAGE, PLANNER, HABITS, POMODORO, MUSIC, RECENT_APPS, SYSTEM_INFO, CUSTOM_TEXT
    val title: String,
    val customText: String = "",
    val xDp: Float = 16f,
    val yDp: Float = 112f,
    val widthDp: Float = 180f,
    val heightDp: Float = 110f,
    val backgroundHex: Long = 0xFF1E293B,
    val alpha: Float = 0.85f,
    val isVisible: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "window_layouts")
data class WindowLayoutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val windowsJson: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "diagram_projects")
data class DiagramProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val templateType: String = "Blank",
    val elementsJson: String = "[]",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "mind_map_projects")
data class MindMapProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val templateType: String = "Blank",
    val nodesJson: String = "[]",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "local_server_logs")
data class LocalServerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val level: String, // INFO, REQUEST, ERROR
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)
