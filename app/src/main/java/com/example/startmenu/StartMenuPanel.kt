package com.example.startmenu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.appdrawer.AppDrawerContent
import com.example.commonui.AcrylicPanel
import com.example.commonui.BuiltInAppBadge
import com.example.commonui.RealAppIcon
import com.example.datastore.LauncherSettings
import com.example.datastore.ShortcutKind
import com.example.datastore.StartMenuLayout
import com.example.launcher.AppRepository
import com.example.launcher.InstalledAppInfo
import com.example.ui.theme.LocalAcrylicColors
import com.example.windowmanager.WindowType

@Composable
fun StartMenuOverlay(
    visible: Boolean,
    showAllApps: Boolean,
    searchQuery: String,
    settings: LauncherSettings,
    installedApps: List<InstalledAppInfo>,
    appRepository: AppRepository,
    onDismiss: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleAllApps: (Boolean) -> Unit,
    onLaunchKey: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleHideApp: (String) -> Unit,
    onAddToDesktop: (String, ShortcutKind, String) -> Unit,
    onRestartLauncher: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    var showPowerMenu by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = if (settings.animationsEnabled) {
            fadeIn() + slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
        } else fadeIn(),
        exit = if (settings.animationsEnabled) {
            fadeOut() + slideOutVertically(targetOffsetY = { it / 6 })
        } else fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
                .clickable(interactionSource = null, indication = null) { onDismiss() }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AcrylicPanel(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .height(540.dp)
                    .clickable(interactionSource = null, indication = null) { }
                    .testTag("start_menu_panel"),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Search bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            onSearchQueryChange(it)
                            if (it.isNotBlank() && !showAllApps) {
                                onToggleAllApps(true)
                            }
                        },
                        placeholder = { Text("Type here to search apps") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = acrylic.cardBackground,
                            unfocusedContainerColor = acrylic.cardBackground,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("start_menu_search_input"),
                    )

                    if (showAllApps) {
                        // All Apps header + Drawer content
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "All apps",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                onClick = { onToggleAllApps(false) },
                                shape = RoundedCornerShape(8.dp),
                                color = acrylic.cardBackground,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.testTag("start_menu_back_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Back", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        AppDrawerContent(
                            searchQuery = searchQuery,
                            installedApps = installedApps,
                            pinnedKeys = settings.pinnedApps,
                            hiddenPackages = settings.hiddenApps,
                            appRepository = appRepository,
                            onLaunchKey = onLaunchKey,
                            onTogglePin = onTogglePin,
                            onToggleHide = onToggleHideApp,
                            onAddToDesktop = onAddToDesktop,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        // Pinned Section
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Pinned",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                onClick = { onToggleAllApps(true) },
                                shape = RoundedCornerShape(8.dp),
                                color = acrylic.cardBackground,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.testTag("start_menu_all_apps_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("All apps", style = MaterialTheme.typography.labelMedium)
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        val pinsWeight = when (settings.startMenuLayout) {
                            StartMenuLayout.MORE_PINS -> 1.5f
                            StartMenuLayout.MORE_RECOMMENDATIONS -> 0.8f
                            StartMenuLayout.DEFAULT -> 1.2f
                        }
                        val recWeight = when (settings.startMenuLayout) {
                            StartMenuLayout.MORE_PINS -> 0.55f
                            StartMenuLayout.MORE_RECOMMENDATIONS -> 1.2f
                            StartMenuLayout.DEFAULT -> 0.8f
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(pinsWeight),
                        ) {
                            items(settings.pinnedApps, key = { it }) { key ->
                                StartGridTile(
                                    itemKey = key,
                                    installedApps = installedApps,
                                    appRepository = appRepository,
                                    onClick = { onLaunchKey(key) },
                                    onUnpin = { onTogglePin(key) },
                                )
                            }
                        }

                        // Recommended Section
                        Column(
                            modifier = Modifier
                                .weight(recWeight)
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Recommended",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(6.dp))
                            val recItems = settings.recentActions.ifEmpty {
                                listOf("builtin:FILE_EXPLORER", "builtin:NOTEPAD", "builtin:SETTINGS", "builtin:SYSTEM_INFO")
                            }.take(4)

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(recItems, key = { "rec_$it" }) { key ->
                                    val winType = if (key.startsWith("builtin:")) {
                                        runCatching { WindowType.valueOf(key.removePrefix("builtin:")) }.getOrNull()
                                    } else null
                                    val appInfo = if (winType == null) installedApps.firstOrNull { it.packageName == key } else null
                                    val label = winType?.title ?: appInfo?.label ?: key

                                    Surface(
                                        onClick = { onLaunchKey(key) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.Transparent,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .padding(horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (winType != null) {
                                                BuiltInAppBadge(winType, sizeDp = 30.dp, iconSizeDp = 17.dp)
                                            } else {
                                                RealAppIcon(key, appRepository, label, sizeDp = 30.dp)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = if (settings.recentActions.contains(key)) "Recently used" else "Quick launch",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom User Profile & Power Footer
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .background(acrylic.taskbarBackground.copy(alpha = 0.65f))
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLaunchKey("builtin:SETTINGS") }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "User profile",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "LT Tapu Sutradhar",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Local profile",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showPowerMenu = true },
                                modifier = Modifier.testTag("start_menu_power_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = "Power options",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            DropdownMenu(
                                expanded = showPowerMenu,
                                onDismissRequest = { showPowerMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Restart Launcher UI") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                    onClick = {
                                        showPowerMenu = false
                                        onRestartLauncher()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Default Home Settings") },
                                    leadingIcon = { Icon(Icons.Rounded.Home, null) },
                                    onClick = {
                                        showPowerMenu = false
                                        onOpenDefaultHomeSettings()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Android Settings") },
                                    leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                                    onClick = {
                                        showPowerMenu = false
                                        onOpenAndroidSettings()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Close Start Menu") },
                                    leadingIcon = { Icon(Icons.Rounded.Close, null) },
                                    onClick = {
                                        showPowerMenu = false
                                        onDismiss()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StartGridTile(
    itemKey: String,
    installedApps: List<InstalledAppInfo>,
    appRepository: AppRepository,
    onClick: () -> Unit,
    onUnpin: () -> Unit,
) {
    val isBuiltIn = itemKey.startsWith("builtin:")
    val winType = if (isBuiltIn) {
        runCatching { WindowType.valueOf(itemKey.removePrefix("builtin:")) }.getOrNull()
    } else null
    val appInfo = if (!isBuiltIn) installedApps.firstOrNull { it.packageName == itemKey } else null
    val label = winType?.title ?: appInfo?.label ?: itemKey
    var showMenu by remember { mutableStateOf(false) }

    Box(contentAlignment = Alignment.Center) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (winType != null) {
                    BuiltInAppBadge(winType, sizeDp = 38.dp, iconSizeDp = 22.dp)
                } else {
                    RealAppIcon(itemKey, appRepository, label, sizeDp = 38.dp)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text("Unpin") },
                onClick = {
                    showMenu = false
                    onUnpin()
                },
            )
        }
    }
}
