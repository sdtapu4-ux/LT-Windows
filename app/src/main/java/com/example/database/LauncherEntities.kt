package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sticky_notes")
data class StickyNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val colorKey: String = "AMBER",
    val sizeKey: String = "MEDIUM",
    val isPinnedToDesktop: Boolean = true,
    val isPrivate: Boolean = false,
    val xDp: Float = 20f,
    val yDp: Float = 140f,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "desktop_profiles")
data class DesktopProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val isBuiltIn: Boolean = false,
    val themeMode: String = "DARK",
    val accentPreset: String = "BLUE",
    val wallpaperPresetId: String = "azure",
    val iconSize: String = "MEDIUM",
    val taskbarAlignment: String = "CENTER",
    val taskbarVisible: Boolean = true,
    val taskbarAutoHide: Boolean = false,
    val startMenuLayout: String = "DEFAULT",
    val showDesktopClock: Boolean = true,
    val windowOpacity: Float = 0.97f,
    val shortcutsJson: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_usage")
data class AppUsageEntity(
    @PrimaryKey val itemKey: String,
    val label: String,
    val launchCount: Int = 1,
    val lastUsedMillis: Long = System.currentTimeMillis(),
    val lastHourOfDay: Int = 12,
    val isHiddenSuggestion: Boolean = false,
    val isPinnedSuggestion: Boolean = false,
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val title: String,
    val detail: String,
    val targetKey: String? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val durationMinutes: Int,
    val completed: Boolean,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
)

@Entity(tableName = "nearby_transfers")
data class NearbyTransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val direction: String,
    val fileName: String,
    val peerName: String,
    val sizeBytes: Long,
    val status: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)
