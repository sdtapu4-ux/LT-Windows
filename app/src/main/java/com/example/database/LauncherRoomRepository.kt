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

    // ==================== ULTIMATE EXPERIENCE 2.0 ====================
    val officeDocuments: Flow<List<OfficeDocumentEntity>> = db.officeDocumentDao().observeAll()
    val ebookRecords: Flow<List<EbookRecordEntity>> = db.ebookRecordDao().observeAll()
    val aiConversations: Flow<List<AiConversationEntity>> = db.aiChatDao().observeConversations()
    val studioProjects: Flow<List<StudioProjectEntity>> = db.studioProjectDao().observeAll()
    val gameFavorites: Flow<List<GameFavoriteEntity>> = db.gameFavoriteDao().observeAll()
    val workspaces: Flow<List<WorkspaceEntity>> = db.workspaceDao().observeAll()
    val desktopTimeline: Flow<List<DesktopTimelineEntity>> = db.desktopTimelineDao().observeRecent()
    val diagnosticReports: Flow<List<DiagnosticReportEntity>> = db.diagnosticReportDao().observeAll()

    fun observeAiMessages(convId: String): Flow<List<AiMessageEntity>> = db.aiChatDao().observeMessages(convId)

    suspend fun upsertOfficeDoc(doc: OfficeDocumentEntity) = db.officeDocumentDao().upsert(doc)
    suspend fun deleteOfficeDoc(id: String) = db.officeDocumentDao().deleteById(id)

    suspend fun upsertEbook(book: EbookRecordEntity) = db.ebookRecordDao().upsert(book)
    suspend fun deleteEbook(id: String) = db.ebookRecordDao().deleteById(id)

    suspend fun upsertAiConversation(conv: AiConversationEntity) = db.aiChatDao().upsertConversation(conv)
    suspend fun insertAiMessage(msg: AiMessageEntity) = db.aiChatDao().insertMessage(msg)
    suspend fun deleteAiConversation(convId: String) {
        db.aiChatDao().deleteMessages(convId)
        db.aiChatDao().deleteConversation(convId)
    }

    suspend fun upsertStudioProject(project: StudioProjectEntity) = db.studioProjectDao().upsert(project)
    suspend fun deleteStudioProject(id: String) = db.studioProjectDao().deleteById(id)

    suspend fun upsertGameFavorite(game: GameFavoriteEntity) = db.gameFavoriteDao().upsert(game)

    suspend fun ensureDefaultWorkspaces() {
        if (db.workspaceDao().count() > 0) return
        val defaults = listOf(
            WorkspaceEntity(
                id = "ws_personal",
                name = "Personal",
                description = "Everyday balanced Windows-inspired desktop.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "BLUE",
                wallpaperPresetId = "azure",
                iconSize = "MEDIUM",
                taskbarAlignment = "CENTER",
                windowOpacity = 0.97f,
            ),
            WorkspaceEntity(
                id = "ws_study",
                name = "Study",
                description = "Calm light reading workspace for Writer, PDF & E-books.",
                isBuiltIn = true,
                themeMode = "LIGHT",
                accentPreset = "EMERALD",
                wallpaperPresetId = "dawn",
                iconSize = "MEDIUM",
                taskbarAlignment = "CENTER",
                windowOpacity = 0.99f,
            ),
            WorkspaceEntity(
                id = "ws_work",
                name = "Work",
                description = "Focused office workspace with left-aligned taskbar.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "VIOLET",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "LEFT",
                windowOpacity = 0.96f,
            ),
            WorkspaceEntity(
                id = "ws_development",
                name = "Development",
                description = "Workspace tailored for Dev Studio, Web Studio & Terminal.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "TEAL",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "LEFT",
                windowOpacity = 0.95f,
            ),
            WorkspaceEntity(
                id = "ws_entertainment",
                name = "Entertainment",
                description = "Relaxed media setup with auto-hiding taskbar.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "CORAL",
                wallpaperPresetId = "sunset",
                iconSize = "LARGE",
                taskbarAlignment = "CENTER",
                taskbarAutoHide = true,
                windowOpacity = 0.92f,
            ),
            WorkspaceEntity(
                id = "ws_gaming",
                name = "Gaming",
                description = "High-contrast dark launcher setup for LT Game Center.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "ROSE",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "CENTER",
                taskbarAutoHide = true,
                showDesktopClock = false,
                windowOpacity = 0.90f,
            ),
        )
        db.workspaceDao().insertAllIgnore(defaults)
    }

    suspend fun upsertWorkspace(ws: WorkspaceEntity) = db.workspaceDao().upsert(ws)
    suspend fun deleteCustomWorkspace(id: String) = db.workspaceDao().deleteCustom(id)

    suspend fun logTimeline(category: String, title: String, detail: String = "", snapshotJson: String? = null) {
        db.desktopTimelineDao().insert(
            DesktopTimelineEntity(
                category = category,
                title = title,
                detail = detail,
                snapshotJson = snapshotJson,
            )
        )
    }

    suspend fun deleteTimelineItem(id: Long) = db.desktopTimelineDao().deleteById(id)
    suspend fun clearTimeline() = db.desktopTimelineDao().clearAll()

    suspend fun saveDiagnosticReport(summary: String, reportText: String, passed: Int, total: Int) {
        db.diagnosticReportDao().insert(
            DiagnosticReportEntity(
                summary = summary,
                reportText = reportText,
                passedChecks = passed,
                totalChecks = total,
            )
        )
    }

    suspend fun clearDiagnosticReports() = db.diagnosticReportDao().clearAll()

    // ==================== ULTIMATE EXPERIENCE 3.0 ====================
    val vaultFiles: Flow<List<VaultFileEntity>> = db.vaultFileDao().observeAll()
    val backupRecords: Flow<List<BackupRecordEntity>> = db.backupRecordDao().observeAll()
    val plannerTasks: Flow<List<PlannerTaskEntity>> = db.plannerTaskDao().observeAll()
    val habits: Flow<List<HabitEntity>> = db.habitDao().observeHabits()
    val habitCheckins: Flow<List<HabitCheckinEntity>> = db.habitDao().observeAllCheckins()
    val pomodoroSessions: Flow<List<PomodoroSessionEntity>> = db.pomodoroSessionDao().observeAll()
    val desktopWidgets: Flow<List<DesktopWidgetConfigEntity>> = db.desktopWidgetDao().observeAll()
    val windowLayouts: Flow<List<WindowLayoutEntity>> = db.windowLayoutDao().observeAll()
    val diagramProjects: Flow<List<DiagramProjectEntity>> = db.diagramProjectDao().observeAll()
    val mindMapProjects: Flow<List<MindMapProjectEntity>> = db.mindMapProjectDao().observeAll()
    val localServerLogs: Flow<List<LocalServerLogEntity>> = db.localServerLogDao().observeRecent()

    suspend fun upsertVaultFile(file: VaultFileEntity) = db.vaultFileDao().upsert(file)
    suspend fun deleteVaultFile(id: String) = db.vaultFileDao().deleteById(id)

    suspend fun insertBackupRecord(record: BackupRecordEntity) = db.backupRecordDao().insert(record)
    suspend fun deleteBackupRecord(id: Long) = db.backupRecordDao().deleteById(id)

    suspend fun upsertPlannerTask(task: PlannerTaskEntity) = db.plannerTaskDao().upsert(task)
    suspend fun deletePlannerTask(id: String) = db.plannerTaskDao().deleteById(id)

    suspend fun upsertHabit(habit: HabitEntity) = db.habitDao().upsertHabit(habit)
    suspend fun deleteHabit(id: String) {
        db.habitDao().deleteCheckinsForHabit(id)
        db.habitDao().deleteHabit(id)
    }
    suspend fun setHabitCheckin(habitId: String, dateIso: String, completed: Boolean) {
        if (completed) db.habitDao().upsertCheckin(HabitCheckinEntity(habitId, dateIso))
        else db.habitDao().deleteCheckin(habitId, dateIso)
    }

    suspend fun insertPomodoroSession(session: PomodoroSessionEntity) = db.pomodoroSessionDao().insert(session)
    suspend fun clearPomodoroSessions() = db.pomodoroSessionDao().clearAll()

    suspend fun upsertDesktopWidget(widget: DesktopWidgetConfigEntity) = db.desktopWidgetDao().upsert(widget)
    suspend fun deleteDesktopWidget(id: String) = db.desktopWidgetDao().deleteById(id)
    suspend fun clearDesktopWidgets() = db.desktopWidgetDao().clearAll()

    suspend fun upsertWindowLayout(layout: WindowLayoutEntity) = db.windowLayoutDao().upsert(layout)
    suspend fun deleteWindowLayout(id: String) = db.windowLayoutDao().deleteById(id)

    suspend fun upsertDiagramProject(project: DiagramProjectEntity) = db.diagramProjectDao().upsert(project)
    suspend fun deleteDiagramProject(id: String) = db.diagramProjectDao().deleteById(id)

    suspend fun upsertMindMapProject(project: MindMapProjectEntity) = db.mindMapProjectDao().upsert(project)
    suspend fun deleteMindMapProject(id: String) = db.mindMapProjectDao().deleteById(id)

    suspend fun logLocalServer(level: String, message: String) =
        db.localServerLogDao().insert(LocalServerLogEntity(level = level, message = message))
    suspend fun clearLocalServerLogs() = db.localServerLogDao().clearAll()
}
