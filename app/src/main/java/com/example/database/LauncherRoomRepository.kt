package com.example.database

import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class LauncherRoomRepository(private val db: LauncherDatabase) {
    val stickyNotes: Flow<List<StickyNoteEntity>> = db.stickyNoteDao().observeAll()
    val desktopProfiles: Flow<List<DesktopProfileEntity>> = db.desktopProfileDao().observeAll()
    val appUsage: Flow<List<AppUsageEntity>> = db.appUsageDao().observeAll()
    val activityLogs: Flow<List<ActivityLogEntity>> = db.activityLogDao().observeRecent()
    val focusSessions: Flow<List<FocusSessionEntity>> = db.focusSessionDao().observeAll()
    val nearbyTransfers: Flow<List<NearbyTransferEntity>> = db.nearbyTransferDao().observeAll()

    suspend fun upsertStickyNote(note: StickyNoteEntity) = db.stickyNoteDao().upsert(note)
    suspend fun deleteStickyNote(id: String) = db.stickyNoteDao().deleteById(id)
    suspend fun moveStickyNote(id: String, xDp: Float, yDp: Float) =
        db.stickyNoteDao().updatePosition(id, xDp, yDp, System.currentTimeMillis())
    suspend fun setStickyNotePinned(id: String, pinned: Boolean) =
        db.stickyNoteDao().updatePinned(id, pinned, System.currentTimeMillis())

    suspend fun ensureDefaultProfiles() {
        if (db.desktopProfileDao().count() > 0) return
        val defaults = listOf(
            DesktopProfileEntity(
                id = "profile_personal",
                name = "Personal Mode",
                description = "Balanced everyday desktop with Azure Bloom wallpaper.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "BLUE",
                wallpaperPresetId = "azure",
                iconSize = "MEDIUM",
                taskbarAlignment = "CENTER",
                startMenuLayout = "DEFAULT",
                windowOpacity = 0.97f,
            ),
            DesktopProfileEntity(
                id = "profile_study",
                name = "Study Mode",
                description = "Calm light layout tuned for reading, notes & PDFs.",
                isBuiltIn = true,
                themeMode = "LIGHT",
                accentPreset = "EMERALD",
                wallpaperPresetId = "dawn",
                iconSize = "MEDIUM",
                taskbarAlignment = "CENTER",
                startMenuLayout = "MORE_PINS",
                windowOpacity = 0.99f,
            ),
            DesktopProfileEntity(
                id = "profile_work",
                name = "Work Mode",
                description = "Crisp productivity setup with left-aligned taskbar.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "VIOLET",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "LEFT",
                startMenuLayout = "MORE_PINS",
                windowOpacity = 0.95f,
            ),
            DesktopProfileEntity(
                id = "profile_entertainment",
                name = "Entertainment Mode",
                description = "Vibrant sunset theme with auto-hiding taskbar.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "CORAL",
                wallpaperPresetId = "sunset",
                iconSize = "LARGE",
                taskbarAlignment = "CENTER",
                taskbarAutoHide = true,
                startMenuLayout = "MORE_RECOMMENDATIONS",
                windowOpacity = 0.92f,
            ),
            DesktopProfileEntity(
                id = "profile_gaming",
                name = "Gaming Mode",
                description = "High-contrast dark setup maximizing screen space.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "ROSE",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "CENTER",
                taskbarAutoHide = true,
                showDesktopClock = false,
                startMenuLayout = "MORE_PINS",
                windowOpacity = 0.90f,
            ),
        )
        db.desktopProfileDao().insertAllIgnore(defaults)
    }

    suspend fun saveProfile(profile: DesktopProfileEntity) = db.desktopProfileDao().upsert(profile)
    suspend fun deleteCustomProfile(id: String) = db.desktopProfileDao().deleteCustom(id)

    suspend fun recordAppLaunch(itemKey: String, label: String) {
        val now = System.currentTimeMillis()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val existing = db.appUsageDao().getByKey(itemKey)
        val next = existing?.copy(
            label = label,
            launchCount = existing.launchCount + 1,
            lastUsedMillis = now,
            lastHourOfDay = hour,
        ) ?: AppUsageEntity(
            itemKey = itemKey,
            label = label,
            launchCount = 1,
            lastUsedMillis = now,
            lastHourOfDay = hour,
        )
        db.appUsageDao().upsert(next)
    }

    suspend fun setSuggestionHidden(key: String, hidden: Boolean) = db.appUsageDao().setHidden(key, hidden)
    suspend fun setSuggestionPinned(key: String, pinned: Boolean) = db.appUsageDao().setPinned(key, pinned)
    suspend fun clearAppUsage() = db.appUsageDao().clearAll()

    suspend fun logActivity(category: String, title: String, detail: String = "", targetKey: String? = null) {
        db.activityLogDao().insert(
            ActivityLogEntity(category = category, title = title, detail = detail, targetKey = targetKey)
        )
    }

    suspend fun deleteActivity(id: Long) = db.activityLogDao().deleteById(id)
    suspend fun clearActivities() = db.activityLogDao().clearAll()

    suspend fun logFocusSession(durationMinutes: Int, completed: Boolean, startedAt: Long, endedAt: Long) {
        db.focusSessionDao().insert(
            FocusSessionEntity(
                durationMinutes = durationMinutes,
                completed = completed,
                startedAtMillis = startedAt,
                endedAtMillis = endedAt,
            )
        )
    }

    suspend fun clearFocusSessions() = db.focusSessionDao().clearAll()

    suspend fun logNearbyTransfer(direction: String, fileName: String, peerName: String, sizeBytes: Long, status: String) {
        db.nearbyTransferDao().insert(
            NearbyTransferEntity(
                direction = direction,
                fileName = fileName,
                peerName = peerName,
                sizeBytes = sizeBytes,
                status = status,
            )
        )
    }

    suspend fun clearNearbyTransfers() = db.nearbyTransferDao().clearAll()
}
