package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.LtBrowserApp
import com.example.builtinapps.CalculatorApp
import com.example.builtinapps.CalendarApp
import com.example.builtinapps.ClockApp
import com.example.builtinapps.ImageViewerApp
import com.example.builtinapps.NotepadApp
import com.example.builtinapps.SystemInfoApp
import com.example.datastore.ThemeMode
import com.example.desktop.DesktopScreen
import com.example.fileexplorer.FileExplorerApp
import com.example.launcher.LauncherViewModel
import com.example.notificationcenter.NotificationCenterOverlay
import com.example.quicksettings.QuickSettingsOverlay
import com.example.settings.SettingsApp
import com.example.startmenu.StartMenuOverlay
import com.example.taskbar.TaskbarBar
import com.example.ui.theme.LocalAcrylicColors
import com.example.ui.theme.MyApplicationTheme
import com.example.wallpaper.DesktopWallpaperLayer
import com.example.windowmanager.DesktopWindowFrame
import com.example.windowmanager.TaskViewOverlay
import com.example.windowmanager.WindowType
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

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
            MyApplicationTheme(darkTheme = darkTheme) {
                LauncherRootScreen(viewModel = viewModel)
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
}

@Composable
private fun LauncherRootScreen(viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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
            )

            // 3. Open Built-In Application Windows
            uiState.windows.sortedBy { it.zOrder }.forEach { window ->
                DesktopWindowFrame(
                    window = window,
                    isFocused = window.id == uiState.focusedWindowId,
                    animationsEnabled = settings.animationsEnabled,
                    onFocus = { viewModel.focusWindow(window.id) },
                    onMinimize = { viewModel.minimizeWindow(window.id) },
                    onToggleMaximize = { viewModel.toggleMaximizeWindow(window.id) },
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
                        WindowType.CALENDAR -> CalendarApp(
                            events = settings.calendarEvents,
                            onAddEvent = { date, title -> viewModel.addCalendarEvent(date, title) },
                            onDeleteEvent = { viewModel.deleteCalendarEvent(it) },
                        )
                        WindowType.IMAGE_VIEWER -> ImageViewerApp(
                            initialImagePath = window.extraImagePath,
                            onSetWallpaperUri = { viewModel.applyCustomWallpaperUri(it) },
                            onSetWallpaperFile = { viewModel.applyCustomWallpaperFile(it) },
                            onSetWallpaperPreset = { viewModel.setWallpaperPreset(it) },
                        )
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
                    }
                }
            }

            // 4. Task View Overlay
            if (uiState.isTaskViewOpen) {
                TaskViewOverlay(
                    windows = uiState.windows,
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
    }
}
