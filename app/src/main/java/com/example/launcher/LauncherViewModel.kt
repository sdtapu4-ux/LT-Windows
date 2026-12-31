package com.example.launcher

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.browser.LtBrowserController
import com.example.database.ActivityLogEntity
import com.example.database.AiConversationEntity
import com.example.database.AiMessageEntity
import com.example.database.AppUsageEntity
import com.example.database.DesktopProfileEntity
import com.example.database.DesktopTimelineEntity
import com.example.database.DiagnosticReportEntity
import com.example.database.EbookRecordEntity
import com.example.database.FocusSessionEntity
import com.example.database.GameFavoriteEntity
import com.example.database.LauncherDatabase
import com.example.database.LauncherRoomRepository
import com.example.database.NearbyTransferEntity
import com.example.database.OfficeDocumentEntity
import com.example.database.StickyNoteEntity
import com.example.database.StudioProjectEntity
import com.example.database.WorkspaceEntity
import com.example.database.BackupRecordEntity
import com.example.database.DesktopWidgetConfigEntity
import com.example.database.DiagramProjectEntity
import com.example.database.HabitCheckinEntity
import com.example.database.HabitEntity
import com.example.database.LocalServerLogEntity
import com.example.database.MindMapProjectEntity
import com.example.database.PlannerTaskEntity
import com.example.database.PomodoroSessionEntity
import com.example.database.VaultFileEntity
import com.example.database.WindowLayoutEntity
import com.example.database.ArchiveHistoryEntity
import com.example.database.AutomationLogEntity
import com.example.database.AutomationRuleEntity
import com.example.database.ExamEntity
import com.example.database.FileComparisonEntity
import com.example.database.FlashcardEntity
import com.example.database.FormulaEntryEntity
import com.example.database.LocalContactEntity
import com.example.database.MailAccountEntity
import com.example.database.MailMessageEntity
import com.example.database.MediaProjectEntity
import com.example.database.MeetingEntity
import com.example.database.QuizRecordEntity
import com.example.database.ScreenshotRecordEntity
import com.example.database.StudySessionEntity
import com.example.database.VocabEntryEntity
import com.example.database.WorkflowEntity
import com.example.database.WorkflowLogEntity
import com.example.workflow.WorkflowEngine
import com.example.pomodoro.PomodoroTimerState
import com.example.pomodoro.playPomodoroChime
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import com.example.datastore.CalendarEventItem
import com.example.datastore.ClipboardEntry
import com.example.datastore.DesktopShortcut
import com.example.datastore.IconSizePreset
import com.example.datastore.LauncherPreferencesRepository
import com.example.datastore.LauncherSettings
import com.example.datastore.NoteItem
import com.example.datastore.ShortcutKind
import com.example.datastore.StartMenuLayout
import com.example.datastore.TaskbarAlignment
import com.example.datastore.ThemeMode
import com.example.datastore.WallpaperScaleMode
import com.example.datastore.defaultDesktopShortcuts
import com.example.focusmode.FocusTimerState
import com.example.ui.theme.AccentPreset
import com.example.wallpaper.saveCustomWallpaperToInternalStorage
import com.example.windowmanager.DesktopWindow
import com.example.windowmanager.SnapLayout
import com.example.windowmanager.WindowType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class LauncherNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestampLabel: String,
)

data class LauncherUiState(
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val systemStatus: LiveSystemStatus = LiveSystemStatus(),
    val isDefaultHome: Boolean = false,
    val currentDefaultLauncher: String = "",
    val windows: List<DesktopWindow> = emptyList(),
    val focusedWindowId: String? = null,
    val isStartMenuOpen: Boolean = false,
    val isStartMenuShowingAllApps: Boolean = false,
    val isTaskViewOpen: Boolean = false,
    val isQuickSettingsOpen: Boolean = false,
    val isNotificationCenterOpen: Boolean = false,
    val isTaskbarRevealedWhenAutoHidden: Boolean = false,
    val openFolderId: String? = null,
    val searchQuery: String = "",
    val statusToast: String? = null,
    val notifications: List<LauncherNotification> = emptyList(),
    val desktopRefreshTick: Int = 0,
    val activeDesktopIndex: Int = 0,
    val isLockOverlayVisible: Boolean = false,
    val focusTimer: FocusTimerState = FocusTimerState(),
    val pomodoroTimer: PomodoroTimerState = PomodoroTimerState(),
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val prefsRepository = LauncherPreferencesRepository(application)
    val roomRepository = LauncherRoomRepository(LauncherDatabase.getInstance(application))
    val appRepository = AppRepository(application)
    val systemStatusHelper = SystemStatusHelper(application)

    val settings: StateFlow<LauncherSettings> = prefsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val stickyNotes: StateFlow<List<StickyNoteEntity>> = roomRepository.stickyNotes
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val desktopProfiles: StateFlow<List<DesktopProfileEntity>> = roomRepository.desktopProfiles
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val appUsage: StateFlow<List<AppUsageEntity>> = roomRepository.appUsage
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val activityLogs: StateFlow<List<ActivityLogEntity>> = roomRepository.activityLogs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val focusSessions: StateFlow<List<FocusSessionEntity>> = roomRepository.focusSessions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val nearbyTransfers: StateFlow<List<NearbyTransferEntity>> = roomRepository.nearbyTransfers
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    // Ultimate Experience 2.0 StateFlows
    val officeDocuments: StateFlow<List<OfficeDocumentEntity>> = roomRepository.officeDocuments
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val ebookRecords: StateFlow<List<EbookRecordEntity>> = roomRepository.ebookRecords
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val aiConversations: StateFlow<List<AiConversationEntity>> = roomRepository.aiConversations
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val studioProjects: StateFlow<List<StudioProjectEntity>> = roomRepository.studioProjects
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val gameFavorites: StateFlow<List<GameFavoriteEntity>> = roomRepository.gameFavorites
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val workspaces: StateFlow<List<WorkspaceEntity>> = roomRepository.workspaces
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val desktopTimeline: StateFlow<List<DesktopTimelineEntity>> = roomRepository.desktopTimeline
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val diagnosticReports: StateFlow<List<DiagnosticReportEntity>> = roomRepository.diagnosticReports
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    // Ultimate Experience 3.0 StateFlows
    val vaultFiles: StateFlow<List<VaultFileEntity>> = roomRepository.vaultFiles
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val backupRecords: StateFlow<List<BackupRecordEntity>> = roomRepository.backupRecords
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val plannerTasks: StateFlow<List<PlannerTaskEntity>> = roomRepository.plannerTasks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val habits: StateFlow<List<HabitEntity>> = roomRepository.habits
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val habitCheckins: StateFlow<List<HabitCheckinEntity>> = roomRepository.habitCheckins
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val pomodoroSessions: StateFlow<List<PomodoroSessionEntity>> = roomRepository.pomodoroSessions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val desktopWidgets: StateFlow<List<DesktopWidgetConfigEntity>> = roomRepository.desktopWidgets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val windowLayouts: StateFlow<List<WindowLayoutEntity>> = roomRepository.windowLayouts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val diagramProjects: StateFlow<List<DiagramProjectEntity>> = roomRepository.diagramProjects
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val mindMapProjects: StateFlow<List<MindMapProjectEntity>> = roomRepository.mindMapProjects
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val localServerLogs: StateFlow<List<LocalServerLogEntity>> = roomRepository.localServerLogs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Ultimate Experience 4.0 StateFlows
    val mailAccounts: StateFlow<List<MailAccountEntity>> = roomRepository.mailAccounts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val mailMessages: StateFlow<List<MailMessageEntity>> = roomRepository.mailMessages
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val localContacts: StateFlow<List<LocalContactEntity>> = roomRepository.localContacts
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val meetings: StateFlow<List<MeetingEntity>> = roomRepository.meetings
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val mediaProjects: StateFlow<List<MediaProjectEntity>> = roomRepository.mediaProjects
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val screenshotRecords: StateFlow<List<ScreenshotRecordEntity>> = roomRepository.screenshotRecords
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val archiveHistory: StateFlow<List<ArchiveHistoryEntity>> = roomRepository.archiveHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val fileComparisons: StateFlow<List<FileComparisonEntity>> = roomRepository.fileComparisons
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val flashcards: StateFlow<List<FlashcardEntity>> = roomRepository.flashcards
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val quizzes: StateFlow<List<QuizRecordEntity>> = roomRepository.quizzes
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val vocabEntries: StateFlow<List<VocabEntryEntity>> = roomRepository.vocabEntries
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val formulas: StateFlow<List<FormulaEntryEntity>> = roomRepository.formulas
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val studySessions: StateFlow<List<StudySessionEntity>> = roomRepository.studySessions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val exams: StateFlow<List<ExamEntity>> = roomRepository.exams
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val automationRules: StateFlow<List<AutomationRuleEntity>> = roomRepository.automationRules
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val automationLogs: StateFlow<List<AutomationLogEntity>> = roomRepository.automationLogs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val workflows: StateFlow<List<WorkflowEntity>> = roomRepository.workflows
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val workflowLogs: StateFlow<List<WorkflowLogEntity>> = roomRepository.workflowLogs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var pomodoroJob: Job? = null

    val browserController = LtBrowserController(
        context = application,
        prefsRepository = prefsRepository,
        scope = viewModelScope,
        currentSettingsProvider = { settings.value.browserSettings },
        currentBookmarksProvider = { settings.value.browserBookmarks },
        currentHistoryProvider = { settings.value.browserHistory },
        currentDownloadsProvider = { settings.value.browserDownloads },
        onToast = { msg -> showToast(msg) },
    )

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var nextZOrder = 1
    private var focusTimerJob: Job? = null

    init {
        refreshApps()
        refreshSystemStatus()
        seedInitialNotifications()
        viewModelScope.launch {
            roomRepository.ensureDefaultProfiles()
            roomRepository.ensureDefaultWorkspaces()
            roomRepository.ensureDefaultEducationSeeds()
            roomRepository.ensureDefaultWorkflowTemplates(WorkflowEngine.defaultTemplates())
            val initial = prefsRepository.settingsFlow.first()
            if (initial.lockOverlayEnabled) {
                _uiState.update { it.copy(isLockOverlayVisible = true) }
            }
        }
    }

    private fun seedInitialNotifications() {
        val now = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        _uiState.update {
            it.copy(
                notifications = listOf(
                    LauncherNotification(
                        id = "n_welcome",
                        title = "LT Windows 11 Launcher ready",
                        message = "Long-press the desktop to personalize, create folders, or manage shortcuts.",
                        timestampLabel = now,
                    ),
                    LauncherNotification(
                        id = "n_privacy",
                        title = "Local-first privacy active",
                        message = "No account required. All settings, notes, and shortcuts stay on your device.",
                        timestampLabel = now,
                    ),
                )
            )
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = appRepository.loadLaunchableApps()
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    isLoadingApps = false,
                    isDefaultHome = appRepository.isDefaultHomeLauncher(),
                    currentDefaultLauncher = appRepository.getCurrentDefaultLauncherName(),
                )
            }
        }
    }

    fun refreshSystemStatus() {
        val status = systemStatusHelper.readStatus()
        _uiState.update {
            it.copy(
                systemStatus = status,
                isDefaultHome = appRepository.isDefaultHomeLauncher(),
                currentDefaultLauncher = appRepository.getCurrentDefaultLauncherName(),
            )
        }
    }

    fun refreshDesktop() {
        appRepository.clearIconCache()
        refreshApps()
        refreshSystemStatus()
        _uiState.update { it.copy(desktopRefreshTick = it.desktopRefreshTick + 1) }
        showToast("Desktop refreshed")
    }

    fun onHomePressed() {
        closeAllOverlays()
        // Also restore minimized? Standard desktop Home brings desktop cleanly into view
        _uiState.update { state ->
            state.copy(
                isStartMenuOpen = false,
                isStartMenuShowingAllApps = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                openFolderId = null,
            )
        }
    }

    fun restartLauncherUi() {
        closeAllOverlays()
        _uiState.update {
            it.copy(
                windows = emptyList(),
                focusedWindowId = null,
                searchQuery = "",
                desktopRefreshTick = it.desktopRefreshTick + 1,
            )
        }
        refreshApps()
        refreshSystemStatus()
        showToast("Launcher interface restarted")
    }

    fun closeAllOverlays() {
        _uiState.update {
            it.copy(
                isStartMenuOpen = false,
                isStartMenuShowingAllApps = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                openFolderId = null,
            )
        }
    }

    fun toggleStartMenu(openToAllApps: Boolean = false, focusSearch: Boolean = false) {
        _uiState.update { state ->
            val willOpen = if (openToAllApps && state.isStartMenuOpen && !state.isStartMenuShowingAllApps) {
                true
            } else {
                !state.isStartMenuOpen || focusSearch
            }
            state.copy(
                isStartMenuOpen = willOpen,
                isStartMenuShowingAllApps = willOpen && openToAllApps,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                openFolderId = null,
                searchQuery = if (!willOpen) "" else state.searchQuery,
            )
        }
    }

    fun setStartMenuAllApps(showAll: Boolean) {
        _uiState.update { it.copy(isStartMenuShowingAllApps = showAll) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleTaskView() {
        _uiState.update {
            val open = !it.isTaskViewOpen
            it.copy(
                isTaskViewOpen = open,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                openFolderId = null,
            )
        }
    }

    fun toggleQuickSettings() {
        refreshSystemStatus()
        _uiState.update {
            val open = !it.isQuickSettingsOpen
            it.copy(
                isQuickSettingsOpen = open,
                isStartMenuOpen = false,
                isTaskViewOpen = false,
                isNotificationCenterOpen = false,
                openFolderId = null,
            )
        }
    }

    fun toggleNotificationCenter() {
        refreshSystemStatus()
        _uiState.update {
            val open = !it.isNotificationCenterOpen
            it.copy(
                isNotificationCenterOpen = open,
                isStartMenuOpen = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                openFolderId = null,
            )
        }
    }

    fun setTaskbarAutoReveal(revealed: Boolean) {
        _uiState.update { it.copy(isTaskbarRevealedWhenAutoHidden = revealed) }
    }

    fun openFolder(folderId: String?) {
        _uiState.update {
            it.copy(
                openFolderId = folderId,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isTaskViewOpen = false,
            )
        }
    }

    fun clearNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    fun addNotification(title: String, message: String) {
        val now = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        _uiState.update { state ->
            state.copy(
                notifications = (listOf(LauncherNotification(UUID.randomUUID().toString(), title, message, now)) +
                    state.notifications).take(12)
            )
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(statusToast = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    // Window Management
    fun openWindow(
        type: WindowType,
        extraImagePath: String? = null,
        settingsInitialCategory: String? = null,
        extraUrl: String? = null,
    ) {
        recordRecentAction("builtin:${type.name}")
        viewModelScope.launch {
            if (settings.value.usageTrackingEnabled) {
                roomRepository.recordAppLaunch("builtin:${type.name}", type.title)
            }
            if (type != WindowType.ACTIVITY_CENTER) {
                roomRepository.logActivity("Apps", "Opened ${type.title}", type.category, "builtin:${type.name}")
            }
            if (settings.value.timelineTrackingEnabled && type != WindowType.DESKTOP_TIMELINE) {
                roomRepository.logTimeline("App", "Opened ${type.title}", type.category)
            }
        }
        _uiState.update { state ->
            val existing = state.windows.firstOrNull { it.type == type }
            val newZ = nextZOrder++
            if (existing != null) {
                val updated = state.windows.map { win ->
                    if (win.id == existing.id) {
                        win.copy(
                            isMinimized = false,
                            zOrder = newZ,
                            extraImagePath = extraImagePath ?: win.extraImagePath,
                            settingsInitialCategory = settingsInitialCategory ?: win.settingsInitialCategory,
                            extraUrl = extraUrl ?: win.extraUrl,
                        )
                    } else win
                }
                state.copy(
                    windows = updated,
                    focusedWindowId = existing.id,
                    activeDesktopIndex = existing.desktopIndex,
                    isStartMenuOpen = false,
                    isTaskViewOpen = false,
                    isQuickSettingsOpen = false,
                    isNotificationCenterOpen = false,
                    openFolderId = null,
                )
            } else {
                val cascade = (state.windows.size % 5) * 18f
                val startSnap = if (type.startMaximizedOnCompact) SnapLayout.FULL else SnapLayout.FLOATING
                val newWin = DesktopWindow(
                    id = "win_${type.name}_${System.currentTimeMillis()}",
                    type = type,
                    desktopIndex = state.activeDesktopIndex,
                    isMinimized = false,
                    isMaximized = type.startMaximizedOnCompact,
                    snapLayout = startSnap,
                    zOrder = newZ,
                    offsetXDp = 12f + cascade,
                    offsetYDp = 42f + cascade,
                    extraImagePath = extraImagePath,
                    settingsInitialCategory = settingsInitialCategory,
                    extraUrl = extraUrl,
                )
                state.copy(
                    windows = state.windows + newWin,
                    focusedWindowId = newWin.id,
                    isStartMenuOpen = false,
                    isTaskViewOpen = false,
                    isQuickSettingsOpen = false,
                    isNotificationCenterOpen = false,
                    openFolderId = null,
                )
            }
        }
    }

    fun openUrlInBrowser(url: String) {
        openWindow(WindowType.BROWSER, extraUrl = url)
    }

    fun focusOrToggleWindowFromTaskbar(type: WindowType) {
        val existing = _uiState.value.windows.firstOrNull { it.type == type }
        if (existing == null) {
            openWindow(type)
        } else if (!existing.isMinimized && _uiState.value.focusedWindowId == existing.id) {
            minimizeWindow(existing.id)
        } else {
            focusWindow(existing.id)
        }
    }

    fun focusWindow(windowId: String) {
        val newZ = nextZOrder++
        _uiState.update { state ->
            val targetDesk = state.windows.firstOrNull { it.id == windowId }?.desktopIndex ?: state.activeDesktopIndex
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) it.copy(isMinimized = false, zOrder = newZ) else it
                },
                focusedWindowId = windowId,
                activeDesktopIndex = targetDesk,
                isTaskViewOpen = false,
            )
        }
    }

    fun minimizeWindow(windowId: String) {
        _uiState.update { state ->
            val updated = state.windows.map {
                if (it.id == windowId) it.copy(isMinimized = true) else it
            }
            val nextFocused = updated.filter { !it.isMinimized && it.desktopIndex == state.activeDesktopIndex }.maxByOrNull { it.zOrder }?.id
            state.copy(windows = updated, focusedWindowId = nextFocused)
        }
    }

    fun minimizeAllWindows() {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.desktopIndex == state.activeDesktopIndex) it.copy(isMinimized = true) else it
                },
                focusedWindowId = null,
                isTaskViewOpen = false,
            )
        }
    }

    fun toggleMaximizeWindow(windowId: String) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) {
                        val nextMax = !it.isMaximized
                        it.copy(isMaximized = nextMax, snapLayout = if (nextMax) SnapLayout.FULL else SnapLayout.FLOATING)
                    } else it
                }
            )
        }
    }

    fun applyWindowSnap(windowId: String, layout: SnapLayout) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) {
                        it.copy(
                            isMinimized = false,
                            isMaximized = layout == SnapLayout.FULL,
                            snapLayout = layout,
                        )
                    } else it
                },
                focusedWindowId = windowId,
            )
        }
    }

    fun switchVirtualDesktop(index: Int) {
        val count = settings.value.virtualDesktopCount.coerceIn(1, 4)
        val safeIdx = index.coerceIn(0, count - 1)
        _uiState.update { state ->
            val nextFocused = state.windows.filter { !it.isMinimized && it.desktopIndex == safeIdx }.maxByOrNull { it.zOrder }?.id
            state.copy(activeDesktopIndex = safeIdx, focusedWindowId = nextFocused)
        }
        showToast(settings.value.virtualDesktopNames.getOrElse(safeIdx) { "Desktop ${safeIdx + 1}" })
    }

    fun addVirtualDesktop() {
        viewModelScope.launch {
            val curCount = settings.value.virtualDesktopCount
            if (curCount >= 4) {
                showToast("Maximum 4 virtual desktops reached")
                return@launch
            }
            val nextCount = curCount + 1
            val names = settings.value.virtualDesktopNames.toMutableList()
            while (names.size < nextCount) names.add("Desktop ${names.size + 1}")
            prefsRepository.setVirtualDesktops(nextCount, names)
            _uiState.update { it.copy(activeDesktopIndex = nextCount - 1) }
            showToast("Created ${names.last()}")
        }
    }

    fun moveWindowToDesktop(windowId: String, desktopIndex: Int) {
        val count = settings.value.virtualDesktopCount.coerceIn(1, 4)
        val safeIdx = desktopIndex.coerceIn(0, count - 1)
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) it.copy(desktopIndex = safeIdx, isMinimized = false) else it
                }
            )
        }
        showToast("Moved window to ${settings.value.virtualDesktopNames.getOrElse(safeIdx) { "Desktop ${safeIdx + 1}" }}")
    }

    fun updateWindowPosition(windowId: String, xDp: Float, yDp: Float) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) it.copy(offsetXDp = xDp, offsetYDp = yDp, snapLayout = SnapLayout.FLOATING, isMaximized = false) else it
                }
            )
        }
    }

    fun closeWindow(windowId: String) {
        _uiState.update { state ->
            val remaining = state.windows.filterNot { it.id == windowId }
            val nextFocused = remaining.filter { !it.isMinimized && it.desktopIndex == state.activeDesktopIndex }.maxByOrNull { it.zOrder }?.id
            state.copy(windows = remaining, focusedWindowId = nextFocused)
        }
    }

    // Launching Shortcuts / Apps
    fun launchKey(key: String) {
        if (key.startsWith("builtin:")) {
            val name = key.removePrefix("builtin:")
            val type = runCatching { WindowType.valueOf(name) }.getOrNull() ?: return
            openWindow(type)
        } else {
            val launched = appRepository.launchApp(key)
            if (launched) {
                recordRecentAction(key)
                val label = _uiState.value.installedApps.firstOrNull { it.packageName == key }?.label ?: key
                viewModelScope.launch {
                    if (settings.value.usageTrackingEnabled) {
                        roomRepository.recordAppLaunch(key, label)
                    }
                    roomRepository.logActivity("Apps", "Launched $label", key, key)
                }
                closeAllOverlays()
            } else {
                showToast("Could not open app")
            }
        }
    }

    fun launchBrowser() {
        openWindow(WindowType.BROWSER)
    }

    override fun onCleared() {
        super.onCleared()
        browserController.cleanup()
    }

    private fun recordRecentAction(key: String) {
        viewModelScope.launch {
            val current = settings.value.recentActions
            val updated = (listOf(key) + current.filterNot { it == key }).take(8)
            prefsRepository.setRecentActions(updated)
        }
    }

    // Pin / Hide / Desktop Shortcut actions
    fun togglePin(key: String) {
        viewModelScope.launch {
            val current = settings.value.pinnedApps
            val updated = if (current.contains(key)) current - key else current + key
            prefsRepository.setPinnedApps(updated)
            showToast(if (current.contains(key)) "Unpinned from Start" else "Pinned to Start")
        }
    }

    fun toggleHideApp(packageName: String) {
        viewModelScope.launch {
            val current = settings.value.hiddenApps
            val willHide = !current.contains(packageName)
            val updated = if (willHide) current + packageName else current - packageName
            prefsRepository.setHiddenApps(updated)
            showToast(
                if (willHide) "Shortcut hidden (app remains installed)" else "Shortcut restored to drawer"
            )
        }
    }

    fun addShortcutToDesktop(label: String, kind: ShortcutKind, target: String) {
        viewModelScope.launch {
            val current = settings.value.desktopShortcuts
            if (current.any { it.kind == kind && it.target == target }) {
                showToast("$label is already on desktop")
                return@launch
            }
            val slot = current.size
            val col = slot % 3
            val row = (slot / 3) % 5
            val sc = DesktopShortcut(
                id = "sc_${UUID.randomUUID()}",
                label = label,
                kind = kind,
                target = target,
                xDp = 12f + col * 94f,
                yDp = 118f + row * 102f,
            )
            prefsRepository.setDesktopShortcuts(current + sc)
            showToast("Added $label to desktop")
        }
    }

    fun moveDesktopShortcut(id: String, xDp: Float, yDp: Float) {
        viewModelScope.launch {
            val updated = settings.value.desktopShortcuts.map {
                if (it.id == id) it.copy(xDp = xDp, yDp = yDp) else it
            }
            prefsRepository.setDesktopShortcuts(updated)
        }
    }

    fun removeDesktopShortcut(id: String) {
        viewModelScope.launch {
            val updated = settings.value.desktopShortcuts.filterNot { it.id == id }
            prefsRepository.setDesktopShortcuts(updated)
            logTimelineIfEnabled("Shortcut", "Removed desktop shortcut")
            showToast("Shortcut removed from desktop")
        }
    }

    fun createDesktopFolder(name: String, initialItems: List<String> = emptyList()) {
        viewModelScope.launch {
            val current = settings.value.desktopShortcuts
            val slot = current.size
            val folder = DesktopShortcut(
                id = "folder_${UUID.randomUUID()}",
                label = name.ifBlank { "New Folder" },
                kind = ShortcutKind.FOLDER,
                target = "folder_${System.currentTimeMillis()}",
                xDp = 12f + (slot % 3) * 94f,
                yDp = 118f + ((slot / 3) % 4) * 102f,
                folderItems = initialItems,
            )
            prefsRepository.setDesktopShortcuts(current + folder)
            logTimelineIfEnabled("Shortcut", "Created folder ${folder.label}")
            showToast("Created folder \"${folder.label}\"")
        }
    }

    fun renameDesktopFolder(folderId: String, newName: String) {
        viewModelScope.launch {
            val updated = settings.value.desktopShortcuts.map {
                if (it.id == folderId) it.copy(label = newName.ifBlank { it.label }) else it
            }
            prefsRepository.setDesktopShortcuts(updated)
        }
    }

    fun addItemToFolder(folderId: String, itemKey: String) {
        viewModelScope.launch {
            val updated = settings.value.desktopShortcuts.map { sc ->
                if (sc.id == folderId && !sc.folderItems.contains(itemKey)) {
                    sc.copy(folderItems = sc.folderItems + itemKey)
                } else sc
            }
            prefsRepository.setDesktopShortcuts(updated)
        }
    }

    fun removeItemFromFolder(folderId: String, itemKey: String) {
        viewModelScope.launch {
            val updated = settings.value.desktopShortcuts.map { sc ->
                if (sc.id == folderId) sc.copy(folderItems = sc.folderItems - itemKey) else sc
            }
            prefsRepository.setDesktopShortcuts(updated)
        }
    }

    fun resetDesktopGrid() {
        viewModelScope.launch {
            prefsRepository.setDesktopShortcuts(defaultDesktopShortcuts())
            showToast("Desktop icons arranged to default grid")
        }
    }

    // Settings writers
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        prefsRepository.setThemeMode(mode)
        logTimelineIfEnabled("Theme", "Theme set to ${mode.name}", snapshotJson = buildLayoutSnapshotJson())
    }
    fun setWallpaperPreset(id: String) = viewModelScope.launch {
        prefsRepository.setWallpaperPreset(id)
        roomRepository.logActivity("Settings", "Wallpaper changed", id)
        logTimelineIfEnabled("Wallpaper", "Wallpaper preset: $id", snapshotJson = buildLayoutSnapshotJson())
        showToast("Wallpaper updated")
    }
    fun applyCustomWallpaperUri(uri: Uri) = viewModelScope.launch {
        val saved = saveCustomWallpaperToInternalStorage(getApplication(), uri)
        if (saved != null) {
            prefsRepository.setCustomWallpaperPath(saved)
            showToast("Custom wallpaper applied")
        } else {
            showToast("Could not load selected image")
        }
    }
    fun applyCustomWallpaperFile(path: String) = viewModelScope.launch {
        prefsRepository.setCustomWallpaperPath(path)
        showToast("Wallpaper updated")
    }
    fun setWallpaperScaleMode(mode: WallpaperScaleMode) = viewModelScope.launch { prefsRepository.setWallpaperScaleMode(mode) }
    fun setWallpaperDimAlpha(alpha: Float) = viewModelScope.launch { prefsRepository.setWallpaperDimAlpha(alpha) }
    fun setIconSize(size: IconSizePreset) = viewModelScope.launch { prefsRepository.setIconSize(size) }
    fun setTaskbarAlignment(alignment: TaskbarAlignment) = viewModelScope.launch { prefsRepository.setTaskbarAlignment(alignment) }
    fun setTaskbarVisible(visible: Boolean) = viewModelScope.launch { prefsRepository.setTaskbarVisible(visible) }
    fun setTaskbarAutoHide(autoHide: Boolean) = viewModelScope.launch { prefsRepository.setTaskbarAutoHide(autoHide) }
    fun setStartMenuLayout(layout: StartMenuLayout) = viewModelScope.launch { prefsRepository.setStartMenuLayout(layout) }
    fun setAnimationsEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setAnimationsEnabled(enabled) }
    fun setUse24HourClock(use24h: Boolean) = viewModelScope.launch { prefsRepository.setUse24HourClock(use24h) }
    fun setShowDesktopClock(show: Boolean) = viewModelScope.launch { prefsRepository.setShowDesktopClock(show) }
    fun setLanguageLabel(label: String) = viewModelScope.launch { prefsRepository.setLanguageLabel(label) }
    fun dismissWelcomeBanner() = viewModelScope.launch { prefsRepository.dismissWelcomeBanner() }

    // Volume & Brightness
    fun setMediaVolume(value: Int) {
        systemStatusHelper.setMediaVolume(value)
        _uiState.update { it.copy(systemStatus = it.systemStatus.copy(mediaVolume = value)) }
    }

    fun setScreenBrightness(value: Int) {
        val ok = systemStatusHelper.setScreenBrightness(value)
        if (ok) {
            _uiState.update { it.copy(systemStatus = it.systemStatus.copy(screenBrightness = value)) }
        } else {
            showToast("Grant display modify permission or adjust in System Display Settings")
            appRepository.openAndroidSettings(Settings.ACTION_DISPLAY_SETTINGS)
        }
    }

    // Notes persistence
    fun saveNote(note: NoteItem) {
        viewModelScope.launch {
            val current = settings.value.notes
            val exists = current.any { it.id == note.id }
            val updated = if (exists) {
                current.map { if (it.id == note.id) note else it }
            } else {
                listOf(note) + current
            }.sortedByDescending { it.updatedAtMillis }
            prefsRepository.setNotes(updated)
            roomRepository.logActivity("Notes", "Saved note", note.title.ifBlank { "Untitled" })
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            prefsRepository.setNotes(settings.value.notes.filterNot { it.id == noteId })
            showToast("Note deleted")
        }
    }

    // Calendar events persistence
    fun addCalendarEvent(dateIso: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val ev = CalendarEventItem(
                id = UUID.randomUUID().toString(),
                dateIso = dateIso,
                title = title.trim(),
            )
            prefsRepository.setCalendarEvents(settings.value.calendarEvents + ev)
            addNotification("Calendar reminder added", "$dateIso: ${ev.title}")
        }
    }

    fun deleteCalendarEvent(id: String) {
        viewModelScope.launch {
            prefsRepository.setCalendarEvents(settings.value.calendarEvents.filterNot { it.id == id })
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            prefsRepository.resetAllSettings()
            showToast("Launcher settings reset to defaults")
        }
    }

    // Feature Expansion Actions
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch {
        prefsRepository.setAccentPreset(preset)
        showToast("Accent color: ${preset.label}")
    }

    fun setKeyboardShortcutsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setKeyboardShortcutsEnabled(enabled)
        showToast(if (enabled) "Keyboard shortcuts enabled" else "Keyboard shortcuts disabled")
    }

    fun captureClipboardText(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || settings.value.clipboardPaused) return
        viewModelScope.launch {
            val current = settings.value.clipboardHistory
            val existing = current.firstOrNull { it.text == clean }
            val updated = if (existing != null) {
                listOf(existing.copy(timestampMillis = System.currentTimeMillis())) + current.filterNot { it.id == existing.id }
            } else {
                listOf(ClipboardEntry(UUID.randomUUID().toString(), clean, System.currentTimeMillis(), pinned = false)) + current
            }.take(50)
            prefsRepository.setClipboardHistory(updated)
        }
    }

    fun toggleClipboardPin(id: String) = viewModelScope.launch {
        val updated = settings.value.clipboardHistory.map {
            if (it.id == id) it.copy(pinned = !it.pinned) else it
        }
        prefsRepository.setClipboardHistory(updated)
    }

    fun deleteClipboardEntry(id: String) = viewModelScope.launch {
        prefsRepository.setClipboardHistory(settings.value.clipboardHistory.filterNot { it.id == id })
    }

    fun clearClipboardHistory() = viewModelScope.launch {
        prefsRepository.setClipboardHistory(settings.value.clipboardHistory.filter { it.pinned })
        showToast("Cleared unpinned clipboard items")
    }

    fun setClipboardPaused(paused: Boolean) = viewModelScope.launch {
        prefsRepository.setClipboardPaused(paused)
        showToast(if (paused) "Clipboard history paused" else "Clipboard history resumed")
    }

    fun togglePdfBookmark(docKey: String, pageIndex: Int) = viewModelScope.launch {
        val map = settings.value.pdfBookmarks.toMutableMap()
        val set = map[docKey].orEmpty().toMutableSet()
        val added = if (pageIndex in set) {
            set.remove(pageIndex); false
        } else {
            set.add(pageIndex); true
        }
        if (set.isEmpty()) map.remove(docKey) else map[docKey] = set
        prefsRepository.setPdfBookmarks(map)
        showToast(if (added) "Bookmarked page ${pageIndex + 1}" else "Removed bookmark")
    }

    fun searchWebInBrowser(query: String) {
        val prefix = settings.value.browserSettings.defaultSearchEngine.queryPrefix
        val url = if (query.startsWith("http://") || query.startsWith("https://")) query
        else prefix + Uri.encode(query)
        openUrlInBrowser(url)
    }

    suspend fun exportBackupJson(): String = prefsRepository.exportBackupJson()
    suspend fun importBackupJson(rawJson: String): Boolean = prefsRepository.importBackupJson(rawJson)

    // ==================== ULTIMATE DESKTOP PACK ACTIONS ====================

    fun logActivity(category: String, title: String, detail: String = "") {
        viewModelScope.launch { roomRepository.logActivity(category, title, detail) }
    }

    fun deleteActivity(id: Long) = viewModelScope.launch { roomRepository.deleteActivity(id) }
    fun clearActivities() = viewModelScope.launch { roomRepository.clearActivities(); showToast("Activity history cleared") }

    // Sticky Notes (Room)
    fun upsertStickyNote(note: StickyNoteEntity) = viewModelScope.launch {
        roomRepository.upsertStickyNote(note)
    }

    fun createQuickStickyNote() = viewModelScope.launch {
        val count = stickyNotes.value.size
        val note = StickyNoteEntity(
            id = UUID.randomUUID().toString(),
            title = "Sticky Note ${count + 1}",
            content = "",
            isPinnedToDesktop = true,
            xDp = 24f + (count % 4) * 20f,
            yDp = 128f + (count % 4) * 24f,
        )
        roomRepository.upsertStickyNote(note)
        roomRepository.logActivity("Notes", "Created sticky note", note.title)
        openWindow(WindowType.STICKY_NOTES)
    }

    fun deleteStickyNote(id: String) = viewModelScope.launch { roomRepository.deleteStickyNote(id) }
    fun moveStickyNote(id: String, xDp: Float, yDp: Float) = viewModelScope.launch { roomRepository.moveStickyNote(id, xDp, yDp) }
    fun setStickyNotePinned(id: String, pinned: Boolean) = viewModelScope.launch { roomRepository.setStickyNotePinned(id, pinned) }

    // Desktop Profiles (Room)
    fun applyDesktopProfile(profile: DesktopProfileEntity) = viewModelScope.launch {
        prefsRepository.setActiveProfileId(profile.id)
        prefsRepository.setThemeMode(runCatching { ThemeMode.valueOf(profile.themeMode) }.getOrDefault(ThemeMode.DARK))
        prefsRepository.setAccentPreset(runCatching { AccentPreset.valueOf(profile.accentPreset) }.getOrDefault(AccentPreset.BLUE))
        prefsRepository.setWallpaperPreset(profile.wallpaperPresetId)
        prefsRepository.setIconSize(runCatching { IconSizePreset.valueOf(profile.iconSize) }.getOrDefault(IconSizePreset.MEDIUM))
        prefsRepository.setTaskbarAlignment(runCatching { TaskbarAlignment.valueOf(profile.taskbarAlignment) }.getOrDefault(TaskbarAlignment.CENTER))
        prefsRepository.setTaskbarVisible(profile.taskbarVisible)
        prefsRepository.setTaskbarAutoHide(profile.taskbarAutoHide)
        prefsRepository.setStartMenuLayout(runCatching { StartMenuLayout.valueOf(profile.startMenuLayout) }.getOrDefault(StartMenuLayout.DEFAULT))
        prefsRepository.setShowDesktopClock(profile.showDesktopClock)
        val cur = settings.value
        prefsRepository.setWindowAppearance(profile.windowOpacity, cur.windowCornerRadiusDp, cur.windowShadowEnabled)
        roomRepository.logActivity("Profiles", "Switched profile", profile.name)
        logTimelineIfEnabled("Profile", "Applied profile: ${profile.name}", profile.description, buildLayoutSnapshotJson())
        showToast("Applied ${profile.name}")
    }

    fun saveCurrentAsProfile(name: String, description: String) = viewModelScope.launch {
        val s = settings.value
        val profile = DesktopProfileEntity(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim().ifBlank { "Custom Profile" },
            description = description.trim().ifBlank { "Saved launcher appearance & taskbar layout." },
            isBuiltIn = false,
            themeMode = s.themeMode.name,
            accentPreset = s.accentPreset.name,
            wallpaperPresetId = s.wallpaperPresetId,
            iconSize = s.iconSize.name,
            taskbarAlignment = s.taskbarAlignment.name,
            taskbarVisible = s.taskbarVisible,
            taskbarAutoHide = s.taskbarAutoHide,
            startMenuLayout = s.startMenuLayout.name,
            showDesktopClock = s.showDesktopClockWidget,
            windowOpacity = s.windowOpacity,
        )
        roomRepository.saveProfile(profile)
        prefsRepository.setActiveProfileId(profile.id)
        roomRepository.logActivity("Profiles", "Saved profile", profile.name)
        showToast("Saved ${profile.name}")
    }

    fun renameProfile(profile: DesktopProfileEntity, newName: String) = viewModelScope.launch {
        roomRepository.saveProfile(profile.copy(name = newName.trim().ifBlank { profile.name }, updatedAtMillis = System.currentTimeMillis()))
    }

    fun deleteCustomProfile(id: String) = viewModelScope.launch {
        roomRepository.deleteCustomProfile(id)
        if (settings.value.activeProfileId == id) prefsRepository.setActiveProfileId("profile_personal")
        showToast("Deleted custom profile")
    }

    // Smart Search & Suggestions
    fun saveRecentSearch(query: String) = viewModelScope.launch {
        val clean = query.trim()
        if (clean.isEmpty()) return@launch
        val next = (listOf(clean) + settings.value.recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(15)
        prefsRepository.setRecentSearches(next)
    }

    fun setIndexedFolderUri(uri: String?) = viewModelScope.launch { prefsRepository.setIndexedFolderUri(uri) }
    fun setUsageTrackingEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setUsageTrackingEnabled(enabled) }
    fun setSuggestionPinned(key: String, pinned: Boolean) = viewModelScope.launch { roomRepository.setSuggestionPinned(key, pinned) }
    fun setSuggestionHidden(key: String, hidden: Boolean) = viewModelScope.launch { roomRepository.setSuggestionHidden(key, hidden) }
    fun clearAppUsage() = viewModelScope.launch { roomRepository.clearAppUsage(); showToast("Cleared suggestion usage data") }

    // Desktop View / Sort
    fun setDesktopSortMode(mode: String) = viewModelScope.launch {
        prefsRepository.setDesktopSortMode(mode)
        showToast("Sorted desktop icons: ${mode.lowercase().replaceFirstChar(Char::uppercase)}")
    }

    fun setDesktopViewMode(mode: String) = viewModelScope.launch {
        prefsRepository.setDesktopViewMode(mode)
        showToast("Desktop view: ${mode.lowercase().replaceFirstChar(Char::uppercase)}")
    }

    // Window Appearance
    fun setWindowAppearance(opacity: Float, cornerRadiusDp: Float, shadowEnabled: Boolean) = viewModelScope.launch {
        prefsRepository.setWindowAppearance(opacity, cornerRadiusDp, shadowEnabled)
    }

    // Wallpaper Slideshow
    fun setSlideshowFolderUri(uri: String?) = viewModelScope.launch { prefsRepository.setSlideshowFolderUri(uri) }
    fun setSlideshowConfig(enabled: Boolean, intervalMinutes: Int, randomOrder: Boolean) = viewModelScope.launch {
        prefsRepository.setSlideshowConfig(enabled, intervalMinutes, randomOrder)
    }
    fun setSlideshowCurrentIndex(index: Int) = viewModelScope.launch { prefsRepository.setSlideshowCurrentIndex(index) }

    // Nearby Share history
    fun logNearbyTransfer(direction: String, fileName: String, peerName: String, sizeBytes: Long, status: String) = viewModelScope.launch {
        roomRepository.logNearbyTransfer(direction, fileName, peerName, sizeBytes, status)
        roomRepository.logActivity("Nearby", "$direction $fileName", "$peerName ($status)")
    }

    // App-Level Custom Lock Overlay (salted SHA-256 PIN)
    fun setLockOverlayEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setLockOverlayEnabled(enabled) }
    fun setLockGreeting(greeting: String) = viewModelScope.launch { prefsRepository.setLockGreeting(greeting) }
    fun setHidePrivateNotesOnDesktop(hide: Boolean) = viewModelScope.launch { prefsRepository.setHidePrivateNotesOnDesktop(hide) }
    fun showLockOverlay() { _uiState.update { it.copy(isLockOverlayVisible = true) } }
    fun dismissLockOverlay() { _uiState.update { it.copy(isLockOverlayVisible = false) } }

    fun setLockPin(rawPin: String?) = viewModelScope.launch {
        if (rawPin.isNullOrBlank()) {
            prefsRepository.setLockPin(null, null)
        } else {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
            val hashB64 = hashPinWithSalt(rawPin, salt)
            prefsRepository.setLockPin(hashB64, saltB64)
        }
    }

    fun verifyLockPin(candidate: String): Boolean {
        val hash = settings.value.lockPinHash ?: return true
        val saltB64 = settings.value.lockPinSalt ?: return false
        val salt = runCatching { Base64.decode(saltB64, Base64.NO_WRAP) }.getOrNull() ?: return false
        return MessageDigest.isEqual(
            hashPinWithSalt(candidate, salt).toByteArray(Charsets.UTF_8),
            hash.toByteArray(Charsets.UTF_8),
        )
    }

    private fun hashPinWithSalt(pin: String, salt: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(md.digest(), Base64.NO_WRAP)
    }

    // Focus Mode Timer
    fun setFocusPreferences(hideWidgets: Boolean, hideSuggestions: Boolean) = viewModelScope.launch {
        prefsRepository.setFocusPreferences(hideWidgets, hideSuggestions)
    }

    fun startFocusSession(minutes: Int) {
        focusTimerJob?.cancel()
        val safeMin = minutes.coerceIn(1, 240)
        val total = safeMin * 60
        val startedAt = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                focusTimer = FocusTimerState(
                    isActive = true,
                    isPaused = false,
                    targetMinutes = safeMin,
                    remainingSeconds = total,
                    totalSeconds = total,
                    startedAtMillis = startedAt,
                )
            )
        }
        logActivity("Focus", "Started ${safeMin}m focus session")
        launchFocusTicker()
    }

    fun pauseFocusSession() {
        _uiState.update { it.copy(focusTimer = it.focusTimer.copy(isPaused = true)) }
    }

    fun resumeFocusSession() {
        _uiState.update { it.copy(focusTimer = it.focusTimer.copy(isPaused = false)) }
    }

    fun stopFocusSession() {
        focusTimerJob?.cancel()
        val cur = _uiState.value.focusTimer
        if (cur.isActive) {
            viewModelScope.launch {
                roomRepository.logFocusSession(cur.targetMinutes, false, cur.startedAtMillis, System.currentTimeMillis())
                roomRepository.logActivity("Focus", "Ended focus session early", "${cur.targetMinutes}m target")
            }
        }
        _uiState.update { it.copy(focusTimer = FocusTimerState(targetMinutes = cur.targetMinutes)) }
        showToast("Focus session ended")
    }

    fun clearFocusSessions() = viewModelScope.launch { roomRepository.clearFocusSessions() }

    private fun launchFocusTicker() {
        focusTimerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val cur = _uiState.value.focusTimer
                if (!cur.isActive) break
                if (cur.isPaused) continue
                val nextRem = (cur.remainingSeconds - 1).coerceAtLeast(0)
                if (nextRem == 0) {
                    roomRepository.logFocusSession(cur.targetMinutes, true, cur.startedAtMillis, System.currentTimeMillis())
                    roomRepository.logActivity("Focus", "Completed ${cur.targetMinutes}m focus session")
                    addNotification("Focus session complete", "Nice work! You finished ${cur.targetMinutes} minutes.")
                    postFocusCompleteNotification(cur.targetMinutes)
                    _uiState.update { it.copy(focusTimer = FocusTimerState(targetMinutes = cur.targetMinutes)) }
                    showToast("Focus session complete!")
                    break
                } else {
                    _uiState.update { it.copy(focusTimer = cur.copy(remainingSeconds = nextRem)) }
                }
            }
        }
    }

    private fun postFocusCompleteNotification(minutes: Int) {
        val app = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = "lt_focus_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "LT Focus Mode", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val notif = NotificationCompat.Builder(app, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Focus Session Complete")
            .setContentText("You completed your $minutes-minute LT Focus session.")
            .setAutoCancel(true)
            .build()
        nm.notify(4102, notif)
    }

    // ==================== ULTIMATE EXPERIENCE 2.0 ACTIONS ====================

    private fun buildLayoutSnapshotJson(): String {
        val s = settings.value
        return JSONObject().apply {
            put("themeMode", s.themeMode.name)
            put("accentPreset", s.accentPreset.name)
            put("wallpaperPresetId", s.wallpaperPresetId)
            put("iconSize", s.iconSize.name)
            put("taskbarAlignment", s.taskbarAlignment.name)
            put("taskbarAutoHide", s.taskbarAutoHide)
            put("showDesktopClockWidget", s.showDesktopClockWidget)
            put("windowOpacity", s.windowOpacity.toDouble())
        }.toString()
    }

    private fun logTimelineIfEnabled(category: String, title: String, detail: String = "", snapshotJson: String? = null) {
        if (!settings.value.timelineTrackingEnabled) return
        viewModelScope.launch {
            roomRepository.logTimeline(category, title, detail, snapshotJson)
        }
    }

    // Office Suite
    fun upsertOfficeDoc(doc: OfficeDocumentEntity) = viewModelScope.launch {
        roomRepository.upsertOfficeDoc(doc)
        logTimelineIfEnabled("Note", "Saved ${doc.docType.lowercase()}: ${doc.title}")
    }
    fun deleteOfficeDoc(id: String) = viewModelScope.launch { roomRepository.deleteOfficeDoc(id) }

    // E-book Reader
    fun upsertEbook(book: EbookRecordEntity) = viewModelScope.launch { roomRepository.upsertEbook(book) }
    fun deleteEbook(id: String) = viewModelScope.launch { roomRepository.deleteEbook(id) }
    fun setEbookPreferences(theme: String, fontSizeSp: Float, lineSpacing: Float) = viewModelScope.launch {
        prefsRepository.setEbookPreferences(theme, fontSizeSp, lineSpacing)
    }

    // AI Desktop
    fun observeAiMessages(convId: String): Flow<List<AiMessageEntity>> = roomRepository.observeAiMessages(convId)
    fun upsertAiConversation(conv: AiConversationEntity) = viewModelScope.launch { roomRepository.upsertAiConversation(conv) }
    fun insertAiMessage(msg: AiMessageEntity) = viewModelScope.launch { roomRepository.insertAiMessage(msg) }
    fun deleteAiConversation(convId: String) = viewModelScope.launch { roomRepository.deleteAiConversation(convId) }
    fun saveAiConfig(onlineEnabled: Boolean, endpointUrl: String, apiKey: String, modelName: String) = viewModelScope.launch {
        prefsRepository.setAiConfig(onlineEnabled, endpointUrl, apiKey, modelName)
        showToast(if (onlineEnabled) "AI Online mode configured" else "AI switched to Offline mode")
    }

    // Dev Studio & Web Studio
    fun upsertStudioProject(project: StudioProjectEntity) = viewModelScope.launch { roomRepository.upsertStudioProject(project) }
    fun deleteStudioProject(id: String) = viewModelScope.launch { roomRepository.deleteStudioProject(id) }

    // Game Center
    fun upsertGameFavorite(game: GameFavoriteEntity) = viewModelScope.launch { roomRepository.upsertGameFavorite(game) }

    // Workspaces
    fun applyWorkspace(ws: WorkspaceEntity) = viewModelScope.launch {
        prefsRepository.setActiveWorkspaceId(ws.id)
        prefsRepository.setThemeMode(runCatching { ThemeMode.valueOf(ws.themeMode) }.getOrDefault(ThemeMode.DARK))
        prefsRepository.setAccentPreset(runCatching { AccentPreset.valueOf(ws.accentPreset) }.getOrDefault(AccentPreset.BLUE))
        prefsRepository.setWallpaperPreset(ws.wallpaperPresetId)
        prefsRepository.setIconSize(runCatching { IconSizePreset.valueOf(ws.iconSize) }.getOrDefault(IconSizePreset.MEDIUM))
        prefsRepository.setTaskbarAlignment(runCatching { TaskbarAlignment.valueOf(ws.taskbarAlignment) }.getOrDefault(TaskbarAlignment.CENTER))
        prefsRepository.setTaskbarAutoHide(ws.taskbarAutoHide)
        prefsRepository.setShowDesktopClock(ws.showDesktopClock)
        val cur = settings.value
        prefsRepository.setWindowAppearance(ws.windowOpacity, cur.windowCornerRadiusDp, cur.windowShadowEnabled)
        roomRepository.logActivity("Workspaces", "Switched workspace", ws.name)
        logTimelineIfEnabled("Workspace", "Switched to ${ws.name}", ws.description, buildLayoutSnapshotJson())
        showToast("Workspace: ${ws.name}")
    }

    fun switchToGamingWorkspace() {
        val gaming = workspaces.value.firstOrNull { it.id == "ws_gaming" || it.name.equals("Gaming", ignoreCase = true) }
        if (gaming != null) applyWorkspace(gaming) else showToast("Gaming workspace not found")
    }

    fun saveCurrentAsWorkspace(name: String, description: String) = viewModelScope.launch {
        val s = settings.value
        val ws = WorkspaceEntity(
            id = "ws_custom_${UUID.randomUUID()}",
            name = name.trim().ifBlank { "Custom Workspace" },
            description = description.trim().ifBlank { "Custom launcher workspace" },
            isBuiltIn = false,
            themeMode = s.themeMode.name,
            accentPreset = s.accentPreset.name,
            wallpaperPresetId = s.wallpaperPresetId,
            iconSize = s.iconSize.name,
            taskbarAlignment = s.taskbarAlignment.name,
            taskbarAutoHide = s.taskbarAutoHide,
            showDesktopClock = s.showDesktopClockWidget,
            windowOpacity = s.windowOpacity,
        )
        roomRepository.upsertWorkspace(ws)
        prefsRepository.setActiveWorkspaceId(ws.id)
        logTimelineIfEnabled("Workspace", "Created workspace: ${ws.name}", ws.description, buildLayoutSnapshotJson())
        showToast("Saved workspace ${ws.name}")
    }

    fun saveSnapshotToWorkspace(ws: WorkspaceEntity) = viewModelScope.launch {
        val s = settings.value
        val updated = ws.copy(
            themeMode = s.themeMode.name,
            accentPreset = s.accentPreset.name,
            wallpaperPresetId = s.wallpaperPresetId,
            iconSize = s.iconSize.name,
            taskbarAlignment = s.taskbarAlignment.name,
            taskbarAutoHide = s.taskbarAutoHide,
            showDesktopClock = s.showDesktopClockWidget,
            windowOpacity = s.windowOpacity,
            updatedAtMillis = System.currentTimeMillis(),
        )
        roomRepository.upsertWorkspace(updated)
        logTimelineIfEnabled("Workspace", "Updated layout: ${ws.name}", snapshotJson = buildLayoutSnapshotJson())
        showToast("Updated ${ws.name} layout")
    }

    fun renameWorkspace(ws: WorkspaceEntity, newName: String, newDesc: String) = viewModelScope.launch {
        roomRepository.upsertWorkspace(
            ws.copy(
                name = newName.ifBlank { ws.name },
                description = newDesc.ifBlank { ws.description },
                updatedAtMillis = System.currentTimeMillis(),
            )
        )
    }

    fun updateWorkspaceNotes(ws: WorkspaceEntity, notes: String) = viewModelScope.launch {
        roomRepository.upsertWorkspace(ws.copy(workspaceNotes = notes, updatedAtMillis = System.currentTimeMillis()))
        showToast("Workspace notes saved")
    }

    fun deleteCustomWorkspace(id: String) = viewModelScope.launch {
        roomRepository.deleteCustomWorkspace(id)
        if (settings.value.activeWorkspaceId == id) prefsRepository.setActiveWorkspaceId("ws_personal")
        logTimelineIfEnabled("Workspace", "Deleted custom workspace")
        showToast("Custom workspace deleted")
    }

    // Desktop Timeline
    fun setTimelineTrackingEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setTimelineTrackingEnabled(enabled)
        showToast(if (enabled) "Timeline tracking enabled" else "Timeline tracking paused")
    }

    fun restoreTimelineSnapshot(snapshotJson: String) = viewModelScope.launch {
        runCatching {
            val obj = JSONObject(snapshotJson)
            obj.optString("themeMode").takeIf { it.isNotBlank() }?.let {
                prefsRepository.setThemeMode(runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.DARK))
            }
            obj.optString("accentPreset").takeIf { it.isNotBlank() }?.let {
                prefsRepository.setAccentPreset(runCatching { AccentPreset.valueOf(it) }.getOrDefault(AccentPreset.BLUE))
            }
            obj.optString("wallpaperPresetId").takeIf { it.isNotBlank() }?.let {
                prefsRepository.setWallpaperPreset(it)
            }
            obj.optString("iconSize").takeIf { it.isNotBlank() }?.let {
                prefsRepository.setIconSize(runCatching { IconSizePreset.valueOf(it) }.getOrDefault(IconSizePreset.MEDIUM))
            }
            obj.optString("taskbarAlignment").takeIf { it.isNotBlank() }?.let {
                prefsRepository.setTaskbarAlignment(runCatching { TaskbarAlignment.valueOf(it) }.getOrDefault(TaskbarAlignment.CENTER))
            }
            if (obj.has("taskbarAutoHide")) prefsRepository.setTaskbarAutoHide(obj.getBoolean("taskbarAutoHide"))
            if (obj.has("showDesktopClockWidget")) prefsRepository.setShowDesktopClock(obj.getBoolean("showDesktopClockWidget"))
            if (obj.has("windowOpacity")) {
                val cur = settings.value
                prefsRepository.setWindowAppearance(obj.getDouble("windowOpacity").toFloat(), cur.windowCornerRadiusDp, cur.windowShadowEnabled)
            }
            showToast("Desktop snapshot restored")
        }.onFailure {
            showToast("Could not restore snapshot")
        }
    }

    fun deleteTimelineItem(id: Long) = viewModelScope.launch { roomRepository.deleteTimelineItem(id) }
    fun clearTimeline() = viewModelScope.launch { roomRepository.clearTimeline(); showToast("Timeline cleared") }

    // System Diagnostics
    fun saveDiagnosticReport(summary: String, reportText: String, passed: Int, total: Int) = viewModelScope.launch {
        roomRepository.saveDiagnosticReport(summary, reportText, passed, total)
        logTimelineIfEnabled("App", "Ran System Diagnostics", summary)
    }
    fun clearDiagnosticReports() = viewModelScope.launch {
        roomRepository.clearDiagnosticReports()
        showToast("Diagnostic history cleared")
    }

    // ==================== ULTIMATE EXPERIENCE 3.0 ACTIONS ====================

    // Security & Vault
    fun saveAppLockConfig(enabled: Boolean, timeoutMin: Int, modules: Set<String>) = viewModelScope.launch {
        prefsRepository.setAppLockConfig(enabled, timeoutMin, modules)
    }
    fun upsertVaultFile(file: VaultFileEntity) = viewModelScope.launch { roomRepository.upsertVaultFile(file) }
    fun deleteVaultFile(id: String) = viewModelScope.launch { roomRepository.deleteVaultFile(id) }

    // Backup History
    fun insertBackupRecord(record: BackupRecordEntity) = viewModelScope.launch { roomRepository.insertBackupRecord(record) }
    fun deleteBackupRecord(id: Long) = viewModelScope.launch { roomRepository.deleteBackupRecord(id) }

    // Daily Planner
    fun upsertPlannerTask(task: PlannerTaskEntity) = viewModelScope.launch { roomRepository.upsertPlannerTask(task) }
    fun deletePlannerTask(id: String) = viewModelScope.launch { roomRepository.deletePlannerTask(id) }

    // Habit Tracker
    fun upsertHabit(habit: HabitEntity) = viewModelScope.launch { roomRepository.upsertHabit(habit) }
    fun deleteHabit(id: String) = viewModelScope.launch { roomRepository.deleteHabit(id) }
    fun toggleHabitCheckin(habitId: String, dateIso: String, completed: Boolean) = viewModelScope.launch {
        roomRepository.setHabitCheckin(habitId, dateIso, completed)
    }

    // Pomodoro Timer
    private fun pomodoroDurationSeconds(mode: String): Int {
        val s = settings.value
        val mins = when (mode) {
            "SHORT_BREAK" -> s.pomodoroShortBreakMin
            "LONG_BREAK" -> s.pomodoroLongBreakMin
            else -> s.pomodoroFocusMin
        }
        return mins * 60
    }

    fun selectPomodoroMode(mode: String) {
        pomodoroJob?.cancel()
        val secs = pomodoroDurationSeconds(mode)
        _uiState.update {
            it.copy(pomodoroTimer = it.pomodoroTimer.copy(mode = mode, isRunning = false, isPaused = false, totalSeconds = secs, remainingSeconds = secs))
        }
    }

    fun startPomodoro() {
        pomodoroJob?.cancel()
        val cur = _uiState.value.pomodoroTimer
        val secs = if (cur.remainingSeconds > 0) cur.remainingSeconds else pomodoroDurationSeconds(cur.mode)
        _uiState.update {
            it.copy(pomodoroTimer = cur.copy(isRunning = true, isPaused = false, totalSeconds = if (cur.totalSeconds > 0) cur.totalSeconds else secs, remainingSeconds = secs, startedAtMillis = System.currentTimeMillis()))
        }
        pomodoroJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val t = _uiState.value.pomodoroTimer
                if (!t.isRunning) break
                if (t.isPaused) continue
                val next = (t.remainingSeconds - 1).coerceAtLeast(0)
                if (next == 0) {
                    val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    val mins = (t.totalSeconds / 60).coerceAtLeast(1)
                    roomRepository.insertPomodoroSession(PomodoroSessionEntity(mode = t.mode, durationMinutes = mins, completed = true, dateIso = dateIso, startedAtMillis = t.startedAtMillis, endedAtMillis = System.currentTimeMillis()))
                    if (settings.value.pomodoroSoundEnabled) playPomodoroChime()
                    val nextCompleted = if (t.mode == "FOCUS") t.completedFocusCount + 1 else t.completedFocusCount
                    val nextMode = if (t.mode == "FOCUS") {
                        if (nextCompleted % settings.value.pomodoroSessionsBeforeLong == 0) "LONG_BREAK" else "SHORT_BREAK"
                    } else "FOCUS"
                    val nextSecs = pomodoroDurationSeconds(nextMode)
                    addNotification("Pomodoro complete", "${t.mode.replace("_", " ")} finished! Next: ${nextMode.replace("_", " ")}.")
                    _uiState.update { it.copy(pomodoroTimer = PomodoroTimerState(mode = nextMode, totalSeconds = nextSecs, remainingSeconds = nextSecs, completedFocusCount = nextCompleted)) }
                    showToast("Pomodoro complete!")
                    break
                } else {
                    _uiState.update { it.copy(pomodoroTimer = t.copy(remainingSeconds = next)) }
                }
            }
        }
    }

    fun pausePomodoro() { _uiState.update { it.copy(pomodoroTimer = it.pomodoroTimer.copy(isPaused = true)) } }
    fun resumePomodoro() { _uiState.update { it.copy(pomodoroTimer = it.pomodoroTimer.copy(isPaused = false)) } }
    fun stopPomodoro() {
        pomodoroJob?.cancel()
        val t = _uiState.value.pomodoroTimer
        if (t.isRunning) {
            viewModelScope.launch {
                val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                roomRepository.insertPomodoroSession(PomodoroSessionEntity(mode = t.mode, durationMinutes = (t.totalSeconds / 60).coerceAtLeast(1), completed = false, dateIso = dateIso, startedAtMillis = t.startedAtMillis, endedAtMillis = System.currentTimeMillis()))
            }
        }
        val secs = pomodoroDurationSeconds(t.mode)
        _uiState.update { it.copy(pomodoroTimer = t.copy(isRunning = false, isPaused = false, totalSeconds = secs, remainingSeconds = secs)) }
    }
    fun resetPomodoro() {
        pomodoroJob?.cancel()
        val t = _uiState.value.pomodoroTimer
        val secs = pomodoroDurationSeconds(t.mode)
        _uiState.update { it.copy(pomodoroTimer = t.copy(isRunning = false, isPaused = false, totalSeconds = secs, remainingSeconds = secs)) }
    }
    fun skipPomodoroBreak() = selectPomodoroMode("FOCUS")
    fun savePomodoroConfig(focusMin: Int, shortMin: Int, longMin: Int, beforeLong: Int, goal: Int, sound: Boolean) = viewModelScope.launch {
        prefsRepository.setPomodoroConfig(focusMin, shortMin, longMin, beforeLong, goal, sound)
    }
    fun clearPomodoroSessions() = viewModelScope.launch { roomRepository.clearPomodoroSessions() }

    // Widgets Studio
    fun upsertDesktopWidget(widget: DesktopWidgetConfigEntity) = viewModelScope.launch { roomRepository.upsertDesktopWidget(widget) }
    fun deleteDesktopWidget(id: String) = viewModelScope.launch { roomRepository.deleteDesktopWidget(id) }
    fun clearDesktopWidgets() = viewModelScope.launch { roomRepository.clearDesktopWidgets() }

    // Window Manager Pro Layouts
    fun saveCurrentWindowLayout(name: String) = viewModelScope.launch {
        val arr = JSONArray().apply {
            _uiState.value.windows.forEach { w ->
                put(JSONObject().apply {
                    put("type", w.type.name)
                    put("snap", w.snapLayout.name)
                    put("desktopIndex", w.desktopIndex)
                })
            }
        }
        roomRepository.upsertWindowLayout(WindowLayoutEntity(UUID.randomUUID().toString(), name, arr.toString()))
        showToast("Saved window layout \"$name\"")
    }

    fun restoreWindowLayout(layout: WindowLayoutEntity) {
        runCatching {
            val arr = JSONArray(layout.windowsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val wt = runCatching { WindowType.valueOf(o.getString("type")) }.getOrNull() ?: continue
                val snap = runCatching { SnapLayout.valueOf(o.optString("snap", "FLOATING")) }.getOrDefault(SnapLayout.FLOATING)
                openWindow(wt)
                _uiState.value.windows.firstOrNull { it.type == wt }?.let { win -> applyWindowSnap(win.id, snap) }
            }
            showToast("Restored layout \"${layout.name}\"")
        }.onFailure { showToast("Could not restore layout") }
    }

    fun deleteWindowLayout(id: String) = viewModelScope.launch { roomRepository.deleteWindowLayout(id) }

    // Accessibility Suite
    fun saveAccessibilityConfig(fontScale: Float, highContrast: Boolean, reducedMotion: Boolean, simplifiedDesktop: Boolean, largeTouch: Boolean, visibleFocus: Boolean) = viewModelScope.launch {
        prefsRepository.setAccessibilityConfig(fontScale, highContrast, reducedMotion, simplifiedDesktop, largeTouch, visibleFocus)
    }

    // Personalization Studio
    fun savePersonalizationMetrics(taskbarHeightDp: Float, taskbarOpacity: Float, iconSpacingDp: Float) = viewModelScope.launch {
        prefsRepository.setPersonalizationMetrics(taskbarHeightDp, taskbarOpacity, iconSpacingDp)
    }
    fun importThemeJson(raw: String) = viewModelScope.launch {
        runCatching {
            val o = JSONObject(raw)
            o.optString("themeMode").takeIf { it.isNotBlank() }?.let { prefsRepository.setThemeMode(ThemeMode.valueOf(it)) }
            o.optString("accentPreset").takeIf { it.isNotBlank() }?.let { prefsRepository.setAccentPreset(AccentPreset.valueOf(it)) }
            o.optString("wallpaperPresetId").takeIf { it.isNotBlank() }?.let { prefsRepository.setWallpaperPreset(it) }
            o.optString("iconSize").takeIf { it.isNotBlank() }?.let { prefsRepository.setIconSize(IconSizePreset.valueOf(it)) }
            o.optString("taskbarAlignment").takeIf { it.isNotBlank() }?.let { prefsRepository.setTaskbarAlignment(TaskbarAlignment.valueOf(it)) }
            val h = o.optDouble("taskbarHeightDp", settings.value.taskbarHeightDp.toDouble()).toFloat()
            val op = o.optDouble("taskbarOpacity", settings.value.taskbarOpacity.toDouble()).toFloat()
            val sp = o.optDouble("iconSpacingDp", settings.value.iconSpacingDp.toDouble()).toFloat()
            prefsRepository.setPersonalizationMetrics(h, op, sp)
            showToast("Imported theme JSON")
        }.onFailure { showToast("Invalid theme JSON") }
    }

    // Diagram Studio & Mind Map
    fun upsertDiagramProject(project: DiagramProjectEntity) = viewModelScope.launch { roomRepository.upsertDiagramProject(project) }
    fun deleteDiagramProject(id: String) = viewModelScope.launch { roomRepository.deleteDiagramProject(id) }
    fun upsertMindMapProject(project: MindMapProjectEntity) = viewModelScope.launch { roomRepository.upsertMindMapProject(project) }
    fun deleteMindMapProject(id: String) = viewModelScope.launch { roomRepository.deleteMindMapProject(id) }

    // Local Server
    fun saveLocalServerConfig(port: Int, autoStop: Boolean) = viewModelScope.launch {
        prefsRepository.setLocalServerConfig(port, autoStop)
    }
    fun logLocalServer(level: String, message: String) = viewModelScope.launch { roomRepository.logLocalServer(level, message) }
    fun clearLocalServerLogs() = viewModelScope.launch { roomRepository.clearLocalServerLogs() }

    // ==================== ULTIMATE EXPERIENCE 4.0 ACTIONS ====================
    fun upsertMailAccount(account: MailAccountEntity) = viewModelScope.launch { roomRepository.upsertMailAccount(account) }
    fun deleteMailAccount(id: String) = viewModelScope.launch { roomRepository.deleteMailAccount(id) }
    fun upsertMailMessage(msg: MailMessageEntity) = viewModelScope.launch { roomRepository.upsertMailMessage(msg) }
    fun upsertMailMessages(msgs: List<MailMessageEntity>) = viewModelScope.launch { roomRepository.upsertMailMessages(msgs) }
    fun deleteMailMessage(id: String) = viewModelScope.launch { roomRepository.deleteMailMessage(id) }

    fun upsertLocalContact(contact: LocalContactEntity) = viewModelScope.launch { roomRepository.upsertLocalContact(contact) }
    fun deleteLocalContact(id: String) = viewModelScope.launch { roomRepository.deleteLocalContact(id) }

    fun upsertMeeting(meeting: MeetingEntity) = viewModelScope.launch { roomRepository.upsertMeeting(meeting) }
    fun deleteMeeting(id: String) = viewModelScope.launch { roomRepository.deleteMeeting(id) }

    fun upsertMediaProject(project: MediaProjectEntity) = viewModelScope.launch { roomRepository.upsertMediaProject(project) }
    fun deleteMediaProject(id: String) = viewModelScope.launch { roomRepository.deleteMediaProject(id) }

    fun upsertScreenshotRecord(record: ScreenshotRecordEntity) = viewModelScope.launch { roomRepository.upsertScreenshotRecord(record) }
    fun deleteScreenshotRecord(id: String) = viewModelScope.launch { roomRepository.deleteScreenshotRecord(id) }

    fun insertArchiveHistory(entry: ArchiveHistoryEntity) = viewModelScope.launch { roomRepository.insertArchiveHistory(entry) }
    fun clearArchiveHistory() = viewModelScope.launch { roomRepository.clearArchiveHistory() }

    fun insertFileComparison(entry: FileComparisonEntity) = viewModelScope.launch { roomRepository.insertFileComparison(entry) }
    fun clearFileComparisons() = viewModelScope.launch { roomRepository.clearFileComparisons() }

    fun upsertFlashcard(card: FlashcardEntity) = viewModelScope.launch { roomRepository.upsertFlashcard(card) }
    fun deleteFlashcard(id: String) = viewModelScope.launch { roomRepository.deleteFlashcard(id) }
    fun upsertQuiz(quiz: QuizRecordEntity) = viewModelScope.launch { roomRepository.upsertQuiz(quiz) }
    fun deleteQuiz(id: String) = viewModelScope.launch { roomRepository.deleteQuiz(id) }
    fun upsertVocab(entry: VocabEntryEntity) = viewModelScope.launch { roomRepository.upsertVocab(entry) }
    fun deleteVocab(id: String) = viewModelScope.launch { roomRepository.deleteVocab(id) }
    fun upsertFormula(entry: FormulaEntryEntity) = viewModelScope.launch { roomRepository.upsertFormula(entry) }
    fun deleteCustomFormula(id: String) = viewModelScope.launch { roomRepository.deleteCustomFormula(id) }
    fun insertStudySession(session: StudySessionEntity) = viewModelScope.launch { roomRepository.insertStudySession(session) }
    fun upsertExam(exam: ExamEntity) = viewModelScope.launch { roomRepository.upsertExam(exam) }
    fun deleteExam(id: String) = viewModelScope.launch { roomRepository.deleteExam(id) }

    fun upsertAutomationRule(rule: AutomationRuleEntity) = viewModelScope.launch { roomRepository.upsertAutomationRule(rule) }
    fun deleteAutomationRule(id: String) = viewModelScope.launch { roomRepository.deleteAutomationRule(id) }
    fun insertAutomationLog(log: AutomationLogEntity) = viewModelScope.launch { roomRepository.insertAutomationLog(log) }
    fun clearAutomationLogs() = viewModelScope.launch { roomRepository.clearAutomationLogs() }

    fun upsertWorkflow(wf: WorkflowEntity) = viewModelScope.launch { roomRepository.upsertWorkflow(wf) }
    fun deleteWorkflow(id: String) = viewModelScope.launch { roomRepository.deleteWorkflow(id) }
    fun insertWorkflowLog(log: WorkflowLogEntity) = viewModelScope.launch { roomRepository.insertWorkflowLog(log) }
    fun clearWorkflowLogs() = viewModelScope.launch { roomRepository.clearWorkflowLogs() }

    /** Executes only predefined safe internal launcher actions for Smart Automation & Workflow Builder. */
    fun executeSafeLauncherAction(actionType: String, actionValue: String) {
        when (actionType.uppercase()) {
            "OPEN_MODULE" -> {
                val wt = runCatching { WindowType.valueOf(actionValue.trim().uppercase()) }.getOrNull()
                if (wt != null) openWindow(wt) else showToast("Unknown module: $actionValue")
            }
            "SET_THEME" -> {
                val mode = if (actionValue.trim().equals("LIGHT", true)) ThemeMode.LIGHT else ThemeMode.DARK
                setThemeMode(mode)
                showToast("Theme set to ${mode.name}")
            }
            "START_TIMER" -> {
                openWindow(WindowType.POMODORO)
                startPomodoro()
            }
            "SHOW_NOTIFICATION" -> {
                addNotification("LT Automation", actionValue.ifBlank { "Scheduled action triggered" })
                showToast(actionValue.ifBlank { "Notification added" })
            }
            "CREATE_REMINDER" -> {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                addCalendarEvent(today, actionValue.ifBlank { "LT Reminder" })
            }
            else -> showToast(actionValue.ifBlank { "Action executed" })
        }
    }
}
