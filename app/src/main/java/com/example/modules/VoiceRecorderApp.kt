package com.example.modules

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VoiceRecorderApp(
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val recDir = remember(context) { LtWorkspaceFiles.recordingsDir(context) }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    val waveBars = remember { mutableStateListOf<Float>().apply { repeat(28) { add(0.08f) } } }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeFile by remember { mutableStateOf<File?>(null) }

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }

    var renameTarget by remember { mutableStateOf<File?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<File?>(null) }

    val recordings = remember(tick) {
        recDir.listFiles()?.filter { it.isFile && it.extension.lowercase() in listOf("m4a", "mp4", "3gp") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playingPath = null
    }

    fun stopRecording() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        isRecording = false
        activeFile?.let { f ->
            if (f.exists() && f.length() > 0L) onToast("Saved ${f.name}")
        }
        activeFile = null
        tick++
    }

    fun startRecording() {
        stopPlayback()
        runCatching {
            val file = File(recDir, "recording_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context)
            else @Suppress("DEPRECATION") MediaRecorder()
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = r
            activeFile = file
            elapsedSec = 0
            isRecording = true
        }.onFailure {
            onToast("Microphone unavailable: ${it.localizedMessage ?: "error"}")
            stopRecording()
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasAudioPerm = granted
        if (granted) startRecording()
        else onToast("Microphone permission is required to record audio.")
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) stopRecording()
            stopPlayback()
        }
    }

    LaunchedEffect(isRecording) {
        var msCounter = 0
        while (isRecording) {
            delay(150L)
            msCounter += 150
            if (msCounter >= 1000) {
                elapsedSec++
                msCounter -= 1000
            }
            val amp = runCatching { (recorder?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f).coerceIn(0.06f, 1f)
            waveBars.removeAt(0)
            waveBars.add(amp)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp).testTag("voice_recorder_app")) {
        // Recorder panel
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60),
                    fontSize = 30.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    waveBars.forEach { level ->
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height((level * 48f).coerceAtLeast(5f).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isRecording) FluentDanger else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (isRecording) stopRecording()
                        else if (hasAudioPerm) startRecording()
                        else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) FluentDanger else MaterialTheme.colorScheme.primary),
                ) {
                    Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isRecording) "Stop Recording" else "Start Recording")
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Saved Recordings (${recordings.size})", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        if (recordings.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No recordings yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(recordings, key = { it.absolutePath }) { file ->
                    val isThisPlaying = playingPath == file.absolutePath
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, if (isThisPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                if (isThisPlaying) {
                                    stopPlayback()
                                } else {
                                    stopPlayback()
                                    runCatching {
                                        player = MediaPlayer().apply {
                                            setDataSource(file.absolutePath)
                                            setOnCompletionListener { stopPlayback() }
                                            prepare()
                                            start()
                                        }
                                        playingPath = file.absolutePath
                                    }.onFailure { onToast("Playback failed") }
                                }
                            }) {
                                Icon(if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause")
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(LtWorkspaceFiles.formatBytes(file.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { renameTarget = file; renameText = file.nameWithoutExtension }) {
                                Icon(Icons.Rounded.Edit, "Rename", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { LtWorkspaceFiles.shareFile(context, file, onToast) }) {
                                Icon(Icons.Rounded.Share, "Share", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteTarget = file }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    val rt = renameTarget
    if (rt != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Recording") },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    val safe = renameText.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
                    if (safe.isNotEmpty()) {
                        val dest = File(rt.parentFile, "$safe.${rt.extension}")
                        if (rt.renameTo(dest)) { onToast("Renamed to ${dest.name}"); tick++ }
                        else onToast("Rename failed")
                    }
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } },
        )
    }

    val dt = deleteTarget
    if (dt != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Recording?") },
            text = { Text("Move \"${dt.name}\" to LT Recycle Bin?") },
            confirmButton = {
                Button(onClick = {
                    if (playingPath == dt.absolutePath) stopPlayback()
                    RecycleBinStore.moveToBin(context, dt)
                    onToast("Moved ${dt.name} to Recycle Bin")
                    tick++
                    deleteTarget = null
                }) { Text("Move to Bin") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }
}
