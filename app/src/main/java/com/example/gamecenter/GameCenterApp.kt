package com.example.gamecenter

import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.commonui.RealAppIcon
import com.example.commonui.SettingsSectionCard
import com.example.database.GameFavoriteEntity
import com.example.launcher.AppRepository
import com.example.launcher.InstalledAppInfo
import com.example.ui.theme.FluentAmber

@Composable
fun GameCenterApp(
    installedApps: List<InstalledAppInfo>,
    gameFavorites: List<GameFavoriteEntity>,
    appRepository: AppRepository,
    onUpsertGame: (GameFavoriteEntity) -> Unit,
    onLaunchApp: (String) -> Unit,
    onSwitchGamingWorkspace: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    val detectedGamePkgs = remember(installedApps) {
        val pm = context.packageManager
        installedApps.filter { app ->
            runCatching {
                val ai = pm.getApplicationInfo(app.packageName, 0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ai.category == ApplicationInfo.CATEGORY_GAME
                else false
            }.getOrDefault(false)
        }.map { it.packageName }.toSet()
    }

    val favMap = remember(gameFavorites) { gameFavorites.associateBy { it.packageName } }
    val library = remember(installedApps, detectedGamePkgs, favMap) {
        installedApps.filter { it.packageName in detectedGamePkgs || it.packageName in favMap }
            .map { app ->
                favMap[app.packageName] ?: GameFavoriteEntity(
                    packageName = app.packageName,
                    label = app.label,
                    category = "Game",
                )
            }
    }

    val filtered = remember(library, query, filter) {
        val q = query.trim().lowercase()
        library.filter { g ->
            val qOk = q.isEmpty() || g.label.lowercase().contains(q)
            val fOk = when (filter) {
                "Favorites" -> g.isFavorite
                "Recent" -> g.lastPlayedMillis > 0L
                "All" -> true
                else -> g.category.equals(filter, ignoreCase = true)
            }
            qOk && fOk
        }.sortedWith(compareByDescending<GameFavoriteEntity> { it.isFavorite }.thenByDescending { it.lastPlayedMillis })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("game_center_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SettingsSectionCard(title = "LT Game Center") {
                Text(
                    "Detected ${detectedGamePkgs.size} installed Android game(s). Add any installed app to your library manually. Does not claim artificial CPU/GPU boosting or force-stop other apps.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onSwitchGamingWorkspace, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.SportsEsports, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text("Gaming Workspace")
                    }
                    OutlinedButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp)); Text("Add App")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search your game library...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Favorites", "Recent", "Action", "Puzzle", "Sports").forEach { c ->
                    FilterChip(selected = filter == c, onClick = { filter = c }, label = { Text(c) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    "No games match this filter. Tap \"Add App\" to pin installed games here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(filtered, key = { it.packageName }) { game ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        RealAppIcon(game.packageName, appRepository, game.label, sizeDp = 42.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(game.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${game.category} • Played ${game.playCount}×", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            onUpsertGame(game.copy(isFavorite = !game.isFavorite))
                        }) {
                            Icon(if (game.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorite game", tint = FluentAmber)
                        }
                        IconButton(onClick = { appRepository.openAppInfo(game.packageName) }) {
                            Icon(Icons.Rounded.Info, "Game info", modifier = Modifier.size(18.dp))
                        }
                        Button(onClick = {
                            onUpsertGame(game.copy(lastPlayedMillis = System.currentTimeMillis(), playCount = game.playCount + 1))
                            onLaunchApp(game.packageName)
                        }) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Text("Play")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val candidates = installedApps.filterNot { it.packageName in favMap || it.packageName in detectedGamePkgs }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Installed App to Library") },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(candidates, key = { it.packageName }) { app ->
                        Surface(
                            onClick = {
                                onUpsertGame(GameFavoriteEntity(app.packageName, app.label, "Action", isFavorite = false))
                                showAddDialog = false
                                onToast("Added ${app.label} to Game Center")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                RealAppIcon(app.packageName, appRepository, app.label, sizeDp = 30.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(app.label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddDialog = false }) { Text("Close") } },
        )
    }
}
