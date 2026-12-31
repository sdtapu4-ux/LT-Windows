package com.example.windowmanager

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Window
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Schema
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.commonui.BuiltInAppBadge
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlueDarkPrimary
import com.example.ui.theme.FluentCoral
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentMaximize
import com.example.ui.theme.FluentMinimize
import com.example.ui.theme.FluentPurple
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.FluentTeal
import com.example.ui.theme.LocalAcrylicColors
import kotlin.math.roundToInt

enum class SnapLayout(val label: String) {
    FLOATING("Float"),
    FULL("Maximize"),
    LEFT_HALF("Left Half"),
    RIGHT_HALF("Right Half"),
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right"),
}

enum class WindowType(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val startMaximizedOnCompact: Boolean = true,
    val category: String = "Productivity",
    val summary: String = "",
) {
    BROWSER("LT Browser", Icons.Rounded.Public, FluentBlueDarkPrimary, category = "Internet", summary = "Tabbed HTTPS browser with private mode & downloads"),
    FILE_EXPLORER("File Explorer", Icons.Rounded.Folder, FluentAmber, category = "System", summary = "Browse internal workspace & SAF folders safely"),
    PAINT("LT Paint", Icons.Rounded.Brush, FluentCoral, category = "Creative", summary = "Draw freehand, shapes, text stamps & export PNG"),
    MEDIA_PLAYER("LT Media Player", Icons.Rounded.PlayCircle, FluentPurple, category = "Media", summary = "Local audio/video playback, playlists & SRT subtitles"),
    TASK_MANAGER("LT Task Manager", Icons.Rounded.Speed, FluentTeal, category = "System", summary = "Live RAM, storage, CPU, battery & open windows"),
    IMAGE_VIEWER("LT Photos", Icons.Rounded.PhotoLibrary, FluentSuccess, category = "Media", summary = "View, edit brightness/contrast/filters & set wallpaper"),
    PDF_READER("LT PDF Reader", Icons.Rounded.PictureAsPdf, FluentDanger, category = "Productivity", summary = "Render PDFs, zoom, page jump & bookmarks"),
    CALENDAR("LT Calendar", Icons.Rounded.CalendarMonth, FluentCoral, category = "Productivity", summary = "Monthly calendar, events & local reminders"),
    ZIP_MANAGER("LT ZIP Manager", Icons.Rounded.FolderZip, FluentAmber, category = "System", summary = "Create & extract ZIP archives safely"),
    CLIPBOARD("LT Clipboard", Icons.Rounded.ContentPaste, FluentBlueDarkPrimary, category = "Productivity", summary = "Local clipboard history, pins & privacy pause"),
    QR_SCANNER("LT QR Scanner", Icons.Rounded.QrCodeScanner, FluentTeal, category = "Tools", summary = "Offline camera & photo QR/barcode scanner"),
    VOICE_RECORDER("LT Voice Recorder", Icons.Rounded.Mic, FluentDanger, category = "Media", summary = "Local AAC voice recording, waveform & playback"),
    WIDGETS_BOARD("LT Widgets", Icons.Rounded.Widgets, FluentBlueDarkPrimary, category = "Productivity", summary = "Clock, calendar, quick notes & device stats board"),
    THEME_STUDIO("LT Theme Studio", Icons.Rounded.Palette, FluentPurple, category = "Personalization", summary = "Wallpapers, accent colors, icons & taskbar studio"),
    BACKUP_RESTORE("LT Backup & Restore", Icons.Rounded.Backup, FluentSuccess, category = "System", summary = "Export & restore launcher settings via JSON"),
    RECYCLE_BIN("LT Recycle Bin", Icons.Rounded.Delete, FluentAmber, category = "System", summary = "Restore or permanently delete launcher files"),
    KEYBOARD_SHORTCUTS("LT Shortcuts", Icons.Rounded.Keyboard, FluentTeal, category = "System", summary = "Physical keyboard shortcut guide & toggle"),
    SHARE_CENTER("LT Share Center", Icons.Rounded.Share, FluentBlueDarkPrimary, category = "Productivity", summary = "Share files, links, notes & text via Android"),
    APP_STORE("LT App Store", Icons.Rounded.Storefront, FluentSuccess, category = "System", summary = "Catalog of LT Tapu Sutradhar's free built-in apps"),
    SYSTEM_INFO("LT System Info", Icons.Rounded.Computer, FluentTeal, category = "System", summary = "Hardware, Android version, RAM & battery specs"),
    SETTINGS("Settings", Icons.Rounded.Settings, FluentBlueDarkPrimary, category = "System", summary = "System, display, taskbar, Start Menu & launcher prefs"),
    CALCULATOR("Calculator", Icons.Rounded.Calculate, FluentTeal, startMaximizedOnCompact = false, category = "Tools", summary = "Arithmetic calculator with percent & history"),
    NOTEPAD("Notepad", Icons.Rounded.Description, FluentPurple, category = "Productivity", summary = "Local multi-note editor with link detection"),
    CLOCK("Clock", Icons.Rounded.Schedule, FluentBlueDarkPrimary, startMaximizedOnCompact = false, category = "Tools", summary = "Analog/digital clock, stopwatch & timer"),
    // Ultimate Desktop Pack Modules
    CODE_EDITOR("LT Code Editor", Icons.Rounded.Code, FluentTeal, category = "Developer", summary = "Offline multi-tab editor with syntax highlighting & HTML preview"),
    TERMINAL("LT Terminal", Icons.Rounded.Terminal, Color(0xFF1F2937), category = "Developer", summary = "Safe built-in command interpreter with tabs & history"),
    SCANNER("LT Scanner", Icons.Rounded.DocumentScanner, FluentBlueDarkPrimary, category = "Productivity", summary = "CameraX document scanner with filters & PDF export"),
    STICKY_NOTES("LT Sticky Notes", Icons.Rounded.StickyNote2, FluentAmber, category = "Productivity", summary = "Room-backed draggable desktop sticky notes"),
    SMART_SEARCH("Smart Search", Icons.Rounded.ManageSearch, FluentPurple, category = "System", summary = "Universal offline search across apps, notes, files & bookmarks"),
    DESKTOP_PROFILES("Desktop Profiles", Icons.Rounded.SwitchAccount, FluentSuccess, category = "Personalization", summary = "Instant Study, Work, Gaming & custom desktop modes"),
    NEARBY_SHARE("LT Nearby Share", Icons.Rounded.WifiTethering, FluentTeal, category = "System", summary = "Encrypted local Wi-Fi device-to-device file transfer"),
    LOCK_OVERLAY("Privacy Lock", Icons.Rounded.Lock, FluentDanger, category = "System", summary = "App-level welcome overlay, PIN & private note guard"),
    APP_SUGGESTIONS("Smart Suggestions", Icons.Rounded.TipsAndUpdates, FluentAmber, category = "System", summary = "Local Room usage engine with time-aware recommendations"),
    MULTI_DISPLAY("Multi-Monitor", Icons.Rounded.Monitor, FluentBlueDarkPrimary, category = "System", summary = "DisplayManager detection & Presentation desktop mode"),
    FOCUS_MODE("Focus Mode", Icons.Rounded.DoNotDisturbOn, FluentPurple, category = "Productivity", summary = "Distraction-free timer, ambient backdrop & session history"),
    WINDOW_APPEARANCE("Window Transparency", Icons.Rounded.Layers, FluentTeal, category = "Personalization", summary = "Built-in window opacity, corners, shadows & animations"),
    WALLPAPER_SLIDESHOW("Desktop Slideshow", Icons.Rounded.Slideshow, FluentCoral, category = "Personalization", summary = "SAF folder wallpaper slideshow with interval & shuffle"),
    ACTIVITY_CENTER("Activity Center", Icons.Rounded.History, FluentBlueDarkPrimary, category = "System", summary = "Local Room log of launcher apps, notes & settings events"),
    // Ultimate Experience 2.0 Modules
    OFFICE_HUB("LT Office Hub", Icons.Rounded.BusinessCenter, FluentBlueDarkPrimary, category = "Productivity", summary = "Unified local hub for Writer, Sheets & Slides"),
    WRITER("LT Writer", Icons.Rounded.EditNote, FluentBlueDarkPrimary, category = "Productivity", summary = "Rich text document editor with find/replace, export & print"),
    SHEETS("LT Sheets", Icons.Rounded.TableChart, FluentSuccess, category = "Productivity", summary = "Spreadsheet grid with SUM, AVERAGE, MIN, MAX, COUNT & CSV"),
    SLIDES("LT Slides", Icons.Rounded.Slideshow, FluentCoral, category = "Productivity", summary = "Presentation builder with images, preview & PDF export"),
    EBOOK_READER("LT E-book Reader", Icons.Rounded.Book, FluentAmber, category = "Productivity", summary = "Read PDF, EPUB, TXT & Markdown with themes & bookmarks"),
    AI_DESKTOP("LT AI Desktop", Icons.Rounded.AutoAwesome, FluentPurple, category = "Intelligence", summary = "Offline-first Bengali/English/Banglish assistant + optional BYO key"),
    DEV_STUDIO("LT Dev Studio", Icons.Rounded.DeveloperMode, FluentTeal, category = "Development", summary = "Local project workspace reusing LT Code Editor & viewers"),
    WEB_STUDIO("LT Web Studio", Icons.Rounded.Language, FluentCoral, category = "Development", summary = "HTML/CSS/JS live preview sandbox with console & device toggle"),
    GAME_CENTER("LT Game Center", Icons.Rounded.SportsEsports, FluentPurple, category = "Gaming", summary = "Installed game library, favorites, recent plays & profile"),
    COMMAND_CENTER("LT Command Center", Icons.Rounded.Dashboard, FluentBlueDarkPrimary, category = "System", summary = "Unified status dashboard & Android settings shortcuts"),
    WORKSPACE_MANAGER("LT Workspaces", Icons.Rounded.Workspaces, FluentSuccess, category = "Workspace", summary = "Independent Personal, Study, Work, Dev & Gaming workspaces"),
    STORAGE_ANALYZER("LT Storage Analyzer", Icons.Rounded.DataUsage, FluentAmber, category = "System", summary = "StatFs overview & SAF folder category/duplicate scanner"),
    SYSTEM_DIAGNOSTICS("LT Diagnostics", Icons.Rounded.HealthAndSafety, FluentTeal, category = "System", summary = "Launcher DB, storage, WebView health checks & TXT report"),
    NETWORK_MONITOR("LT Network Monitor", Icons.Rounded.NetworkCheck, FluentBlueDarkPrimary, category = "System", summary = "Live ConnectivityManager status, capabilities & history"),
    DESKTOP_TIMELINE("LT Timeline", Icons.Rounded.Timeline, FluentPurple, category = "Workspace", summary = "Launcher event timeline, export & layout snapshot restore"),
    // Ultimate Experience 3.0 Modules
    SECURITY_PRIVACY("LT Security & Privacy", Icons.Rounded.Security, FluentSuccess, category = "Security", summary = "Security dashboard, Biometric App Lock, AES-GCM Vault & report"),
    CLOUD_STORAGE("LT Cloud & Storage", Icons.Rounded.CloudDone, FluentBlueDarkPrimary, category = "Storage", summary = "Personal drive, verified backups, QR sync & cloud adapters"),
    DAILY_PLANNER("LT Daily Planner", Icons.Rounded.EventNote, FluentAmber, category = "Productivity", summary = "Daily/weekly/monthly tasks with priorities, categories & Room DB"),
    HABIT_TRACKER("LT Habit Tracker", Icons.Rounded.TrackChanges, FluentSuccess, category = "Productivity", summary = "Check-ins, real streak math, weekly/monthly calendar & charts"),
    POMODORO("LT Pomodoro", Icons.Rounded.Timer, FluentCoral, category = "Productivity", summary = "Focus/break timer, goals, sound cue & session statistics"),
    WIDGETS_STUDIO("LT Widgets Studio", Icons.Rounded.DashboardCustomize, FluentPurple, category = "Desktop", summary = "Configure, resize, style & place internal launcher widgets"),
    WINDOW_MANAGER_PRO("LT Window Manager Pro", Icons.Rounded.Window, FluentTeal, category = "Desktop", summary = "Save/restore multi-window layouts, snap presets & styling"),
    ACCESSIBILITY_SUITE("LT Accessibility Suite", Icons.Rounded.AccessibilityNew, FluentBlueDarkPrimary, category = "Accessibility", summary = "Text scale, high contrast, reduced motion & touch targets"),
    PERSONALIZATION_STUDIO("LT Personalization", Icons.Rounded.Style, FluentPurple, category = "Desktop", summary = "Theme, icon spacing, wallpaper, taskbar & profile studio"),
    DIAGRAM_STUDIO("LT Diagram Studio", Icons.Rounded.AccountTree, FluentTeal, category = "Creative", summary = "Shapes, arrows, grid snap, templates, undo/redo, PNG & JSON"),
    MIND_MAP("LT Mind Map", Icons.Rounded.Hub, FluentCoral, category = "Creative", summary = "Root/child/sibling nodes, collapse, auto-layout, SVG & PNG"),
    LOCAL_SERVER("LT Local Server", Icons.Rounded.Dns, FluentSuccess, category = "Development", summary = "Localhost/opt-in LAN static HTTP server with QR & logs"),
    // Ultimate Experience 4.0 Modules
    COMMUNICATION_SUITE("LT Communication", Icons.Rounded.Forum, FluentBlueDarkPrimary, category = "Communication", summary = "IMAPS/SMTPS Mail, Contacts, Calendar Pro, Meetings, QR & Message Center"),
    PHOTO_STUDIO("LT Photo Studio", Icons.Rounded.PhotoCamera, FluentCoral, category = "Creative Studio", summary = "Non-destructive crop, rotate, adjust, filters, watermark & export"),
    VIDEO_STUDIO("LT Video Studio", Icons.Rounded.MovieCreation, FluentPurple, category = "Media Tools", summary = "Native MediaExtractor/MediaMuxer MP4 trim, mute & audio extract"),
    AUDIO_STUDIO("LT Audio Studio", Icons.Rounded.GraphicEq, FluentTeal, category = "Media Tools", summary = "Local player with speed/repeat/shuffle & AAC voice recorder"),
    GIF_STUDIO("LT GIF Studio", Icons.Rounded.GifBox, FluentAmber, category = "Creative Studio", summary = "Memory-safe animated GIF89a creator with frame reorder & overlay"),
    SCREENSHOT_STUDIO("LT Screenshot Studio", Icons.Rounded.Screenshot, FluentBlueDarkPrimary, category = "Creative Studio", summary = "Annotate screenshots with pen, highlighter, redact, rotate & folders"),
    SCREEN_RECORDER("LT Screen Recorder", Icons.Rounded.Videocam, FluentDanger, category = "Media Tools", summary = "User-consented MediaProjection foreground screen recorder"),
    ARCHIVE_MANAGER("LT Archive Manager", Icons.Rounded.FolderZip, FluentAmber, category = "File Utilities", summary = "Secure ZIP/GZIP manager with Zip Slip blocking & safety cap"),
    FILE_COMPARATOR("LT File Comparator", Icons.Rounded.Compare, FluentTeal, category = "File Utilities", summary = "Streaming binary/SHA-256 comparison & line-by-line text diff"),
    EDUCATION_CENTER("LT Education Center", Icons.Rounded.School, FluentSuccess, category = "Education", summary = "SM-2 Flashcards, Quiz Maker, Dictionary, Formulas, Exams & Handwriting"),
    SMART_AUTOMATION("LT Smart Automation", Icons.Rounded.AutoFixHigh, FluentPurple, category = "Automation", summary = "Safe WorkManager automations with conditions & user approval"),
    WORKFLOW_BUILDER("LT Workflow Builder", Icons.Rounded.Schema, FluentBlueDarkPrimary, category = "Automation", summary = "Visual no-code node workflow editor with validation & 8 templates"),
}

data class DesktopWindow(
    val id: String,
    val type: WindowType,
    val desktopIndex: Int = 0,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val snapLayout: SnapLayout = if (isMaximized) SnapLayout.FULL else SnapLayout.FLOATING,
    val zOrder: Int = 0,
    val offsetXDp: Float = 16f,
    val offsetYDp: Float = 44f,
    val extraImagePath: String? = null,
    val settingsInitialCategory: String? = null,
    val extraUrl: String? = null,
)

@Composable
fun DesktopWindowFrame(
    window: DesktopWindow,
    isFocused: Boolean,
    animationsEnabled: Boolean,
    windowOpacity: Float = 0.97f,
    windowCornerRadiusDp: Float = 12f,
    windowShadowEnabled: Boolean = true,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onApplySnap: (SnapLayout) -> Unit,
    onClose: () -> Unit,
    onDragEnd: (Float, Float) -> Unit,
    content: @Composable () -> Unit,
) {
    val acrylic = LocalAcrylicColors.current
    val density = LocalDensity.current
    var showSnapMenu by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(window.zOrder.toFloat()),
    ) {
        val parentW = maxWidth.value
        val parentH = maxHeight.value
        val isCompactWidth = parentW < 560f

        val snap = if (window.isMaximized) SnapLayout.FULL else window.snapLayout
        val (targetW, targetH, snapX, snapY) = when (snap) {
            SnapLayout.FULL -> listOf(parentW, parentH, 0f, 0f)
            SnapLayout.LEFT_HALF -> listOf(parentW * 0.5f, parentH, 0f, 0f)
            SnapLayout.RIGHT_HALF -> listOf(parentW * 0.5f, parentH, parentW * 0.5f, 0f)
            SnapLayout.TOP_LEFT -> listOf(parentW * 0.5f, parentH * 0.5f, 0f, 0f)
            SnapLayout.TOP_RIGHT -> listOf(parentW * 0.5f, parentH * 0.5f, parentW * 0.5f, 0f)
            SnapLayout.BOTTOM_LEFT -> listOf(parentW * 0.5f, parentH * 0.5f, 0f, parentH * 0.5f)
            SnapLayout.BOTTOM_RIGHT -> listOf(parentW * 0.5f, parentH * 0.5f, parentW * 0.5f, parentH * 0.5f)
            SnapLayout.FLOATING -> {
                val w = if (isCompactWidth) (parentW - 20f).coerceAtLeast(260f) else (parentW * 0.68f).coerceIn(360f, 760f)
                val h = (parentH * if (window.type == WindowType.CALCULATOR) 0.72f else 0.80f).coerceIn(320f, 680f)
                listOf(w, h, window.offsetXDp.coerceIn(0f, (parentW - w).coerceAtLeast(0f)), window.offsetYDp.coerceIn(0f, (parentH - h).coerceAtLeast(0f)))
            }
        }

        var dragOffsetX by remember(window.id, snap, window.offsetXDp) { mutableFloatStateOf(snapX) }
        var dragOffsetY by remember(window.id, snap, window.offsetYDp) { mutableFloatStateOf(snapY) }
        val isEdgeToEdge = snap != SnapLayout.FLOATING
        val cornerRadius = if (snap == SnapLayout.FULL) 0.dp else windowCornerRadiusDp.coerceIn(0f, 24f).dp
        val shape = RoundedCornerShape(cornerRadius)
        val borderColor = if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else acrylic.panelBorder
        val surfaceAlpha = windowOpacity.coerceIn(0.60f, 1.0f)

        AnimatedVisibility(
            visible = !window.isMinimized,
            enter = if (animationsEnabled) fadeIn() + scaleIn(initialScale = 0.94f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) else fadeIn(),
            exit = if (animationsEnabled) fadeOut() + scaleOut(targetScale = 0.92f) else fadeOut(),
        ) {
            Surface(
                modifier = Modifier
                    .offset {
                        with(density) { IntOffset(dragOffsetX.dp.toPx().roundToInt(), dragOffsetY.dp.toPx().roundToInt()) }
                    }
                    .width(targetW.dp)
                    .height(targetH.dp)
                    .then(
                        if (!isEdgeToEdge && windowShadowEnabled) Modifier.shadow(if (isFocused) 20.dp else 8.dp, shape = shape, clip = false)
                        else Modifier
                    )
                    .clickable(interactionSource = null, indication = null) { onFocus() }
                    .testTag("window_${window.type.name.lowercase()}"),
                shape = shape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha),
                border = if (snap == SnapLayout.FULL) null else BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Draggable Title Bar with Snap Layouts menu
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(acrylic.titleBarBackground)
                            .pointerInput(window.id, snap, parentW, parentH) {
                                if (snap == SnapLayout.FLOATING) {
                                    detectDragGestures(
                                        onDragStart = { onFocus() },
                                        onDragEnd = { onDragEnd(dragOffsetX, dragOffsetY) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetX = (dragOffsetX + dragAmount.x / density.density).coerceIn(0f, (parentW - targetW).coerceAtLeast(0f))
                                            dragOffsetY = (dragOffsetY + dragAmount.y / density.density).coerceIn(0f, (parentH - 56f).coerceAtLeast(0f))
                                        },
                                    )
                                }
                            }
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BuiltInAppBadge(window.type, sizeDp = 24.dp, iconSizeDp = 15.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = window.type.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box {
                            IconButton(
                                onClick = { showSnapMenu = true },
                                modifier = Modifier.testTag("window_snap_${window.type.name.lowercase()}"),
                            ) {
                                Icon(Icons.Rounded.ViewQuilt, "Snap layout", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            DropdownMenu(expanded = showSnapMenu, onDismissRequest = { showSnapMenu = false }) {
                                SnapLayout.entries.forEach { layout ->
                                    DropdownMenuItem(
                                        text = { Text(layout.label) },
                                        onClick = { showSnapMenu = false; onApplySnap(layout) },
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onMinimize) {
                            Icon(Icons.Rounded.Remove, "Minimize ${window.type.title}", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onToggleMaximize) {
                            Icon(
                                if (snap == SnapLayout.FULL) Icons.Outlined.CloseFullscreen else Icons.Outlined.CropSquare,
                                if (snap == SnapLayout.FULL) "Restore" else "Maximize",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, "Close ${window.type.title}", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Box(modifier = Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }
}

@Composable
fun TaskViewOverlay(
    windows: List<DesktopWindow>,
    virtualDesktopCount: Int,
    virtualDesktopNames: List<String>,
    activeDesktopIndex: Int,
    onSwitchDesktop: (Int) -> Unit,
    onAddDesktop: () -> Unit,
    onMoveWindowToDesktop: (String, Int) -> Unit,
    onSelectWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onOpenDesktop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val acrylic = LocalAcrylicColors.current
    val currentWindows = windows.filter { it.desktopIndex == activeDesktopIndex }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.60f))
            .clickable(interactionSource = null, indication = null) { onDismiss() }
            .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Task View", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(
                        "${virtualDesktopNames.getOrElse(activeDesktopIndex) { "Desktop ${activeDesktopIndex + 1}" }} • ${currentWindows.size} window(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
                Surface(
                    onClick = onOpenDesktop,
                    shape = RoundedCornerShape(10.dp),
                    color = acrylic.panelBackground,
                    border = BorderStroke(1.dp, acrylic.panelBorder),
                ) {
                    Text("Show Desktop", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
                }
            }

            Spacer(Modifier.height(14.dp))
            // LT Virtual Desktops Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until virtualDesktopCount) {
                    val label = virtualDesktopNames.getOrElse(i) { "Desktop ${i + 1}" }
                    val count = windows.count { it.desktopIndex == i }
                    FilterChip(
                        selected = activeDesktopIndex == i,
                        onClick = { onSwitchDesktop(i) },
                        leadingIcon = { Icon(Icons.Rounded.DesktopWindows, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("$label ($count)") },
                    )
                }
                if (virtualDesktopCount < 4) {
                    FilterChip(
                        selected = false,
                        onClick = onAddDesktop,
                        leadingIcon = { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("New Desktop") },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            if (currentWindows.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(shape = RoundedCornerShape(16.dp), color = acrylic.panelBackground, border = BorderStroke(1.dp, acrylic.panelBorder)) {
                        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Computer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("This virtual desktop is clear", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(currentWindows, key = { it.id }) { win ->
                        Surface(
                            onClick = { onSelectWindow(win.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = acrylic.panelBackground,
                            border = BorderStroke(1.dp, acrylic.panelBorder),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BuiltInAppBadge(win.type, sizeDp = 26.dp, iconSizeDp = 15.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(win.type.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onCloseWindow(win.id) }) {
                                        Icon(Icons.Rounded.Close, "Close", modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(8.dp)).background(win.type.accent.copy(alpha = 0.14f)),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(FluentMinimize))
                                    Spacer(Modifier.width(4.dp))
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(FluentMaximize))
                                    Spacer(Modifier.width(4.dp))
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(FluentDanger))
                                    Spacer(Modifier.width(8.dp))
                                    Text(win.snapLayout.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                                if (virtualDesktopCount > 1) {
                                    Spacer(Modifier.height(6.dp))
                                    val nextDesktop = (activeDesktopIndex + 1) % virtualDesktopCount
                                    Text(
                                        text = "Move to Desktop ${nextDesktop + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable { onMoveWindowToDesktop(win.id, nextDesktop) }.padding(vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
