package com.example.appdrawer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commonui.BuiltInAppBadge
import com.example.commonui.RealAppIcon
import com.example.datastore.ShortcutKind
import com.example.launcher.AppRepository
import com.example.launcher.InstalledAppInfo
import com.example.windowmanager.WindowType

private sealed class DrawerEntry(val sortLabel: String, val stableKey: String) {
    data class BuiltIn(val type: WindowType) : DrawerEntry(type.title, "builtin:${type.name}")
    data class AndroidApp(val app: InstalledAppInfo) : DrawerEntry(app.label, app.packageName)
}

@Composable
fun AppDrawerContent(
    searchQuery: String,
    installedApps: List<InstalledAppInfo>,
    pinnedKeys: List<String>,
    hiddenPackages: Set<String>,
    appRepository: AppRepository,
    onLaunchKey: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onToggleHide: (String) -> Unit,
    onAddToDesktop: (String, ShortcutKind, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showHidden by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember {
        listOf(
            "All", "Communication", "Creative Studio", "Media Tools", "File Utilities", "Education", "Automation",
            "Security", "Storage", "Productivity", "Desktop", "Accessibility", "Creative", "Development",
            "Intelligence", "Gaming", "System", "Workspace", "Media", "Tools", "Personalization",
        )
    }

    val filteredEntries = remember(searchQuery, installedApps, hiddenPackages, showHidden, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        val builtIns = WindowType.entries
            .filter {
                selectedCategory == "All" ||
                    it.category.equals(selectedCategory, ignoreCase = true) ||
                    (selectedCategory == "Development" && it.category.equals("Developer", ignoreCase = true))
            }
            .map { DrawerEntry.BuiltIn(it) }
        val realApps = if (selectedCategory == "All") {
            installedApps
                .filter { showHidden || !hiddenPackages.contains(it.packageName) }
                .map { DrawerEntry.AndroidApp(it) }
        } else emptyList()
        (builtIns + realApps)
            .filter { q.isEmpty() || it.sortLabel.lowercase().contains(q) }
            .sortedBy { it.sortLabel.lowercase() }
    }

    val grouped = remember(filteredEntries) {
        filteredEntries.groupBy { entry ->
            val first = entry.sortLabel.firstOrNull()?.uppercaseChar() ?: '#'
            if (first.isLetter()) first.toString() else "#"
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${filteredEntries.size} apps",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (hiddenPackages.isNotEmpty() && selectedCategory == "All") {
                FilterChip(
                    selected = showHidden,
                    onClick = { showHidden = !showHidden },
                    label = {
                        Text(
                            if (showHidden) "Showing hidden" else "Hidden (${hiddenPackages.size})",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (showHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
        }

        if (filteredEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No matching apps found",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                grouped.forEach { (letter, entries) ->
                    item(key = "hdr_$letter") {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 4.dp),
                        )
                    }
                    items(entries, key = { it.stableKey }) { entry ->
                        DrawerAppRow(
                            entry = entry,
                            isPinned = pinnedKeys.contains(entry.stableKey),
                            isHidden = entry is DrawerEntry.AndroidApp && hiddenPackages.contains(entry.app.packageName),
                            appRepository = appRepository,
                            onLaunch = { onLaunchKey(entry.stableKey) },
                            onTogglePin = { onTogglePin(entry.stableKey) },
                            onToggleHide = {
                                if (entry is DrawerEntry.AndroidApp) onToggleHide(entry.app.packageName)
                            },
                            onAddToDesktop = {
                                when (entry) {
                                    is DrawerEntry.BuiltIn -> onAddToDesktop(
                                        entry.type.title,
                                        ShortcutKind.BUILT_IN,
                                        entry.type.name,
                                    )
                                    is DrawerEntry.AndroidApp -> onAddToDesktop(
                                        entry.app.label,
                                        ShortcutKind.ANDROID_APP,
                                        entry.app.packageName,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerAppRow(
    entry: DrawerEntry,
    isPinned: Boolean,
    isHidden: Boolean,
    appRepository: AppRepository,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHide: () -> Unit,
    onAddToDesktop: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onLaunch() }
            .padding(start = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (entry) {
            is DrawerEntry.BuiltIn -> BuiltInAppBadge(entry.type, sizeDp = 34.dp, iconSizeDp = 20.dp)
            is DrawerEntry.AndroidApp -> RealAppIcon(
                packageName = entry.app.packageName,
                appRepository = appRepository,
                label = entry.app.label,
                sizeDp = 34.dp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.sortLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isHidden) 0.55f else 1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry is DrawerEntry.BuiltIn) {
                Text(
                    text = "Built-in launcher app",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (isHidden) {
                Text(
                    text = "Hidden shortcut (still installed)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options for ${entry.sortLabel}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = { Text(if (isPinned) "Unpin from Start" else "Pin to Start") },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                    onClick = {
                        showMenu = false
                        onTogglePin()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Add to Desktop") },
                    leadingIcon = { Icon(Icons.Rounded.AddToHomeScreen, null) },
                    onClick = {
                        showMenu = false
                        onAddToDesktop()
                    },
                )
                if (entry is DrawerEntry.AndroidApp) {
                    DropdownMenuItem(
                        text = { Text(if (isHidden) "Show shortcut" else "Hide shortcut") },
                        leadingIcon = {
                            Icon(if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, null)
                        },
                        onClick = {
                            showMenu = false
                            onToggleHide()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("App info") },
                        leadingIcon = { Icon(Icons.Rounded.Info, null) },
                        onClick = {
                            showMenu = false
                            appRepository.openAppInfo(entry.app.packageName)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Uninstall via Android") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                        onClick = {
                            showMenu = false
                            appRepository.openUninstallPrompt(entry.app.packageName)
                        },
                    )
                }
            }
        }
    }
}
