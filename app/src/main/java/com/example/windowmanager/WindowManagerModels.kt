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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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

enum class WindowType(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val startMaximizedOnCompact: Boolean = true,
) {
    BROWSER("LT Browser", Icons.Rounded.Public, FluentBlueDarkPrimary),
    FILE_EXPLORER("File Explorer", Icons.Rounded.Folder, FluentAmber),
    SETTINGS("Settings", Icons.Rounded.Settings, FluentBlueDarkPrimary),
    CALCULATOR("Calculator", Icons.Rounded.Calculate, FluentTeal, startMaximizedOnCompact = false),
    NOTEPAD("Notepad", Icons.Rounded.Description, FluentPurple),
    CLOCK("Clock", Icons.Rounded.Schedule, FluentBlueDarkPrimary, startMaximizedOnCompact = false),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth, FluentCoral),
    IMAGE_VIEWER("Image Viewer", Icons.Rounded.Image, FluentSuccess),
    SYSTEM_INFO("System Information", Icons.Rounded.Computer, FluentTeal),
}

data class DesktopWindow(
    val id: String,
    val type: WindowType,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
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
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    onDragEnd: (Float, Float) -> Unit,
    content: @Composable () -> Unit,
) {
    val acrylic = LocalAcrylicColors.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(window.zOrder.toFloat()),
    ) {
        val parentWidthDp = maxWidth.value
        val parentHeightDp = maxHeight.value
        val isCompactWidth = parentWidthDp < 560f
        val effectiveWidthDp = if (window.isMaximized) {
            parentWidthDp
        } else if (isCompactWidth) {
            (parentWidthDp - 20f).coerceAtLeast(260f)
        } else {
            (parentWidthDp * 0.68f).coerceIn(360f, 760f)
        }
        val effectiveHeightDp = if (window.isMaximized) {
            parentHeightDp
        } else {
            (parentHeightDp * if (window.type == WindowType.CALCULATOR) 0.72f else 0.80f)
                .coerceIn(320f, 680f)
        }

        var dragOffsetX by remember(window.id, window.offsetXDp, window.isMaximized) {
            mutableFloatStateOf(
                if (window.isMaximized) 0f
                else window.offsetXDp.coerceIn(0f, (parentWidthDp - effectiveWidthDp).coerceAtLeast(0f))
            )
        }
        var dragOffsetY by remember(window.id, window.offsetYDp, window.isMaximized) {
            mutableFloatStateOf(
                if (window.isMaximized) 0f
                else window.offsetYDp.coerceIn(0f, (parentHeightDp - effectiveHeightDp).coerceAtLeast(0f))
            )
        }

        val shape = if (window.isMaximized) RoundedCornerShape(0.dp) else RoundedCornerShape(14.dp)
        val borderColor = if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else acrylic.panelBorder

        AnimatedVisibility(
            visible = !window.isMinimized,
            enter = if (animationsEnabled) {
                fadeIn() + scaleIn(initialScale = 0.92f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            } else fadeIn(),
            exit = if (animationsEnabled) {
                fadeOut() + scaleOut(targetScale = 0.90f)
            } else fadeOut(),
        ) {
            Surface(
                modifier = Modifier
                    .offset {
                        if (window.isMaximized) IntOffset.Zero
                        else with(density) {
                            IntOffset(dragOffsetX.dp.toPx().roundToInt(), dragOffsetY.dp.toPx().roundToInt())
                        }
                    }
                    .width(effectiveWidthDp.dp)
                    .height(effectiveHeightDp.dp)
                    .then(
                        if (!window.isMaximized) Modifier.shadow(
                            elevation = if (isFocused) 20.dp else 8.dp,
                            shape = shape,
                            clip = false,
                        ) else Modifier
                    )
                    .clickable(interactionSource = null, indication = null) { onFocus() }
                    .testTag("window_${window.type.name.lowercase()}"),
                shape = shape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (acrylic.isDark) 0.96f else 0.98f),
                border = if (window.isMaximized) null else BorderStroke(1.dp, borderColor),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Draggable Windows 11-style Title Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(acrylic.titleBarBackground)
                            .pointerInput(window.id, window.isMaximized, parentWidthDp, parentHeightDp) {
                                if (!window.isMaximized) {
                                    detectDragGestures(
                                        onDragStart = { onFocus() },
                                        onDragEnd = { onDragEnd(dragOffsetX, dragOffsetY) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val dxDp = dragAmount.x / density.density
                                            val dyDp = dragAmount.y / density.density
                                            dragOffsetX = (dragOffsetX + dxDp)
                                                .coerceIn(0f, (parentWidthDp - effectiveWidthDp).coerceAtLeast(0f))
                                            dragOffsetY = (dragOffsetY + dyDp)
                                                .coerceIn(0f, (parentHeightDp - 56f).coerceAtLeast(0f))
                                        },
                                    )
                                }
                            }
                            .padding(start = 12.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BuiltInAppBadge(
                            type = window.type,
                            sizeDp = 24.dp,
                            iconSizeDp = 15.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = window.type.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        // Window Control Buttons (strict 48dp touch targets)
                        IconButton(
                            onClick = onMinimize,
                            modifier = Modifier.testTag("window_minimize_${window.type.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Minimize ${window.type.title}",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = onToggleMaximize,
                            modifier = Modifier.testTag("window_maximize_${window.type.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = if (window.isMaximized) Icons.Outlined.CloseFullscreen else Icons.Outlined.CropSquare,
                                contentDescription = if (window.isMaximized) "Restore ${window.type.title}" else "Maximize ${window.type.title}",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("window_close_${window.type.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close ${window.type.title}",
                                tint = FluentDanger,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Box(modifier = Modifier.fillMaxSize()) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun TaskViewOverlay(
    windows: List<DesktopWindow>,
    onSelectWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onOpenDesktop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val acrylic = LocalAcrylicColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(interactionSource = null, indication = null) { onDismiss() }
            .padding(horizontal = 20.dp, vertical = 28.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Task View",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = if (windows.isEmpty()) "No built-in windows open" else "${windows.size} active launcher window(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                Surface(
                    onClick = onOpenDesktop,
                    shape = RoundedCornerShape(10.dp),
                    color = acrylic.panelBackground,
                    border = BorderStroke(1.dp, acrylic.panelBorder),
                    modifier = Modifier.testTag("taskview_show_desktop"),
                ) {
                    Text(
                        text = "Show Desktop",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            if (windows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = acrylic.panelBackground,
                        border = BorderStroke(1.dp, acrylic.panelBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Computer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Your workspace is clear",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Open File Explorer, Notepad, or Settings to multitask inside the launcher.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(windows, key = { it.id }) { win ->
                        Surface(
                            onClick = { onSelectWindow(win.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = acrylic.panelBackground,
                            border = BorderStroke(1.dp, acrylic.panelBorder),
                            modifier = Modifier.testTag("taskview_card_${win.type.name.lowercase()}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BuiltInAppBadge(win.type, sizeDp = 28.dp, iconSizeDp = 16.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = win.type.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onCloseWindow(win.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close ${win.type.title}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(win.type.accent.copy(alpha = 0.14f)),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(FluentMinimize))
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(FluentMaximize))
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(FluentDanger))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (win.isMinimized) "Minimized" else if (win.isMaximized) "Maximized" else "Windowed",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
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
