package com.example.notificationcenter

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.commonui.AcrylicPanel
import com.example.launcher.AppRepository
import com.example.launcher.LauncherNotification
import com.example.ui.theme.LocalAcrylicColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun NotificationCenterOverlay(
    visible: Boolean,
    animationsEnabled: Boolean,
    notifications: List<LauncherNotification>,
    appRepository: AppRepository,
    onClearNotifications: () -> Unit,
    onOpenCalendarApp: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val acrylic = LocalAcrylicColors.current
    var monthOffset by remember { mutableIntStateOf(0) }

    AnimatedVisibility(
        visible = visible,
        enter = if (animationsEnabled) fadeIn() + slideInHorizontally { it / 2 } else fadeIn(),
        exit = if (animationsEnabled) fadeOut() + slideOutHorizontally { it / 2 } else fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.2f))
                .clickable(interactionSource = null, indication = null) { onDismiss() }
                .padding(12.dp),
            contentAlignment = Alignment.BottomEnd,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .clickable(interactionSource = null, indication = null) { }
                    .testTag("notification_center_panel"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Notifications Card
                AcrylicPanel(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Notifications", style = MaterialTheme.typography.titleSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (notifications.isNotEmpty()) {
                                    TextButton(onClick = onClearNotifications) {
                                        Text("Clear all")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        appRepository.openAndroidSettings(Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = "System notification settings",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        if (notifications.isEmpty()) {
                            Text(
                                text = "No new launcher notifications",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 18.dp),
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.height(148.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(notifications, key = { it.id }) { notif ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = acrylic.cardBackground,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = notif.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = notif.timestampLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = notif.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact Calendar Card
                AcrylicPanel(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val cal = remember(monthOffset) {
                        Calendar.getInstance().apply {
                            set(Calendar.DAY_OF_MONTH, 1)
                            add(Calendar.MONTH, monthOffset)
                        }
                    }
                    val todayCal = remember { Calendar.getInstance() }
                    val monthTitle = remember(cal) {
                        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
                    }
                    val todayDateHeader = remember {
                        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
                    }
                    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - 1

                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = todayDateHeader,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable {
                                onDismiss()
                                onOpenCalendarApp()
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(monthTitle, style = MaterialTheme.typography.titleSmall)
                            Row {
                                IconButton(onClick = { monthOffset -= 1 }) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month")
                                }
                                IconButton(onClick = { monthOffset += 1 }) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month")
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
                        for (row in 0 until (totalCells / 7)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (col in 0 until 7) {
                                    val dayNum = row * 7 + col - firstDayOffset + 1
                                    val isValid = dayNum in 1..daysInMonth
                                    val isToday = isValid &&
                                        cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                                        cal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH) &&
                                        dayNum == todayCal.get(Calendar.DAY_OF_MONTH)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1.15f)
                                            .clip(CircleShape)
                                            .background(if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isValid) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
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
    }
}
