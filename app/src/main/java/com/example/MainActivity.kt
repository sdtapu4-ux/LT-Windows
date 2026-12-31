package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.KeyEvent
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.accessibility.AccessibilitySuiteApp
import com.example.activitycenter.ActivityCenterApp
import com.example.aidesktop.AiDesktopApp
import com.example.cloudstorage.CloudStorageApp
import com.example.diagramstudio.DiagramStudioApp
import com.example.habits.HabitTrackerApp
import com.example.localserver.LocalServerApp
import com.example.mindmap.MindMapApp
import com.example.personalization.PersonalizationStudioApp
import com.example.planner.DailyPlannerApp
import com.example.pomodoro.PomodoroApp
import com.example.security.SecurityPrivacyCenterApp
import com.example.widgetsstudio.WidgetsStudioApp
import com.example.windowmanagerpro.WindowManagerProApp
import com.example.archivemanager.ArchiveManagerApp
import com.example.audiostudio.AudioStudioApp
import com.example.automation.SmartAutomationApp
import com.example.communication.CommunicationSuiteApp
import com.example.education.EducationCenterApp
import com.example.filecomparator.FileComparatorApp
import com.example.gifstudio.GifStudioApp
import com.example.photostudio.PhotoStudioApp
import com.example.screenrecorder.ScreenRecorderApp
import com.example.screenshotstudio.ScreenshotStudioApp
import com.example.videostudio.VideoStudioApp
import com.example.workflow.WorkflowBuilderApp
import com.example.appsuggestions.SmartSuggestionsApp
import com.example.browser.LtBrowserApp
import com.example.builtinapps.CalculatorApp
import com.example.builtinapps.CalendarApp
import com.example.builtinapps.ClockApp
import com.example.builtinapps.ImageViewerApp
import com.example.builtinapps.NotepadApp
import com.example.builtinapps.SystemInfoApp
import com.example.codeeditor.CodeEditorApp
import com.example.commandcenter.CommandCenterApp
import com.example.customoverlay.LauncherLockOverlay
import com.example.customoverlay.LockOverlaySettingsApp
import com.example.datastore.ThemeMode
import com.example.desktop.DesktopScreen
import com.example.desktopprofiles.DesktopProfilesApp
import com.example.devstudio.DevStudioApp
import com.example.diagnostics.SystemDiagnosticsApp
import com.example.ebookreader.EbookReaderApp
import com.example.fileexplorer.FileExplorerApp
import com.example.focusmode.FocusModeApp
import com.example.gamecenter.GameCenterApp
import com.example.launcher.LauncherViewModel
import com.example.modules.AppStoreApp
import com.example.modules.BackupRestoreApp
import com.example.modules.ClipboardApp
import com.example.modules.KeyboardShortcutsApp
import com.example.modules.MediaPlayerApp
import com.example.modules.PaintApp
import com.example.modules.PdfReaderApp
import com.example.modules.QrScannerApp
import com.example.modules.RecycleBinApp
import com.example.modules.ShareCenterApp
import com.example.modules.TaskManagerApp
import com.example.modules.ThemeStudioApp
import com.example.modules.VoiceRecorderApp
import com.example.modules.WidgetsBoardApp
import com.example.modules.ZipManagerApp
import com.example.multidisplay.MultiDisplayApp
import com.example.nearbyshare.NearbyShareApp
import com.example.networkmonitor.NetworkMonitorApp
import com.example.notificationcenter.NotificationCenterOverlay
import com.example.office.OfficeHubApp
import com.example.office.SheetsApp
import com.example.office.SlidesApp
import com.example.office.WriterApp
import com.example.quicksettings.QuickSettingsOverlay
import com.example.scanner.ScannerApp
import com.example.settings.SettingsApp
import com.example.slideshow.SlideshowApp
import com.example.slideshow.listSlideshowImageUris
import com.example.smartsearch.SmartSearchApp
import com.example.startmenu.StartMenuOverlay
import com.example.stickynotes.StickyNotesApp
import com.example.storageanalyzer.StorageAnalyzerApp
import com.example.taskbar.TaskbarBar
import com.example.terminal.TerminalApp
import com.example.timeline.DesktopTimelineApp
import com.example.transparency.WindowTransparencyApp
import com.example.ui.theme.LocalAcrylicColors
import com.example.ui.theme.MyApplicationTheme
import com.example.wallpaper.DesktopWallpaperLayer
import com.example.webstudio.WebStudioApp
import com.example.windowmanager.DesktopWindowFrame
import com.example.windowmanager.SnapLayout
import com.example.windowmanager.TaskViewOverlay
import com.example.windowmanager.WindowType
import com.example.workspaces.WorkspaceManagerApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.random.Random

class MainActivity : FragmentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val currentDensity = LocalDensity.current
            val scaledDensity = remember(currentDensity, settings.a11yFontScale) {
                Density(currentDensity.density, currentDensity.fontScale * settings.a11yFontScale)
            }
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                MyApplicationTheme(darkTheme = darkTheme, accentPreset = settings.accentPreset) {
                    LauncherRootScreen(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomePressed()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && viewModel.settings.value.keyboardShortcutsEnabled) {
            val ctrl = event.isCtrlPressed
            val alt = event.isAltPressed
            val shift = event.isShiftPressed
            val meta = event.isMetaPressed
            val ui = viewModel.uiState.value
            val focusedId = ui.focusedWindowId

            if (event.keyCode == KeyEvent.KEYCODE_ESCAPE && !ctrl && !alt) {
                val hasOverlay = ui.isStartMenuOpen || ui.isTaskViewOpen || ui.isQuickSettingsOpen || ui.isNotificationCenterOpen || ui.openFolderId != null
                if (hasOverlay) {
                    viewModel.closeAllOverlays()
                    return true
                } else if (focusedId != null) {
                    viewModel.minimizeWindow(focusedId)
                    return true
                }
            }
            if (meta && event.keyCode == KeyEvent.KEYCODE_D) {
                viewModel.minimizeAllWindows(); return true
            }
            if (alt && event.keyCode == KeyEvent.KEYCODE_TAB) {
                viewModel.toggleTaskView(); return true
            }
            if (ctrl) {
                when {
                    alt && event.keyCode in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_4 -> {
                        viewModel.switchVirtualDesktop(event.keyCode - KeyEvent.KEYCODE_1)
                        return true
                    }
                    shift && event.keyCode == KeyEvent.KEYCODE_ESCAPE -> {
                        viewModel.openWindow(WindowType.TASK_MANAGER); return true
                    }
                    shift && event.keyCode == KeyEvent.KEYCODE_N -> {
                        viewModel.openWindow(WindowType.FILE_EXPLORER); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_N -> {
                        viewModel.createQuickStickyNote(); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_F -> {
                        viewModel.openWindow(WindowType.SMART_SEARCH); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_L -> {
                        viewModel.openWindow(WindowType.BROWSER); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_SPACE -> {
                        viewModel.toggleStartMenu(); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_TAB -> {
                        viewModel.toggleTaskView(); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_D -> {
                        viewModel.minimizeAllWindows(); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_E -> {
                        viewModel.openWindow(WindowType.FILE_EXPLORER); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_B -> {
                        viewModel.openWindow(WindowType.BROWSER); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_I -> {
                        viewModel.openWindow(WindowType.SETTINGS); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_W && focusedId != null -> {
                        viewModel.closeWindow(focusedId); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT && focusedId != null -> {
                        viewModel.applyWindowSnap(focusedId, SnapLayout.LEFT_HALF); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && focusedId != null -> {
                        viewModel.applyWindowSnap(focusedId, SnapLayout.RIGHT_HALF); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_DPAD_UP && focusedId != null -> {
                        viewModel.applyWindowSnap(focusedId, SnapLayout.FULL); return true
                    }
                    event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && focusedId != null -> {
                        viewModel.applyWindowSnap(focusedId, SnapLayout.FLOATING); return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun LauncherRootScreen(viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val stickyNotes by viewModel.stickyNotes.collectAsStateWithLifecycle()
    val desktopProfiles by viewModel.desktopProfiles.collectAsStateWithLifecycle()
    val appUsage by viewModel.appUsage.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val focusSessions by viewModel.focusSessions.collectAsStateWithLifecycle()
    val nearbyTransfers by viewModel.nearbyTransfers.collectAsStateWithLifecycle()
    val officeDocuments by viewModel.officeDocuments.collectAsStateWithLifecycle()
    val ebookRecords by viewModel.ebookRecords.collectAsStateWithLifecycle()
    val aiConversations by viewModel.aiConversations.collectAsStateWithLifecycle()
    val studioProjects by viewModel.studioProjects.collectAsStateWithLifecycle()
    val gameFavorites by viewModel.gameFavorites.collectAsStateWithLifecycle()
    val workspaces by viewModel.workspaces.collectAsStateWithLifecycle()
    val desktopTimeline by viewModel.desktopTimeline.collectAsStateWithLifecycle()
    val diagnosticReports by viewModel.diagnosticReports.collectAsStateWithLifecycle()
    val vaultFiles by viewModel.vaultFiles.collectAsStateWithLifecycle()
    val backupRecords by viewModel.backupRecords.collectAsStateWithLifecycle()
    val plannerTasks by viewModel.plannerTasks.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitCheckins by viewModel.habitCheckins.collectAsStateWithLifecycle()
    val pomodoroSessions by viewModel.pomodoroSessions.collectAsStateWithLifecycle()
    val desktopWidgets by viewModel.desktopWidgets.collectAsStateWithLifecycle()
    val windowLayouts by viewModel.windowLayouts.collectAsStateWithLifecycle()
    val diagramProjects by viewModel.diagramProjects.collectAsStateWithLifecycle()
    val mindMapProjects by viewModel.mindMapProjects.collectAsStateWithLifecycle()
    val localServerLogs by viewModel.localServerLogs.collectAsStateWithLifecycle()
    val mailAccounts by viewModel.mailAccounts.collectAsStateWithLifecycle()
    val mailMessages by viewModel.mailMessages.collectAsStateWithLifecycle()
    val localContacts by viewModel.localContacts.collectAsStateWithLifecycle()
    val meetings by viewModel.meetings.collectAsStateWithLifecycle()
    val mediaProjects by viewModel.mediaProjects.collectAsStateWithLifecycle()
    val screenshotRecords by viewModel.screenshotRecords.collectAsStateWithLifecycle()
    val archiveHistory by viewModel.archiveHistory.collectAsStateWithLifecycle()
    val fileComparisons by viewModel.fileComparisons.collectAsStateWithLifecycle()
    val flashcards by viewModel.flashcards.collectAsStateWithLifecycle()
    val quizzes by viewModel.quizzes.collectAsStateWithLifecycle()
    val vocabEntries by viewModel.vocabEntries.collectAsStateWithLifecycle()
    val formulas by viewModel.formulas.collectAsStateWithLifecycle()
    val studySessions by viewModel.studySessions.collectAsStateWithLifecycle()
    val exams by viewModel.exams.collectAsStateWithLifecycle()
    val automationRules by viewModel.automationRules.collectAsStateWithLifecycle()
    val automationLogs by viewModel.automationLogs.collectAsStateWithLifecycle()
    val workflows by viewModel.workflows.collectAsStateWithLifecycle()
    val workflowLogs by viewModel.workflowLogs.collectAsStateWithLifecycle()
    val activeWorkspaceName = remember(workspaces, settings.activeWorkspaceId) {
        workspaces.firstOrNull { it.id == settings.activeWorkspaceId }?.name ?: "Personal"
    }
    val acrylic = LocalAcrylicColors.current

    // Lightweight system broadcast listeners for battery & newly installed/removed apps
    DisposableEffect(context) {
        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                viewModel.refreshSystemStatus()
            }
        }
        val packageReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                viewModel.refreshApps()
            }
        }
        context.registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        context.registerReceiver(
            packageReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            },
        )
        onDispose {
            runCatching { context.unregisterReceiver(batteryReceiver) }
            runCatching { context.unregisterReceiver(packageReceiver) }
        }
    }

    // Auto-clear transient toast banner
    LaunchedEffect(uiState.statusToast) {
        if (uiState.statusToast != null) {
            delay(2600L)
            viewModel.consumeToast()
        }
    }

    // Lifecycle-aware Desktop Wallpaper Slideshow ticker
    LaunchedEffect(settings.slideshowEnabled, settings.slideshowFolderUri, settings.slideshowIntervalMinutes, settings.slideshowRandomOrder) {
        if (!settings.slideshowEnabled || settings.slideshowFolderUri.isNullOrBlank()) return@LaunchedEffect
        val uris = withContext(Dispatchers.IO) { listSlideshowImageUris(context, settings.slideshowFolderUri) }
        if (uris.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(settings.slideshowIntervalMinutes.coerceAtLeast(1) * 60_000L)
            val nextIdx = if (settings.slideshowRandomOrder && uris.size > 1) {
                Random.nextInt(uris.size)
            } else {
                (settings.slideshowCurrentIndex + 1) % uris.size
            }
            viewModel.setSlideshowCurrentIndex(nextIdx)
            viewModel.applyCustomWallpaperUri(uris[nextIdx])
        }
    }

    // Back gesture handling appropriate for a real Android Home launcher
    val hasOverlayOpen = uiState.isStartMenuOpen ||
        uiState.isTaskViewOpen ||
        uiState.isQuickSettingsOpen ||
        uiState.isNotificationCenterOpen ||
        uiState.openFolderId != null
    val hasVisibleWindow = uiState.windows.any { !it.isMinimized }

    BackHandler(enabled = hasOverlayOpen || hasVisibleWindow) {
        when {
            hasOverlayOpen -> viewModel.closeAllOverlays()
            uiState.focusedWindowId != null -> viewModel.minimizeWindow(uiState.focusedWindowId!!)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-bleed edge-to-edge desktop wallpaper
        DesktopWallpaperLayer(
            presetId = settings.wallpaperPresetId,
            customWallpaperPath = settings.customWallpaperPath,
            scaleMode = settings.wallpaperScaleMode,
            dimAlpha = settings.wallpaperDimAlpha,
        )

        // 2. Main Desktop workspace (padded safely from status bar and bottom taskbar/nav bar)
        val reserveTaskbarSpace = settings.taskbarVisible && !settings.taskbarAutoHide
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = if (reserveTaskbarSpace) 58.dp else 0.dp),
        ) {
            DesktopScreen(
                settings = settings,
                installedApps = uiState.installedApps,
                appRepository = viewModel.appRepository,
                isDefaultHome = uiState.isDefaultHome,
                openFolderId = uiState.openFolderId,
                onDesktopTap = { viewModel.closeAllOverlays() },
                onRefreshDesktop = { viewModel.refreshDesktop() },
                onCreateFolder = { name -> viewModel.createDesktopFolder(name) },
                onRenameFolder = { id, name -> viewModel.renameDesktopFolder(id, name) },
                onRemoveShortcut = { id -> viewModel.removeDesktopShortcut(id) },
                onMoveShortcut = { id, x, y -> viewModel.moveDesktopShortcut(id, x, y) },
                onResetGrid = { viewModel.resetDesktopGrid() },
                onOpenWindow = { type, category ->
                    viewModel.openWindow(type = type, settingsInitialCategory = category)
                },
                onLaunchKey = { viewModel.launchKey(it) },
                onTogglePin = { viewModel.togglePin(it) },
                onOpenFolder = { viewModel.openFolder(it) },
                onRemoveFromFolder = { fid, key -> viewModel.removeItemFromFolder(fid, key) },
                onAddToFolder = { fid, key -> viewModel.addItemToFolder(fid, key) },
                onOpenDefaultHomeSettings = { viewModel.appRepository.openDefaultHomeSettings() },
                onOpenAppDrawer = { viewModel.toggleStartMenu(openToAllApps = true) },
                onDismissWelcomeBanner = { viewModel.dismissWelcomeBanner() },
                pinnedStickyNotes = stickyNotes.filter { it.isPinnedToDesktop },
                hidePrivateNotes = settings.hidePrivateNotesOnDesktop,
                focusHideWidgets = uiState.focusTimer.isActive && settings.focusHideWidgets,
                onMoveStickyNote = { id, x, y -> viewModel.moveStickyNote(id, x, y) },
                onUnpinStickyNote = { id -> viewModel.setStickyNotePinned(id, false) },
                onNewStickyNote = { viewModel.createQuickStickyNote() },
                onSetDesktopSortMode = { viewModel.setDesktopSortMode(it) },
                onSetDesktopViewMode = { viewModel.setDesktopViewMode(it) },
            )

            // Subtle ambient tint when Focus Mode session is active
            if (uiState.focusTimer.isActive) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0x180F172A)))
            }

            // 3. Open Built-In Application Windows for Active Virtual Desktop
            uiState.windows
                .filter { it.desktopIndex == uiState.activeDesktopIndex }
                .sortedBy { it.zOrder }
                .forEach { window ->
                    DesktopWindowFrame(
                        window = window,
                        isFocused = window.id == uiState.focusedWindowId,
                        animationsEnabled = settings.animationsEnabled,
                        windowOpacity = settings.windowOpacity,
                        windowCornerRadiusDp = settings.windowCornerRadiusDp,
                        windowShadowEnabled = settings.windowShadowEnabled,
                        onFocus = { viewModel.focusWindow(window.id) },
                        onMinimize = { viewModel.minimizeWindow(window.id) },
                        onToggleMaximize = { viewModel.toggleMaximizeWindow(window.id) },
                        onApplySnap = { layout -> viewModel.applyWindowSnap(window.id, layout) },
                        onClose = { viewModel.closeWindow(window.id) },
                        onDragEnd = { x, y -> viewModel.updateWindowPosition(window.id, x, y) },
                    ) {
                        when (window.type) {
                            WindowType.BROWSER -> LtBrowserApp(
                                controller = viewModel.browserController,
                                settings = settings.browserSettings,
                                bookmarks = settings.browserBookmarks,
                                history = settings.browserHistory,
                                downloads = settings.browserDownloads,
                                savedTabs = settings.savedBrowserTabs,
                                initialUrl = window.extraUrl,
                                launcherIsDark = acrylic.isDark,
                            )
                            WindowType.FILE_EXPLORER -> FileExplorerApp(
                                onOpenImageFile = { path ->
                                    viewModel.openWindow(WindowType.IMAGE_VIEWER, extraImagePath = path)
                                },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.PAINT -> PaintApp(onToast = { viewModel.showToast(it) })
                            WindowType.MEDIA_PLAYER -> MediaPlayerApp(onToast = { viewModel.showToast(it) })
                            WindowType.TASK_MANAGER -> TaskManagerApp(
                                openWindows = uiState.windows,
                                virtualDesktopNames = settings.virtualDesktopNames,
                                systemStatus = uiState.systemStatus,
                                readHardware = { viewModel.systemStatusHelper.readHardwareSummary() },
                                onRefreshSystem = { viewModel.refreshSystemStatus() },
                                onFocusWindow = { viewModel.focusWindow(it) },
                                onCloseWindow = { viewModel.closeWindow(it) },
                            )
                            WindowType.IMAGE_VIEWER -> ImageViewerApp(
                                initialImagePath = window.extraImagePath,
                                onSetWallpaperUri = { viewModel.applyCustomWallpaperUri(it) },
                                onSetWallpaperFile = { viewModel.applyCustomWallpaperFile(it) },
                                onSetWallpaperPreset = { viewModel.setWallpaperPreset(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.PDF_READER -> PdfReaderApp(
                                allBookmarks = settings.pdfBookmarks,
                                onToggleBookmark = { docKey, pageIdx -> viewModel.togglePdfBookmark(docKey, pageIdx) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.CALENDAR -> CalendarApp(
                                events = settings.calendarEvents,
                                onAddEvent = { date, title -> viewModel.addCalendarEvent(date, title) },
                                onDeleteEvent = { viewModel.deleteCalendarEvent(it) },
                            )
                            WindowType.ZIP_MANAGER -> ZipManagerApp(onToast = { viewModel.showToast(it) })
                            WindowType.CLIPBOARD -> ClipboardApp(
                                history = settings.clipboardHistory,
                                isPaused = settings.clipboardPaused,
                                onCaptureText = { viewModel.captureClipboardText(it) },
                                onTogglePin = { viewModel.toggleClipboardPin(it) },
                                onDeleteEntry = { viewModel.deleteClipboardEntry(it) },
                                onClearAll = { viewModel.clearClipboardHistory() },
                                onSetPaused = { viewModel.setClipboardPaused(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.QR_SCANNER -> QrScannerApp(
                                onOpenUrlInBrowser = { viewModel.openUrlInBrowser(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.VOICE_RECORDER -> VoiceRecorderApp(onToast = { viewModel.showToast(it) })
                            WindowType.WIDGETS_BOARD -> WidgetsBoardApp(
                                use24HourClock = settings.use24HourClock,
                                systemStatus = uiState.systemStatus,
                                readHardware = { viewModel.systemStatusHelper.readHardwareSummary() },
                                calendarEvents = settings.calendarEvents,
                                notes = settings.notes,
                                onSaveQuickNote = { viewModel.saveNote(it); viewModel.showToast("Quick note saved") },
                                onOpenWindow = { viewModel.openWindow(it) },
                                onSearchWeb = { viewModel.searchWebInBrowser(it) },
                            )
                            WindowType.THEME_STUDIO -> ThemeStudioApp(
                                settings = settings,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetAccentPreset = { viewModel.setAccentPreset(it) },
                                onSelectWallpaperPreset = { viewModel.setWallpaperPreset(it) },
                                onPickCustomWallpaperUri = { viewModel.applyCustomWallpaperUri(it) },
                                onSetWallpaperScaleMode = { viewModel.setWallpaperScaleMode(it) },
                                onSetWallpaperDim = { viewModel.setWallpaperDimAlpha(it) },
                                onSetIconSize = { viewModel.setIconSize(it) },
                                onSetTaskbarAlignment = { viewModel.setTaskbarAlignment(it) },
                                onSetTaskbarVisible = { viewModel.setTaskbarVisible(it) },
                                onSetTaskbarAutoHide = { viewModel.setTaskbarAutoHide(it) },
                                onSetStartMenuLayout = { viewModel.setStartMenuLayout(it) },
                                onSetAnimationsEnabled = { viewModel.setAnimationsEnabled(it) },
                            )
                            WindowType.BACKUP_RESTORE -> BackupRestoreApp(
                                onExportJson = { viewModel.exportBackupJson() },
                                onImportJson = { viewModel.importBackupJson(it) },
                                onResetDefaults = { viewModel.resetAllSettings() },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.RECYCLE_BIN -> RecycleBinApp(onToast = { viewModel.showToast(it) })
                            WindowType.KEYBOARD_SHORTCUTS -> KeyboardShortcutsApp(
                                enabled = settings.keyboardShortcutsEnabled,
                                onSetEnabled = { viewModel.setKeyboardShortcutsEnabled(it) },
                            )
                            WindowType.SHARE_CENTER -> ShareCenterApp(
                                notes = settings.notes,
                                bookmarks = settings.browserBookmarks,
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.APP_STORE -> AppStoreApp(
                                pinnedApps = settings.pinnedApps,
                                onOpenWindow = { viewModel.openWindow(it) },
                                onTogglePin = { viewModel.togglePin(it) },
                                onAddToDesktop = { wt ->
                                    viewModel.addShortcutToDesktop(wt.title, com.example.datastore.ShortcutKind.BUILT_IN, wt.name)
                                },
                            )
                            WindowType.SETTINGS -> SettingsApp(
                                initialCategoryName = window.settingsInitialCategory,
                                settings = settings,
                                systemStatus = uiState.systemStatus,
                                isDefaultHome = uiState.isDefaultHome,
                                currentDefaultLauncher = uiState.currentDefaultLauncher,
                                installedAppsCount = uiState.installedApps.size,
                                appRepository = viewModel.appRepository,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSelectWallpaperPreset = { viewModel.setWallpaperPreset(it) },
                                onPickCustomWallpaperUri = { viewModel.applyCustomWallpaperUri(it) },
                                onSetWallpaperScaleMode = { viewModel.setWallpaperScaleMode(it) },
                                onSetWallpaperDim = { viewModel.setWallpaperDimAlpha(it) },
                                onSetIconSize = { viewModel.setIconSize(it) },
                                onSetTaskbarAlignment = { viewModel.setTaskbarAlignment(it) },
                                onSetTaskbarVisible = { viewModel.setTaskbarVisible(it) },
                                onSetTaskbarAutoHide = { viewModel.setTaskbarAutoHide(it) },
                                onSetStartMenuLayout = { viewModel.setStartMenuLayout(it) },
                                onSetAnimationsEnabled = { viewModel.setAnimationsEnabled(it) },
                                onSetUse24HourClock = { viewModel.setUse24HourClock(it) },
                                onSetShowDesktopClock = { viewModel.setShowDesktopClock(it) },
                                onSetLanguageLabel = { viewModel.setLanguageLabel(it) },
                                onVolumeChange = { viewModel.setMediaVolume(it) },
                                onResetDesktopGrid = { viewModel.resetDesktopGrid() },
                                onResetAllSettings = { viewModel.resetAllSettings() },
                                onOpenAppDrawer = { viewModel.toggleStartMenu(openToAllApps = true) },
                                onOpenSystemInfo = { viewModel.openWindow(WindowType.SYSTEM_INFO) },
                            )
                            WindowType.CALCULATOR -> CalculatorApp()
                            WindowType.NOTEPAD -> NotepadApp(
                                notes = settings.notes,
                                onSaveNote = { viewModel.saveNote(it) },
                                onDeleteNote = { viewModel.deleteNote(it) },
                                onOpenUrlInBrowser = { url -> viewModel.openUrlInBrowser(url) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.CLOCK -> ClockApp(use24HourClock = settings.use24HourClock)
                            WindowType.SYSTEM_INFO -> {
                                var tick by remember { mutableStateOf(0) }
                                val hardware = remember(tick) { viewModel.systemStatusHelper.readHardwareSummary() }
                                SystemInfoApp(
                                    hardware = hardware,
                                    systemStatus = uiState.systemStatus,
                                    isDefaultHome = uiState.isDefaultHome,
                                    onRefresh = {
                                        viewModel.refreshSystemStatus()
                                        tick++
                                    },
                                )
                            }
                            WindowType.CODE_EDITOR -> CodeEditorApp(
                                onToast = { viewModel.showToast(it) },
                                onLogActivity = { title, detail -> viewModel.logActivity("Files", title, detail) },
                            )
                            WindowType.TERMINAL -> TerminalApp(
                                systemStatus = uiState.systemStatus,
                                readHardware = { viewModel.systemStatusHelper.readHardwareSummary() },
                                installedAppsCount = uiState.installedApps.size,
                                onOpenWindow = { viewModel.openWindow(it) },
                                onCloseSelf = { viewModel.closeWindow(window.id) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.SCANNER -> ScannerApp(
                                onToast = { viewModel.showToast(it) },
                                onLogActivity = { title, detail -> viewModel.logActivity("Files", title, detail) },
                            )
                            WindowType.STICKY_NOTES -> StickyNotesApp(
                                notes = stickyNotes,
                                onUpsert = { viewModel.upsertStickyNote(it) },
                                onDelete = { viewModel.deleteStickyNote(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.SMART_SEARCH -> SmartSearchApp(
                                settings = settings,
                                installedApps = uiState.installedApps,
                                stickyNotes = stickyNotes,
                                activityLogs = activityLogs,
                                onSaveRecentSearch = { viewModel.saveRecentSearch(it) },
                                onSetIndexedFolderUri = { viewModel.setIndexedFolderUri(it) },
                                onLaunchKey = { viewModel.launchKey(it) },
                                onOpenWindow = { wt, cat -> viewModel.openWindow(wt, settingsInitialCategory = cat) },
                                onOpenUrlInBrowser = { viewModel.openUrlInBrowser(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.DESKTOP_PROFILES -> DesktopProfilesApp(
                                profiles = desktopProfiles,
                                activeProfileId = settings.activeProfileId,
                                onApplyProfile = { viewModel.applyDesktopProfile(it) },
                                onSaveCurrentAsProfile = { name, desc -> viewModel.saveCurrentAsProfile(name, desc) },
                                onRenameProfile = { p, newName -> viewModel.renameProfile(p, newName) },
                                onDeleteCustomProfile = { viewModel.deleteCustomProfile(it) },
                            )
                            WindowType.NEARBY_SHARE -> NearbyShareApp(
                                transfers = nearbyTransfers,
                                onLogTransfer = { dir, file, peer, size, status ->
                                    viewModel.logNearbyTransfer(dir, file, peer, size, status)
                                },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.LOCK_OVERLAY -> LockOverlaySettingsApp(
                                settings = settings,
                                onSetEnabled = { viewModel.setLockOverlayEnabled(it) },
                                onSetGreeting = { viewModel.setLockGreeting(it) },
                                onSetHidePrivateNotes = { viewModel.setHidePrivateNotesOnDesktop(it) },
                                onSetPin = { viewModel.setLockPin(it) },
                                onLockNow = { viewModel.showLockOverlay() },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.APP_SUGGESTIONS -> SmartSuggestionsApp(
                                usageList = if (uiState.focusTimer.isActive && settings.focusHideSuggestions) emptyList() else appUsage,
                                trackingEnabled = settings.usageTrackingEnabled,
                                onSetTrackingEnabled = { viewModel.setUsageTrackingEnabled(it) },
                                onLaunchKey = { viewModel.launchKey(it) },
                                onTogglePin = { key, pinned -> viewModel.setSuggestionPinned(key, pinned) },
                                onToggleHide = { key, hidden -> viewModel.setSuggestionHidden(key, hidden) },
                                onClearAll = { viewModel.clearAppUsage() },
                            )
                            WindowType.MULTI_DISPLAY -> MultiDisplayApp(
                                activeProfileName = desktopProfiles.firstOrNull { it.id == settings.activeProfileId }?.name ?: "Personal Mode",
                                statusSummary = "Battery ${uiState.systemStatus.batteryPercent}% • ${uiState.windows.size} window(s) open",
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.FOCUS_MODE -> FocusModeApp(
                                timerState = uiState.focusTimer,
                                hideWidgets = settings.focusHideWidgets,
                                hideSuggestions = settings.focusHideSuggestions,
                                sessions = focusSessions,
                                onStart = { viewModel.startFocusSession(it) },
                                onPause = { viewModel.pauseFocusSession() },
                                onResume = { viewModel.resumeFocusSession() },
                                onStop = { viewModel.stopFocusSession() },
                                onSetPreferences = { hw, hs -> viewModel.setFocusPreferences(hw, hs) },
                                onClearSessions = { viewModel.clearFocusSessions() },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.WINDOW_APPEARANCE -> WindowTransparencyApp(
                                opacity = settings.windowOpacity,
                                cornerRadiusDp = settings.windowCornerRadiusDp,
                                shadowEnabled = settings.windowShadowEnabled,
                                animationsEnabled = settings.animationsEnabled,
                                onUpdateAppearance = { op, rad, sh -> viewModel.setWindowAppearance(op, rad, sh) },
                                onSetAnimationsEnabled = { viewModel.setAnimationsEnabled(it) },
                            )
                            WindowType.WALLPAPER_SLIDESHOW -> SlideshowApp(
                                folderUri = settings.slideshowFolderUri,
                                enabled = settings.slideshowEnabled,
                                intervalMinutes = settings.slideshowIntervalMinutes,
                                randomOrder = settings.slideshowRandomOrder,
                                currentIndex = settings.slideshowCurrentIndex,
                                scaleMode = settings.wallpaperScaleMode,
                                onSetFolderUri = { viewModel.setSlideshowFolderUri(it) },
                                onSetConfig = { en, iv, rnd -> viewModel.setSlideshowConfig(en, iv, rnd) },
                                onSetScaleMode = { viewModel.setWallpaperScaleMode(it) },
                                onApplyImageUri = { viewModel.applyCustomWallpaperUri(it) },
                                onSetCurrentIndex = { viewModel.setSlideshowCurrentIndex(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.ACTIVITY_CENTER -> ActivityCenterApp(
                                logs = activityLogs,
                                onDeleteItem = { viewModel.deleteActivity(it) },
                                onClearAll = { viewModel.clearActivities() },
                            )
                            // Ultimate Experience 2.0 Modules
                            WindowType.OFFICE_HUB -> OfficeHubApp(
                                documents = officeDocuments,
                                onOpenApp = { viewModel.openWindow(it) },
                                onDeleteDocument = { viewModel.deleteOfficeDoc(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.WRITER -> WriterApp(
                                documents = officeDocuments,
                                onSaveDocument = { viewModel.upsertOfficeDoc(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.SHEETS -> SheetsApp(
                                documents = officeDocuments,
                                onSaveDocument = { viewModel.upsertOfficeDoc(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.SLIDES -> SlidesApp(
                                documents = officeDocuments,
                                onSaveDocument = { viewModel.upsertOfficeDoc(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.EBOOK_READER -> EbookReaderApp(
                                books = ebookRecords,
                                readerTheme = settings.ebookTheme,
                                fontSizeSp = settings.ebookFontSizeSp,
                                lineSpacing = settings.ebookLineSpacing,
                                onUpsertBook = { viewModel.upsertEbook(it) },
                                onDeleteBook = { viewModel.deleteEbook(it) },
                                onSetPrefs = { t, sz, sp -> viewModel.setEbookPreferences(t, sz, sp) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.AI_DESKTOP -> AiDesktopApp(
                                settings = settings,
                                conversations = aiConversations,
                                notes = settings.notes,
                                stickyNotes = stickyNotes,
                                officeDocs = officeDocuments,
                                observeMessages = { convId -> viewModel.observeAiMessages(convId) },
                                onCreateConversation = { viewModel.upsertAiConversation(it) },
                                onDeleteConversation = { viewModel.deleteAiConversation(it) },
                                onInsertMessage = { viewModel.insertAiMessage(it) },
                                onSaveAiConfig = { on, url, key, model -> viewModel.saveAiConfig(on, url, key, model) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.DEV_STUDIO -> DevStudioApp(
                                projects = studioProjects,
                                onUpsertProject = { viewModel.upsertStudioProject(it) },
                                onDeleteProject = { viewModel.deleteStudioProject(it) },
                                onToast = { viewModel.showToast(it) },
                                onLogActivity = { title, detail -> viewModel.logActivity("Developer", title, detail) },
                            )
                            WindowType.WEB_STUDIO -> WebStudioApp(
                                projects = studioProjects,
                                onUpsertProject = { viewModel.upsertStudioProject(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.GAME_CENTER -> GameCenterApp(
                                installedApps = uiState.installedApps,
                                gameFavorites = gameFavorites,
                                appRepository = viewModel.appRepository,
                                onUpsertGame = { viewModel.upsertGameFavorite(it) },
                                onLaunchApp = { pkg -> viewModel.launchKey(pkg) },
                                onSwitchGamingWorkspace = { viewModel.switchToGamingWorkspace() },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.COMMAND_CENTER -> CommandCenterApp(
                                activeWorkspaceName = activeWorkspaceName,
                                use24HourClock = settings.use24HourClock,
                                openWindowCount = uiState.windows.size,
                                onOpenWindow = { viewModel.openWindow(it) },
                            )
                            WindowType.WORKSPACE_MANAGER -> WorkspaceManagerApp(
                                workspaces = workspaces,
                                activeWorkspaceId = settings.activeWorkspaceId,
                                onApplyWorkspace = { viewModel.applyWorkspace(it) },
                                onSaveCurrentAsWorkspace = { n, d -> viewModel.saveCurrentAsWorkspace(n, d) },
                                onRenameWorkspace = { ws, n, d -> viewModel.renameWorkspace(ws, n, d) },
                                onUpdateWorkspaceNotes = { ws, notes -> viewModel.updateWorkspaceNotes(ws, notes) },
                                onSaveSnapshotToWorkspace = { viewModel.saveSnapshotToWorkspace(it) },
                                onDeleteCustomWorkspace = { viewModel.deleteCustomWorkspace(it) },
                            )
                            WindowType.STORAGE_ANALYZER -> StorageAnalyzerApp()
                            WindowType.SYSTEM_DIAGNOSTICS -> SystemDiagnosticsApp(
                                reports = diagnosticReports,
                                workspaceCount = workspaces.size,
                                officeDocCount = officeDocuments.size,
                                openWindowCount = uiState.windows.size,
                                activeWorkspaceName = activeWorkspaceName,
                                onSaveReport = { s, r, p, t -> viewModel.saveDiagnosticReport(s, r, p, t) },
                                onClearReports = { viewModel.clearDiagnosticReports() },
                            )
                            WindowType.NETWORK_MONITOR -> NetworkMonitorApp(
                                nearbyTransfers = nearbyTransfers,
                            )
                            WindowType.DESKTOP_TIMELINE -> DesktopTimelineApp(
                                entries = desktopTimeline,
                                trackingEnabled = settings.timelineTrackingEnabled,
                                onToggleTracking = { viewModel.setTimelineTrackingEnabled(it) },
                                onRestoreSnapshot = { viewModel.restoreTimelineSnapshot(it) },
                                onDeleteEntry = { viewModel.deleteTimelineItem(it) },
                                onClearAll = { viewModel.clearTimeline() },
                            )
                            // Ultimate Experience 3.0 Modules
                            WindowType.SECURITY_PRIVACY -> SecurityPrivacyCenterApp(
                                settings = settings,
                                vaultFiles = vaultFiles,
                                onSaveAppLockConfig = { en, t, m -> viewModel.saveAppLockConfig(en, t, m) },
                                onUpsertVaultFile = { viewModel.upsertVaultFile(it) },
                                onDeleteVaultFile = { viewModel.deleteVaultFile(it) },
                                onClearHistory = {
                                    viewModel.clearActivities()
                                    viewModel.clearTimeline()
                                },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.CLOUD_STORAGE -> CloudStorageApp(
                                backupRecords = backupRecords,
                                onExportBackupJson = { viewModel.exportBackupJson() },
                                onImportBackupJson = { viewModel.importBackupJson(it) },
                                onInsertBackupRecord = { viewModel.insertBackupRecord(it) },
                                onDeleteBackupRecord = { viewModel.deleteBackupRecord(it) },
                                onOpenNearbyShare = { viewModel.openWindow(WindowType.NEARBY_SHARE) },
                                onOpenQrScanner = { viewModel.openWindow(WindowType.QR_SCANNER) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.DAILY_PLANNER -> DailyPlannerApp(
                                tasks = plannerTasks,
                                onUpsertTask = { viewModel.upsertPlannerTask(it) },
                                onDeleteTask = { viewModel.deletePlannerTask(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.HABIT_TRACKER -> HabitTrackerApp(
                                habits = habits,
                                checkins = habitCheckins,
                                onUpsertHabit = { viewModel.upsertHabit(it) },
                                onDeleteHabit = { viewModel.deleteHabit(it) },
                                onToggleCheckin = { id, d, c -> viewModel.toggleHabitCheckin(id, d, c) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.POMODORO -> PomodoroApp(
                                state = uiState.pomodoroTimer,
                                sessions = pomodoroSessions,
                                focusMin = settings.pomodoroFocusMin,
                                shortMin = settings.pomodoroShortBreakMin,
                                longMin = settings.pomodoroLongBreakMin,
                                sessionsBeforeLong = settings.pomodoroSessionsBeforeLong,
                                dailyGoal = settings.pomodoroDailyGoal,
                                soundEnabled = settings.pomodoroSoundEnabled,
                                onSelectMode = { viewModel.selectPomodoroMode(it) },
                                onStart = { viewModel.startPomodoro() },
                                onPause = { viewModel.pausePomodoro() },
                                onResume = { viewModel.resumePomodoro() },
                                onStop = { viewModel.stopPomodoro() },
                                onReset = { viewModel.resetPomodoro() },
                                onSkipBreak = { viewModel.skipPomodoroBreak() },
                                onSaveConfig = { f, s, l, b, g, snd -> viewModel.savePomodoroConfig(f, s, l, b, g, snd) },
                                onClearSessions = { viewModel.clearPomodoroSessions() },
                            )
                            WindowType.WIDGETS_STUDIO -> WidgetsStudioApp(
                                widgets = desktopWidgets,
                                onUpsertWidget = { viewModel.upsertDesktopWidget(it) },
                                onDeleteWidget = { viewModel.deleteDesktopWidget(it) },
                                onClearWidgets = { viewModel.clearDesktopWidgets() },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.WINDOW_MANAGER_PRO -> WindowManagerProApp(
                                openWindows = uiState.windows,
                                savedLayouts = windowLayouts,
                                windowOpacity = settings.windowOpacity,
                                windowCornerRadiusDp = settings.windowCornerRadiusDp,
                                windowShadowEnabled = settings.windowShadowEnabled,
                                onFocusWindow = { viewModel.focusWindow(it) },
                                onSnapWindow = { id, snap -> viewModel.applyWindowSnap(id, snap) },
                                onCloseWindow = { viewModel.closeWindow(it) },
                                onSaveCurrentLayout = { viewModel.saveCurrentWindowLayout(it) },
                                onRestoreLayout = { viewModel.restoreWindowLayout(it) },
                                onDeleteLayout = { viewModel.deleteWindowLayout(it) },
                                onUpdateAppearance = { op, r, sh -> viewModel.setWindowAppearance(op, r, sh) },
                            )
                            WindowType.ACCESSIBILITY_SUITE -> AccessibilitySuiteApp(
                                settings = settings,
                                onSaveA11y = { fs, hc, rm, sd, lt, vf -> viewModel.saveAccessibilityConfig(fs, hc, rm, sd, lt, vf) },
                                onSetIconSize = { viewModel.setIconSize(it) },
                                onSetAnimationsEnabled = { viewModel.setAnimationsEnabled(it) },
                                onSetKeyboardShortcutsEnabled = { viewModel.setKeyboardShortcutsEnabled(it) },
                                onOpenKeyboardGuide = { viewModel.openWindow(WindowType.KEYBOARD_SHORTCUTS) },
                            )
                            WindowType.PERSONALIZATION_STUDIO -> PersonalizationStudioApp(
                                settings = settings,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetAccentPreset = { viewModel.setAccentPreset(it) },
                                onSetIconSize = { viewModel.setIconSize(it) },
                                onSetTaskbarAlignment = { viewModel.setTaskbarAlignment(it) },
                                onSetTaskbarVisible = { viewModel.setTaskbarVisible(it) },
                                onSetTaskbarAutoHide = { viewModel.setTaskbarAutoHide(it) },
                                onSetUse24HourClock = { viewModel.setUse24HourClock(it) },
                                onSetWallpaperPreset = { viewModel.setWallpaperPreset(it) },
                                onPickCustomWallpaper = { viewModel.applyCustomWallpaperUri(it) },
                                onSaveMetrics = { h, op, sp -> viewModel.savePersonalizationMetrics(h, op, sp) },
                                onImportThemeJson = { viewModel.importThemeJson(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.DIAGRAM_STUDIO -> DiagramStudioApp(
                                projects = diagramProjects,
                                onUpsertProject = { viewModel.upsertDiagramProject(it) },
                                onDeleteProject = { viewModel.deleteDiagramProject(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.MIND_MAP -> MindMapApp(
                                projects = mindMapProjects,
                                onUpsertProject = { viewModel.upsertMindMapProject(it) },
                                onDeleteProject = { viewModel.deleteMindMapProject(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.LOCAL_SERVER -> LocalServerApp(
                                logs = localServerLogs,
                                configuredPort = settings.localServerPort,
                                autoStop = settings.localServerAutoStop,
                                onSaveConfig = { p, a -> viewModel.saveLocalServerConfig(p, a) },
                                onLog = { lvl, msg -> viewModel.logLocalServer(lvl, msg) },
                                onClearLogs = { viewModel.clearLocalServerLogs() },
                                onOpenUrlInBrowser = { viewModel.openUrlInBrowser(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            // Ultimate Experience 4.0 Modules
                            WindowType.COMMUNICATION_SUITE -> CommunicationSuiteApp(
                                mailAccounts = mailAccounts,
                                mailMessages = mailMessages,
                                localContacts = localContacts,
                                calendarEvents = settings.calendarEvents,
                                meetings = meetings,
                                onUpsertMailAccount = { viewModel.upsertMailAccount(it) },
                                onDeleteMailAccount = { viewModel.deleteMailAccount(it) },
                                onUpsertMailMessage = { viewModel.upsertMailMessage(it) },
                                onUpsertMailMessages = { viewModel.upsertMailMessages(it) },
                                onDeleteMailMessage = { viewModel.deleteMailMessage(it) },
                                onUpsertContact = { viewModel.upsertLocalContact(it) },
                                onDeleteContact = { viewModel.deleteLocalContact(it) },
                                onAddCalendarEvent = { d, t -> viewModel.addCalendarEvent(d, t) },
                                onDeleteCalendarEvent = { viewModel.deleteCalendarEvent(it) },
                                onUpsertMeeting = { viewModel.upsertMeeting(it) },
                                onDeleteMeeting = { viewModel.deleteMeeting(it) },
                                onOpenQrScanner = { viewModel.openWindow(WindowType.QR_SCANNER) },
                                onOpenUrlInBrowser = { viewModel.openUrlInBrowser(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.PHOTO_STUDIO -> PhotoStudioApp(
                                onSaveProject = { viewModel.upsertMediaProject(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.VIDEO_STUDIO -> VideoStudioApp(
                                projects = mediaProjects,
                                onSaveProject = { viewModel.upsertMediaProject(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.AUDIO_STUDIO -> AudioStudioApp(
                                onSaveProject = { viewModel.upsertMediaProject(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.GIF_STUDIO -> GifStudioApp(
                                onSaveProject = { viewModel.upsertMediaProject(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.SCREENSHOT_STUDIO -> ScreenshotStudioApp(
                                records = screenshotRecords,
                                onUpsertRecord = { viewModel.upsertScreenshotRecord(it) },
                                onDeleteRecord = { viewModel.deleteScreenshotRecord(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.SCREEN_RECORDER -> ScreenRecorderApp(
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.ARCHIVE_MANAGER -> ArchiveManagerApp(
                                history = archiveHistory,
                                onInsertHistory = { viewModel.insertArchiveHistory(it) },
                                onClearHistory = { viewModel.clearArchiveHistory() },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.FILE_COMPARATOR -> FileComparatorApp(
                                history = fileComparisons,
                                onInsertComparison = { viewModel.insertFileComparison(it) },
                                onClearHistory = { viewModel.clearFileComparisons() },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.EDUCATION_CENTER -> EducationCenterApp(
                                flashcards = flashcards,
                                quizzes = quizzes,
                                vocab = vocabEntries,
                                formulas = formulas,
                                studySessions = studySessions,
                                exams = exams,
                                onUpsertFlashcard = { viewModel.upsertFlashcard(it) },
                                onDeleteFlashcard = { viewModel.deleteFlashcard(it) },
                                onUpsertQuiz = { viewModel.upsertQuiz(it) },
                                onDeleteQuiz = { viewModel.deleteQuiz(it) },
                                onUpsertVocab = { viewModel.upsertVocab(it) },
                                onDeleteVocab = { viewModel.deleteVocab(it) },
                                onUpsertFormula = { viewModel.upsertFormula(it) },
                                onDeleteCustomFormula = { viewModel.deleteCustomFormula(it) },
                                onInsertStudySession = { viewModel.insertStudySession(it) },
                                onUpsertExam = { viewModel.upsertExam(it) },
                                onDeleteExam = { viewModel.deleteExam(it) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.SMART_AUTOMATION -> SmartAutomationApp(
                                rules = automationRules,
                                logs = automationLogs,
                                batteryPercent = uiState.systemStatus.batteryPercent,
                                isCharging = uiState.systemStatus.isCharging,
                                isConnected = uiState.systemStatus.isWifiConnected,
                                onUpsertRule = { viewModel.upsertAutomationRule(it) },
                                onDeleteRule = { viewModel.deleteAutomationRule(it) },
                                onInsertLog = { viewModel.insertAutomationLog(it) },
                                onClearLogs = { viewModel.clearAutomationLogs() },
                                onExecuteSafeAction = { type, value -> viewModel.executeSafeLauncherAction(type, value) },
                                onToast = { viewModel.showToast(it) },
                            )
                            WindowType.WORKFLOW_BUILDER -> WorkflowBuilderApp(
                                workflows = workflows,
                                logs = workflowLogs,
                                onUpsertWorkflow = { viewModel.upsertWorkflow(it) },
                                onDeleteWorkflow = { viewModel.deleteWorkflow(it) },
                                onInsertLog = { viewModel.insertWorkflowLog(it) },
                                onClearLogs = { viewModel.clearWorkflowLogs() },
                                onExecuteAction = { type, value -> viewModel.executeSafeLauncherAction(type, value) },
                                onToast = { viewModel.showToast(it) },
                            )
                        }
                    }
                }

            // 4. Task View Overlay with LT Virtual Desktops
            if (uiState.isTaskViewOpen) {
                TaskViewOverlay(
                    windows = uiState.windows,
                    virtualDesktopCount = settings.virtualDesktopCount,
                    virtualDesktopNames = settings.virtualDesktopNames,
                    activeDesktopIndex = uiState.activeDesktopIndex,
                    onSwitchDesktop = { viewModel.switchVirtualDesktop(it) },
                    onAddDesktop = { viewModel.addVirtualDesktop() },
                    onMoveWindowToDesktop = { winId, deskIdx -> viewModel.moveWindowToDesktop(winId, deskIdx) },
                    onSelectWindow = { viewModel.focusWindow(it) },
                    onCloseWindow = { viewModel.closeWindow(it) },
                    onOpenDesktop = { viewModel.minimizeAllWindows() },
                    onDismiss = { viewModel.closeAllOverlays() },
                )
            }

            // 5. Start Menu Overlay (includes full All Apps Drawer)
            StartMenuOverlay(
                visible = uiState.isStartMenuOpen,
                showAllApps = uiState.isStartMenuShowingAllApps,
                searchQuery = uiState.searchQuery,
                settings = settings,
                installedApps = uiState.installedApps,
                appRepository = viewModel.appRepository,
                onDismiss = { viewModel.closeAllOverlays() },
                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                onToggleAllApps = { viewModel.setStartMenuAllApps(it) },
                onLaunchKey = { viewModel.launchKey(it) },
                onTogglePin = { viewModel.togglePin(it) },
                onToggleHideApp = { viewModel.toggleHideApp(it) },
                onAddToDesktop = { label, kind, target ->
                    viewModel.addShortcutToDesktop(label, kind, target)
                },
                onRestartLauncher = { viewModel.restartLauncherUi() },
                onOpenAndroidSettings = { viewModel.appRepository.openAndroidSettings() },
                onOpenDefaultHomeSettings = { viewModel.appRepository.openDefaultHomeSettings() },
            )

            // 6. Quick Settings Panel
            QuickSettingsOverlay(
                visible = uiState.isQuickSettingsOpen,
                animationsEnabled = settings.animationsEnabled,
                systemStatus = uiState.systemStatus,
                themeMode = settings.themeMode,
                appRepository = viewModel.appRepository,
                onDismiss = { viewModel.closeAllOverlays() },
                onVolumeChange = { viewModel.setMediaVolume(it) },
                onBrightnessChange = { viewModel.setScreenBrightness(it) },
                onToggleTheme = {
                    val next = if (settings.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                    viewModel.setThemeMode(next)
                },
                onOpenLauncherSettings = { viewModel.openWindow(WindowType.SETTINGS) },
                onOpenDefaultHomeSettings = { viewModel.appRepository.openDefaultHomeSettings() },
            )

            // 7. Notification Center & Calendar Overlay
            NotificationCenterOverlay(
                visible = uiState.isNotificationCenterOpen,
                animationsEnabled = settings.animationsEnabled,
                notifications = uiState.notifications,
                appRepository = viewModel.appRepository,
                onClearNotifications = { viewModel.clearNotifications() },
                onOpenCalendarApp = { viewModel.openWindow(WindowType.CALENDAR) },
                onDismiss = { viewModel.closeAllOverlays() },
            )

            // 8. Transient Feedback Toast Pill
            AnimatedVisibility(
                visible = uiState.statusToast != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = acrylic.panelBackground,
                    border = BorderStroke(1.dp, acrylic.panelBorder),
                    shadowElevation = 10.dp,
                ) {
                    Text(
                        text = uiState.statusToast.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }

        // 9. Authentic Windows 11-style Bottom Taskbar
        TaskbarBar(
            settings = settings,
            systemStatus = uiState.systemStatus,
            openWindows = uiState.windows,
            focusedWindowId = uiState.focusedWindowId,
            isStartMenuOpen = uiState.isStartMenuOpen,
            isTaskViewOpen = uiState.isTaskViewOpen,
            isQuickSettingsOpen = uiState.isQuickSettingsOpen,
            isNotificationCenterOpen = uiState.isNotificationCenterOpen,
            isAutoRevealActive = uiState.isTaskbarRevealedWhenAutoHidden,
            onRevealAutoHidden = {
                viewModel.setTaskbarAutoReveal(!uiState.isTaskbarRevealedWhenAutoHidden)
            },
            onStartClick = { viewModel.toggleStartMenu(openToAllApps = false) },
            onSearchClick = { viewModel.toggleStartMenu(openToAllApps = true, focusSearch = true) },
            onTaskViewClick = { viewModel.toggleTaskView() },
            onWindowIconClick = { type -> viewModel.focusOrToggleWindowFromTaskbar(type) },
            onBrowserClick = { viewModel.launchBrowser() },
            onQuickSettingsClick = { viewModel.toggleQuickSettings() },
            onClockClick = { viewModel.toggleNotificationCenter() },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // 10. Optional App-Level Custom Lock / Welcome Overlay
        if (uiState.isLockOverlayVisible) {
            LauncherLockOverlay(
                settings = settings,
                profiles = desktopProfiles,
                verifyPin = { candidate -> viewModel.verifyLockPin(candidate) },
                onSelectProfile = { profile -> viewModel.applyDesktopProfile(profile) },
                onUnlock = { viewModel.dismissLockOverlay() },
                onUnlockAndOpen = { type ->
                    viewModel.dismissLockOverlay()
                    viewModel.openWindow(type)
                },
            )
        }
    }
}
