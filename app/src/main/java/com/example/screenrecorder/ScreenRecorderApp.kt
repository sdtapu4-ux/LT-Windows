package com.example.screenrecorder

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.ui.theme.FluentDanger
import kotlinx.coroutines.delay

@Composable
fun ScreenRecorderApp(onToast: (String) -> Unit) {
    val context = LocalContext.current
    val state by ScreenRecordService.state.collectAsStateWithLifecycle()
    var resolutionPreset by remember { mutableStateOf("720p") }
    var fpsPreset by remember { mutableIntStateOf(30) }
    var recordMic by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val projLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && res.data != null) {
            val (w, h) = when (resolutionPreset) {
                "480p" -> 480 to 854
                "1080p" -> 1080 to 1920
                else -> 720 to 1280
            }
            val startIntent = Intent(context, ScreenRecordService::class.java).apply {
                action = ScreenRecordService.ACTION_START
                putExtra(ScreenRecordService.EXTRA_RESULT_CODE, res.resultCode)
                putExtra(ScreenRecordService.EXTRA_DATA, res.data)
                putExtra(ScreenRecordService.EXTRA_WIDTH, w)
                putExtra(ScreenRecordService.EXTRA_HEIGHT, h)
                putExtra(ScreenRecordService.EXTRA_FPS, fpsPreset)
                putExtra(ScreenRecordService.EXTRA_MIC, recordMic && LtPermissionManager.isGranted(context, Manifest.permission.RECORD_AUDIO))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ContextCompat.startForegroundService(context, startIntent)
            else context.startService(startIntent)
            onToast("Screen recording started (persistent notification visible)")
        } else {
            onToast("Screen capture consent cancelled")
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        recordMic = ok
        if (!ok) onToast("Microphone denied — recording video only")
    }

    LaunchedEffect(state.isRecording, state.startedAtMillis) {
        if (!state.isRecording) {
            elapsedSec = 0
            refreshTick++
            return@LaunchedEffect
        }
        while (state.isRecording) {
            elapsedSec = ((System.currentTimeMillis() - state.startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
            delay(1000L)
        }
    }

    val recordings = remember(refreshTick, state.lastOutputPath) {
        MediaUtils.ltRootDir(context, "ScreenRecords")
            .listFiles()
            ?.filter { it.extension == "mp4" }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("LT Screen Recorder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "Requires fresh MediaProjection consent every session and shows a persistent notification while active. Never records protected screens.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (state.isRecording) "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60) else "00:00",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(state.statusText, style = MaterialTheme.typography.labelSmall, color = if (state.isRecording) FluentDanger else MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                if (!state.isRecording) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("480p", "720p", "1080p").forEach { res ->
                            FilterChip(selected = resolutionPreset == res, onClick = { resolutionPreset = res }, label = { Text(res) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(24, 30, 60).forEach { fps ->
                            FilterChip(selected = fpsPreset == fps, onClick = { fpsPreset = fps }, label = { Text("${fps} FPS") })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Include Microphone Audio", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Switch(checked = recordMic, onCheckedChange = { want ->
                            if (want && !LtPermissionManager.isGranted(context, Manifest.permission.RECORD_AUDIO)) {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else recordMic = want
                        })
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                        projLauncher.launch(mpm.createScreenCaptureIntent())
                    }) {
                        Icon(Icons.Rounded.FiberManualRecord, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Request Consent & Record")
                    }
                } else {
                    Button(onClick = {
                        context.startService(Intent(context, ScreenRecordService::class.java).apply { action = ScreenRecordService.ACTION_STOP })
                    }) {
                        Icon(Icons.Rounded.Stop, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Stop Recording")
                    }
                }
            }
        }

        Text("Saved Recordings (${recordings.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(recordings, key = { it.absolutePath }) { f ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.bodySmall)
                            Text(MediaUtils.formatBytes(f.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { LtPermissionManager.shareFile(context, f, "video/mp4", "Share Screen Recording") }) {
                            Icon(Icons.Rounded.Share, "Share", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { f.delete(); refreshTick++; onToast("Deleted ${f.name}") }) {
                            Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
