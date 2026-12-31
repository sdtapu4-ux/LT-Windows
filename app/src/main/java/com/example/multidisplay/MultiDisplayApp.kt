package com.example.multidisplay

import android.app.Presentation
import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DisplayEntry(
    val displayId: Int,
    val name: String,
    val widthPx: Int,
    val heightPx: Int,
    val refreshRate: Float,
    val isPrimary: Boolean,
    val supportsPresentation: Boolean,
)

private class LtExternalPresentation(
    context: Context,
    display: Display,
    private val profileName: String,
    private val statusLine: String,
) : Presentation(context, display) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(AndroidColor.rgb(12, 24, 46))
            setPadding(64, 64, 64, 64)
        }
        val clock = TextView(context).apply {
            text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            textSize = 54f
            setTextColor(AndroidColor.WHITE)
            gravity = Gravity.CENTER
        }
        val date = TextView(context).apply {
            text = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
            textSize = 20f
            setTextColor(AndroidColor.argb(220, 200, 225, 255))
            gravity = Gravity.CENTER
        }
        val badge = TextView(context).apply {
            text = "LT Windows 11 Launcher • Extended Presentation\n$profileName\n$statusLine"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(AndroidColor.rgb(100, 200, 255))
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 0)
        }
        root.addView(clock)
        root.addView(date)
        root.addView(badge)
        setContentView(root)
    }
}

@Composable
fun MultiDisplayApp(
    activeProfileName: String,
    statusSummary: String,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val displayManager = remember(context) { context.getSystemService(DisplayManager::class.java) }
    var tick by remember { mutableIntStateOf(0) }
    var activePresentation by remember { mutableStateOf<LtExternalPresentation?>(null) }
    var activeDisplayId by remember { mutableStateOf<Int?>(null) }

    DisposableEffect(displayManager) {
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) { tick++ }
            override fun onDisplayRemoved(displayId: Int) {
                if (activeDisplayId == displayId) {
                    runCatching { activePresentation?.dismiss() }
                    activePresentation = null
                    activeDisplayId = null
                    onToast("External display disconnected")
                }
                tick++
            }
            override fun onDisplayChanged(displayId: Int) { tick++ }
        }
        displayManager?.registerDisplayListener(listener, null)
        onDispose {
            displayManager?.unregisterDisplayListener(listener)
            runCatching { activePresentation?.dismiss() }
            activePresentation = null
        }
    }

    val displays = remember(displayManager, tick) {
        val presentationIds = displayManager?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)?.map { it.displayId }?.toSet().orEmpty()
        displayManager?.displays.orEmpty().map { d ->
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics().also { d.getRealMetrics(it) }
            DisplayEntry(
                displayId = d.displayId,
                name = d.name.ifBlank { "Display ${d.displayId}" },
                widthPx = dm.widthPixels,
                heightPx = dm.heightPixels,
                refreshRate = d.refreshRate,
                isPrimary = d.displayId == Display.DEFAULT_DISPLAY,
                supportsPresentation = d.displayId in presentationIds && d.displayId != Display.DEFAULT_DISPLAY,
            )
        }
    }

    val externalCount = displays.count { !it.isPrimary }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("multi_display_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Connected Displays (${displays.size})") {
                Text(
                    if (externalCount > 0) {
                        "External display detected. You can launch an independent LT Windows 11 Presentation surface on supported secondary screens."
                    } else {
                        "No external display connected right now. Connect a USB-C HDMI monitor, wireless cast display, or foldable secondary screen. Devices that only support mirroring cannot run separate Presentation windows."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(displays, key = { it.displayId }) { entry ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, if (activeDisplayId == entry.displayId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (entry.supportsPresentation) Icons.Rounded.CastConnected else Icons.Rounded.Monitor,
                            null,
                            tint = if (entry.isPrimary) MaterialTheme.colorScheme.primary else FluentSuccess,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${entry.name}${if (entry.isPrimary) " (Primary)" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "ID #${entry.displayId} • ${entry.widthPx}×${entry.heightPx} • ${"%.0f".format(entry.refreshRate)} Hz",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (!entry.isPrimary) {
                        if (entry.supportsPresentation) {
                            val isRunningHere = activeDisplayId == entry.displayId
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (isRunningHere) {
                                    OutlinedButton(onClick = {
                                        runCatching { activePresentation?.dismiss() }
                                        activePresentation = null
                                        activeDisplayId = null
                                        onToast("Closed external presentation")
                                    }) {
                                        Icon(Icons.Rounded.StopCircle, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Stop Presentation")
                                    }
                                } else {
                                    Button(onClick = {
                                        val target = displayManager?.getDisplay(entry.displayId)
                                        if (target != null) {
                                            runCatching {
                                                activePresentation?.dismiss()
                                                val p = LtExternalPresentation(context, target, activeProfileName, statusSummary)
                                                p.show()
                                                activePresentation = p
                                                activeDisplayId = entry.displayId
                                                onToast("Launched presentation on ${entry.name}")
                                            }.onFailure {
                                                onToast("Could not open presentation on this display")
                                            }
                                        }
                                    }) {
                                        Text("Launch External Presentation")
                                    }
                                }
                            }
                        } else {
                            Text(
                                "Mirror-only display detected (no Presentation category).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}
