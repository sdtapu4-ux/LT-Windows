package com.example.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.ViewCompact
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.commonui.AcrylicPanel
import com.example.commonui.BuiltInAppBadge
import com.example.commonui.DesktopFolderBadge
import com.example.commonui.FolderHeaderIcon
import com.example.commonui.MenuActionRow
import com.example.commonui.RealAppIcon
import com.example.database.StickyNoteEntity
import com.example.datastore.DesktopShortcut
import com.example.datastore.LauncherSettings
import com.example.datastore.ShortcutKind
import com.example.launcher.AppRepository
import com.example.launcher.InstalledAppInfo
import com.example.stickynotes.DesktopPinnedStickyNote
import com.example.ui.theme.LocalAcrylicColors
import com.example.windowmanager.WindowType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DesktopScreen(
    settings: LauncherSettings,
    installedApps: List<InstalledAppInfo>,
    appRepository: AppRepository,
    isDefaultHome: Boolean,
    openFolderId: String?,
    onDesktopTap: () -> Unit,
    onRefreshDesktop: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onMoveShortcut: (String, Float, Float) -> Unit,
    onResetGrid: () -> Unit,
    onOpenWindow: (WindowType, String?) -> Unit,
    onLaunchKey: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onOpenFolder: (String?) -> Unit,
    onRemoveFromFolder: (String, String) -> Unit,
    onAddToFolder: (String, String) -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    onDismissWelcomeBanner: () -> Unit,
    pinnedStickyNotes: List<StickyNoteEntity> = emptyList(),
    hidePrivateNotes: Boolean = false,
    focusHideWidgets: Boolean = false,
    onMoveStickyNote: (String, Float, Float) -> Unit = { _, _, _ -> },
    onUnpinStickyNote: (String) -> Unit = {},
    onNewStickyNote: () -> Unit = {},
    onSetDesktopSortMode: (String) -> Unit = {},
    onSetDesktopViewMode: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val acrylic = LocalAcrylicColors.current
    var showDesktopMenu by remember { mutableStateOf(false) }
    var desktopMenuOffset by remember { mutableStateOf(Offset.Zero) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("New Folder") }
    var renameFolderTarget by remember { mutableStateOf<DesktopShortcut?>(null) }
    var renameFolderText by remember { mutableStateOf("") }
    var selectedShortcutId by remember { mutableStateOf<String?>(null) }

    // Live clock state (lightweight 15s tick for low CPU)
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }
    val timePattern = if (settings.use24HourClock) "HH:mm" else "h:mm a"
    val timeText = remember(now, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(now)
    }
    val dateText = remember(now) {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now)
    }

    val isCompactView = settings.desktopViewMode == "COMPACT"
    val effectiveIconSize = if (isCompactView) (settings.iconSize.dpSize * 0.80f).coerceAtLeast(32f) else settings.iconSize.dpSize
    val effectiveCellW = if (isCompactView) (settings.iconSize.cellWidthDp * 0.86f).coerceAtLeast(66f) else settings.iconSize.cellWidthDp
    val effectiveCellH = if (isCompactView) (settings.iconSize.cellHeightDp * 0.84f).coerceAtLeast(70f) else settings.iconSize.cellHeightDp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            val change = event.changes.firstOrNull()
                            if (change != null) {
                                selectedShortcutId = null
                                desktopMenuOffset = change.position
                                showDesktopMenu = true
                                change.consume()
                            }
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        selectedShortcutId = null
                        showDesktopMenu = false
                        onDesktopTap()
                    },
                    onLongPress = { offset ->
                        selectedShortcutId = null
                        desktopMenuOffset = offset
                        showDesktopMenu = true
                    },
                )
            }
            .testTag("desktop_canvas"),
    ) {
        val containerWidthDp = maxWidth.value
        val containerHeightDp = maxHeight.value

        // Desktop Live Date & Time Hero Widget
        if (settings.showDesktopClockWidget && !focusHideWidgets) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Light,
                        shadow = Shadow(
                            color = acrylic.desktopTextShadow,
                            offset = Offset(0f, 3f),
                            blurRadius = 10f,
                        ),
                    ),
                    color = acrylic.desktopText,
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(
                            color = acrylic.desktopTextShadow,
                            offset = Offset(0f, 2f),
                            blurRadius = 8f,
                        ),
                    ),
                    color = acrylic.desktopText.copy(alpha = 0.92f),
                )
            }
        }

        // Optional compact Default Home Launcher onboarding pill
        if (settings.showWelcomeBanner && !isDefaultHome) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 14.dp)
                    .widthIn(max = 260.dp)
                    .testTag("default_home_banner"),
                shape = RoundedCornerShape(12.dp),
                color = acrylic.panelBackground,
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Set as Default Home",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clickable { onOpenDefaultHomeSettings() }
                            .padding(vertical = 8.dp),
                    )
                    IconButton(onClick = onDismissWelcomeBanner) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss tip",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Draggable Desktop Shortcuts & Folders (sorted when NAME or TYPE is selected)
        val displayedShortcuts = remember(settings.desktopShortcuts, settings.desktopSortMode, containerWidthDp, effectiveCellW, effectiveCellH) {
            when (settings.desktopSortMode) {
                "NAME" -> {
                    val cols = ((containerWidthDp - 16f) / (effectiveCellW + 8f)).toInt().coerceAtLeast(1)
                    settings.desktopShortcuts.sortedBy { it.label.lowercase() }.mapIndexed { idx, sc ->
                        sc.copy(xDp = 12f + (idx % cols) * (effectiveCellW + 8f), yDp = 118f + (idx / cols) * (effectiveCellH + 8f))
                    }
                }
                "TYPE" -> {
                    val cols = ((containerWidthDp - 16f) / (effectiveCellW + 8f)).toInt().coerceAtLeast(1)
                    settings.desktopShortcuts.sortedWith(compareBy({ it.kind.ordinal }, { it.label.lowercase() })).mapIndexed { idx, sc ->
                        sc.copy(xDp = 12f + (idx % cols) * (effectiveCellW + 8f), yDp = 118f + (idx / cols) * (effectiveCellH + 8f))
                    }
                }
                else -> settings.desktopShortcuts
            }
        }
        displayedShortcuts.forEach { shortcut ->
            DesktopShortcutItem(
                shortcut = shortcut,
                iconSizeDp = effectiveIconSize,
                cellWidthDp = effectiveCellW,
                cellHeightDp = effectiveCellH,
                containerWidthDp = containerWidthDp,
                containerHeightDp = containerHeightDp,
                isSelected = selectedShortcutId == shortcut.id,
                isPinned = when (shortcut.kind) {
                    ShortcutKind.BUILT_IN -> settings.pinnedApps.contains("builtin:${shortcut.target}")
                    ShortcutKind.ANDROID_APP -> settings.pinnedApps.contains(shortcut.target)
                    ShortcutKind.FOLDER -> false
                },
                appRepository = appRepository,
                onSelect = { selectedShortcutId = shortcut.id },
                onOpen = {
                    selectedShortcutId = null
                    when (shortcut.kind) {
                        ShortcutKind.BUILT_IN -> {
                            runCatching { WindowType.valueOf(shortcut.target) }.getOrNull()
                                ?.let { onOpenWindow(it, null) }
                        }
                        ShortcutKind.ANDROID_APP -> onLaunchKey(shortcut.target)
                        ShortcutKind.FOLDER -> onOpenFolder(shortcut.id)
                    }
                },
                onMoveCommit = { newX, newY ->
                    if (settings.desktopSortMode != "CUSTOM") onSetDesktopSortMode("CUSTOM")
                    onMoveShortcut(shortcut.id, newX, newY)
                },
                onTogglePin = {
                    val key = if (shortcut.kind == ShortcutKind.BUILT_IN) "builtin:${shortcut.target}" else shortcut.target
                    onTogglePin(key)
                },
                onRenameFolder = {
                    renameFolderTarget = shortcut
                    renameFolderText = shortcut.label
                },
                onRemove = { onRemoveShortcut(shortcut.id) },
                onAppInfo = {
                    if (shortcut.kind == ShortcutKind.ANDROID_APP) {
                        appRepository.openAppInfo(shortcut.target)
                    }
                },
            )
        }

        // Pinned Room Sticky Notes Overlay (hidden during Focus Mode widgets-hide or if private guard enabled)
        if (!focusHideWidgets) {
            pinnedStickyNotes
                .filter { !(hidePrivateNotes && it.isPrivate) }
                .forEach { note ->
                    DesktopPinnedStickyNote(
                        note = note,
                        containerWidthDp = containerWidthDp,
                        containerHeightDp = containerHeightDp,
                        onMoveCommit = { x, y -> onMoveStickyNote(note.id, x, y) },
                        onUnpin = { onUnpinStickyNote(note.id) },
                        onOpenEditor = { onOpenWindow(WindowType.STICKY_NOTES, null) },
                    )
                }
        }

        // Empty desktop hint
        if (settings.desktopShortcuts.isEmpty()) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                shape = RoundedCornerShape(14.dp),
                color = acrylic.panelBackground,
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.Apps, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Long-press desktop for options",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Or open All Apps to pin shortcuts here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Right-click / Long-press Desktop Context Menu
        AnimatedVisibility(
            visible = showDesktopMenu,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.offset {
                val maxX = with(density) { (containerWidthDp - 242f).coerceAtLeast(8f).dp.toPx() }
                val maxY = with(density) { (containerHeightDp - 470f).coerceAtLeast(8f).dp.toPx() }
                IntOffset(
                    desktopMenuOffset.x.coerceIn(12f, maxX).roundToInt(),
                    desktopMenuOffset.y.coerceIn(12f, maxY).roundToInt(),
                )
            },
        ) {
            AcrylicPanel(
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .width(236.dp)
                    .testTag("desktop_context_menu"),
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    MenuActionRow(
                        icon = Icons.Rounded.ViewCompact,
                        label = if (isCompactView) "View: Compact (switch Icons)" else "View: Icons (switch Compact)",
                        onClick = {
                            showDesktopMenu = false
                            onSetDesktopViewMode(if (isCompactView) "ICONS" else "COMPACT")
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.SortByAlpha,
                        label = when (settings.desktopSortMode) {
                            "NAME" -> "Sort by: Name → Type"
                            "TYPE" -> "Sort by: Type → Custom"
                            else -> "Sort by: Custom → Name"
                        },
                        onClick = {
                            showDesktopMenu = false
                            val next = when (settings.desktopSortMode) {
                                "CUSTOM" -> "NAME"
                                "NAME" -> "TYPE"
                                else -> "CUSTOM"
                            }
                            onSetDesktopSortMode(next)
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.Refresh,
                        label = "Refresh desktop",
                        onClick = {
                            showDesktopMenu = false
                            onRefreshDesktop()
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.GridView,
                        label = "Arrange icons grid",
                        onClick = {
                            showDesktopMenu = false
                            onSetDesktopSortMode("CUSTOM")
                            onResetGrid()
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline)
                    MenuActionRow(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = "New folder",
                        onClick = {
                            showDesktopMenu = false
                            newFolderName = "New Folder"
                            showNewFolderDialog = true
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.StickyNote2,
                        label = "New sticky note",
                        onClick = {
                            showDesktopMenu = false
                            onNewStickyNote()
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.Apps,
                        label = "Browse all apps",
                        onClick = {
                            showDesktopMenu = false
                            onOpenAppDrawer()
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline)
                    MenuActionRow(
                        icon = Icons.Rounded.Palette,
                        label = "Personalize",
                        onClick = {
                            showDesktopMenu = false
                            onOpenWindow(WindowType.THEME_STUDIO, null)
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.SwitchAccount,
                        label = "Desktop profiles",
                        onClick = {
                            showDesktopMenu = false
                            onOpenWindow(WindowType.DESKTOP_PROFILES, null)
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.Slideshow,
                        label = "Wallpaper slideshow",
                        onClick = {
                            showDesktopMenu = false
                            onOpenWindow(WindowType.WALLPAPER_SLIDESHOW, null)
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.Settings,
                        label = "Display & settings",
                        onClick = {
                            showDesktopMenu = false
                            onOpenWindow(WindowType.SETTINGS, "Display")
                        },
                    )
                    MenuActionRow(
                        icon = Icons.Rounded.Home,
                        label = "Default Home app",
                        onClick = {
                            showDesktopMenu = false
                            onOpenDefaultHomeSettings()
                        },
                    )
                }
            }
        }

        // Open Desktop Folder Modal
        val activeFolder = settings.desktopShortcuts.firstOrNull { it.id == openFolderId }
        if (activeFolder != null) {
            DesktopFolderModal(
                folder = activeFolder,
                installedApps = installedApps,
                appRepository = appRepository,
                onDismiss = { onOpenFolder(null) },
                onLaunchItem = { key -> onLaunchKey(key) },
                onRemoveItem = { key -> onRemoveFromFolder(activeFolder.id, key) },
                onAddItem = { key -> onAddToFolder(activeFolder.id, key) },
                onRename = {
                    renameFolderTarget = activeFolder
                    renameFolderText = activeFolder.label
                },
            )
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create Desktop Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateFolder(newFolderName.trim())
                    showNewFolderDialog = false
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    val renameTarget = renameFolderTarget
    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameFolderTarget = null },
            title = { Text("Rename Folder") },
            text = {
                OutlinedTextField(
                    value = renameFolderText,
                    onValueChange = { renameFolderText = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameFolder(renameTarget.id, renameFolderText.trim())
                    renameFolderTarget = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameFolderTarget = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun DesktopShortcutItem(
    shortcut: DesktopShortcut,
    iconSizeDp: Float,
    cellWidthDp: Float,
    cellHeightDp: Float,
    containerWidthDp: Float,
    containerHeightDp: Float,
    isSelected: Boolean,
    isPinned: Boolean,
    appRepository: AppRepository,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onMoveCommit: (Float, Float) -> Unit,
    onTogglePin: () -> Unit,
    onRenameFolder: () -> Unit,
    onRemove: () -> Unit,
    onAppInfo: () -> Unit,
) {
    val density = LocalDensity.current
    val acrylic = LocalAcrylicColors.current
    var offsetX by remember(shortcut.id, shortcut.xDp) { mutableFloatStateOf(shortcut.xDp) }
    var offsetY by remember(shortcut.id, shortcut.yDp) { mutableFloatStateOf(shortcut.yDp) }
    var isDragging by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .offset {
                with(density) {
                    IntOffset(
                        offsetX.coerceIn(4f, (containerWidthDp - cellWidthDp).coerceAtLeast(4f)).dp.toPx().roundToInt(),
                        offsetY.coerceIn(8f, (containerHeightDp - cellHeightDp).coerceAtLeast(8f)).dp.toPx().roundToInt(),
                    )
                }
            }
            .width(cellWidthDp.dp)
            .height(cellHeightDp.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isDragging -> Color.White.copy(alpha = 0.28f)
                    isSelected -> Color.White.copy(alpha = 0.18f)
                    else -> Color.Transparent
                }
            )
            .pointerInput(shortcut.id, containerWidthDp, containerHeightDp) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        isDragging = true
                        onSelect()
                        showMenu = false
                    },
                    onDragCancel = { isDragging = false },
                    onDragEnd = {
                        isDragging = false
                        // Light snap-to-12dp grid for tidy Windows feel
                        val snappedX = (offsetX / 12f).roundToInt() * 12f
                        val snappedY = (offsetY / 12f).roundToInt() * 12f
                        offsetX = snappedX.coerceIn(4f, (containerWidthDp - cellWidthDp).coerceAtLeast(4f))
                        offsetY = snappedY.coerceIn(8f, (containerHeightDp - cellHeightDp).coerceAtLeast(8f))
                        onMoveCommit(offsetX, offsetY)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x / density.density)
                            .coerceIn(4f, (containerWidthDp - cellWidthDp).coerceAtLeast(4f))
                        offsetY = (offsetY + dragAmount.y / density.density)
                            .coerceIn(8f, (containerHeightDp - cellHeightDp).coerceAtLeast(8f))
                    },
                )
            }
            .clickable { onOpen() }
            .padding(4.dp)
            .testTag("desktop_shortcut_${shortcut.id}"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when (shortcut.kind) {
                ShortcutKind.BUILT_IN -> {
                    val winType = runCatching { WindowType.valueOf(shortcut.target) }.getOrDefault(WindowType.FILE_EXPLORER)
                    BuiltInAppBadge(
                        type = winType,
                        sizeDp = iconSizeDp.dp,
                        iconSizeDp = (iconSizeDp * 0.56f).dp,
                    )
                }
                ShortcutKind.ANDROID_APP -> {
                    RealAppIcon(
                        packageName = shortcut.target,
                        appRepository = appRepository,
                        label = shortcut.label,
                        sizeDp = iconSizeDp.dp,
                    )
                }
                ShortcutKind.FOLDER -> {
                    DesktopFolderBadge(
                        sizeDp = iconSizeDp.dp,
                        itemCount = shortcut.folderItems.size,
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = shortcut.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(
                        color = acrylic.desktopTextShadow,
                        offset = Offset(0f, 1.5f),
                        blurRadius = 5f,
                    ),
                ),
                color = acrylic.desktopText,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Subtle shortcut action trigger visible when selected
        if (isSelected) {
            Surface(
                onClick = { showMenu = true },
                shape = RoundedCornerShape(6.dp),
                color = acrylic.panelBackground,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(24.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Info, "Options", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(14.dp))
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
        ) {
            DropdownMenuItem(
                text = { Text("Open") },
                leadingIcon = { Icon(Icons.Rounded.OpenInNew, null) },
                onClick = {
                    showMenu = false
                    onOpen()
                },
            )
            if (shortcut.kind != ShortcutKind.FOLDER) {
                DropdownMenuItem(
                    text = { Text(if (isPinned) "Unpin from Start" else "Pin to Start") },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                    onClick = {
                        showMenu = false
                        onTogglePin()
                    },
                )
            } else {
                DropdownMenuItem(
                    text = { Text("Rename folder") },
                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                    onClick = {
                        showMenu = false
                        onRenameFolder()
                    },
                )
            }
            if (shortcut.kind == ShortcutKind.ANDROID_APP) {
                DropdownMenuItem(
                    text = { Text("App info") },
                    leadingIcon = { Icon(Icons.Rounded.Info, null) },
                    onClick = {
                        showMenu = false
                        onAppInfo()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("Remove from desktop") },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                onClick = {
                    showMenu = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun DesktopFolderModal(
    folder: DesktopShortcut,
    installedApps: List<InstalledAppInfo>,
    appRepository: AppRepository,
    onDismiss: () -> Unit,
    onLaunchItem: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddItem: (String) -> Unit,
    onRename: () -> Unit,
) {
    var showAddPicker by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = null, indication = null) { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        AcrylicPanel(
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clickable(interactionSource = null, indication = null) { },
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FolderHeaderIcon(modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = folder.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onRename) {
                        Icon(Icons.Rounded.Edit, "Rename folder", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = { showAddPicker = true }) {
                        Icon(Icons.Rounded.Add, "Add app to folder", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close folder", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (folder.folderItems.isEmpty()) {
                    Text(
                        text = "Folder is empty. Tap + to add built-in tools or installed apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 86.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        modifier = Modifier.height(220.dp),
                    ) {
                        items(folder.folderItems, key = { it }) { itemKey ->
                            val isBuiltIn = itemKey.startsWith("builtin:")
                            val winType = if (isBuiltIn) {
                                runCatching { WindowType.valueOf(itemKey.removePrefix("builtin:")) }.getOrNull()
                            } else null
                            val appInfo = if (!isBuiltIn) installedApps.firstOrNull { it.packageName == itemKey } else null
                            val label = winType?.title ?: appInfo?.label ?: itemKey

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onLaunchItem(itemKey) }
                                    .padding(6.dp),
                            ) {
                                if (winType != null) {
                                    BuiltInAppBadge(winType, sizeDp = 42.dp, iconSizeDp = 24.dp)
                                } else {
                                    RealAppIcon(itemKey, appRepository, label, sizeDp = 42.dp)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(
                                    onClick = { onRemoveItem(itemKey) },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                ) {
                                    Text("Remove", fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPicker) {
        val candidates = WindowType.entries.map { "builtin:${it.name}" to it.title } +
            installedApps.map { it.packageName to it.label }
        AlertDialog(
            onDismissRequest = { showAddPicker = false },
            title = { Text("Add to ${folder.label}") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(1),
                    modifier = Modifier.height(260.dp),
                ) {
                    items(candidates.filterNot { folder.folderItems.contains(it.first) }) { (key, label) ->
                        MenuActionRow(
                            icon = Icons.Rounded.Add,
                            label = label,
                            onClick = {
                                onAddItem(key)
                                showAddPicker = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddPicker = false }) { Text("Done") }
            },
        )
    }
}
