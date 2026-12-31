package com.example.audiostudio

import android.Manifest
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.MediaProjectEntity
import com.example.ui.theme.FluentDanger
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

data class AudioTrackItem(val title: String, val artist: String, val uri: Uri, val durationMs: Int, val file: File? = null)

@Composable
fun AudioStudioApp(
    onSaveProject: (MediaProjectEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("PLAYER") }
    val tracks = remember { mutableStateListOf<AudioTrackItem>() }
    var currentIdx by remember { mutableIntStateOf(-1) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(1) }
    var repeat by remember { mutableStateOf(false) }
    var shuffle by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1.0f) }

    val player = remember { MediaPlayer() }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { player.stop() }
            runCatching { player.release() }
        }
    }

    fun playTrack(index: Int) {
        if (index !in tracks.indices) return
        val item = tracks[index]
        currentIdx = index
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioManager.requestAudioFocus(
                    AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                        .build()
                )
            }
            player.reset()
            player.setDataSource(context, item.uri)
            player.prepare()
            player.isLooping = repeat
            player.playbackParams = player.playbackParams.setSpeed(speed)
            player.start()
            durationMs = player.duration.coerceAtLeast(1)
            isPlaying = true
        }.onFailure { onToast("Playback failed: ${it.localizedMessage}") }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = runCatching { player.currentPosition }.getOrDefault(0)
            if (runCatching { !player.isPlaying }.getOrDefault(false)) {
                if (repeat) {
                    playTrack(currentIdx)
                } else if (tracks.size > 1) {
                    val next = if (shuffle) tracks.indices.random() else (currentIdx + 1) % tracks.size
                    playTrack(next)
                } else isPlaying = false
            }
            delay(300L)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val info = readAudioInfo(context, uri)
            tracks.add(info)
            onToast("Added ${info.title}")
            if (currentIdx == -1) playTrack(tracks.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text("LT Audio Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = tab == "PLAYER", onClick = { tab = "PLAYER" }, label = { Text("Player & Speed") })
            FilterChip(selected = tab == "RECORDER", onClick = { tab = "RECORDER" }, label = { Text("Voice Recorder") })
        }
        Spacer(Modifier.height(8.dp))

        if (tab == "PLAYER") {
            Button(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                Icon(Icons.Rounded.AudioFile, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import Audio")
            }
            Spacer(Modifier.height(8.dp))
            if (currentIdx in tracks.indices) {
                val cur = tracks[currentIdx]
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(cur.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(cur.artist, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                            onValueChange = { runCatching { player.seekTo(it.toInt()) }; positionMs = it.toInt() },
                            valueRange = 0f..durationMs.toFloat(),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = {
                                if (isPlaying) { runCatching { player.pause() }; isPlaying = false }
                                else { runCatching { player.start() }; isPlaying = true }
                            }) { Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause") }
                            IconButton(onClick = { repeat = !repeat; runCatching { player.isLooping = repeat } }) {
                                Icon(Icons.Rounded.Repeat, "Repeat", tint = if (repeat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { shuffle = !shuffle }) {
                                Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${"%.2f".format(speed)}x", style = MaterialTheme.typography.labelSmall)
                        }
                        Text("Playback speed", style = MaterialTheme.typography.labelSmall)
                        Slider(speed, {
                            speed = it
                            runCatching { if (isPlaying) player.playbackParams = player.playbackParams.setSpeed(it) }
                        }, valueRange = 0.5f..2.0f)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tracks.indices.toList()) { i ->
                    val t = tracks[i]
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(t.title, style = MaterialTheme.typography.bodyMedium)
                                Text("${t.artist} • ${t.durationMs / 1000}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { playTrack(i) }) { Icon(Icons.Rounded.PlayArrow, "Play") }
                            t.file?.let { f ->
                                IconButton(onClick = { LtPermissionManager.shareFile(context, f, "audio/mp4", "Share Recording") }) {
                                    Icon(Icons.Rounded.Share, "Share", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            AudioRecorderPane(
                onSaved = { file ->
                    val item = AudioTrackItem(file.name, "Voice Recording", Uri.fromFile(file), 0, file)
                    tracks.add(item)
                    onSaveProject(MediaProjectEntity(UUID.randomUUID().toString(), "AUDIO", file.name, "", file.absolutePath, "Voice recording"))
                    onToast("Saved ${file.name}")
                },
                onToast = onToast,
            )
        }
    }
}

@Composable
private fun AudioRecorderPane(onSaved: (File) -> Unit, onToast: (String) -> Unit) {
    val context = LocalContext.current
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentFile by remember { mutableStateOf<File?>(null) }

    fun stopRec() {
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        isRecording = false
        isPaused = false
        currentFile?.let { if (it.exists() && it.length() > 0) onSaved(it) }
        currentFile = null
        seconds = 0
    }

    fun startRec() {
        val f = File(MediaUtils.ltRootDir(context, "AudioStudio"), "LT_Rec_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        runCatching {
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(f.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            currentFile = f
            isRecording = true
            isPaused = false
            seconds = 0
        }.onFailure {
            runCatching { mr.release() }
            onToast("Recorder error: ${it.localizedMessage}")
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRec() else onToast("Microphone permission required to record audio")
    }

    LaunchedEffect(isRecording, isPaused) {
        while (isRecording && !isPaused) {
            delay(1000L)
            seconds++
        }
    }

    DisposableEffect(Unit) {
        onDispose { if (isRecording) stopRec() }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.Mic, null, tint = if (isRecording) FluentDanger else MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(6.dp))
            Text("%02d:%02d".format(seconds / 60, seconds % 60), style = MaterialTheme.typography.headlineMedium)
            Text(if (isRecording) (if (isPaused) "Recording paused" else "Recording…") else "Ready to record AAC audio", style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isRecording) {
                    Button(onClick = {
                        if (LtPermissionManager.isGranted(context, Manifest.permission.RECORD_AUDIO)) startRec()
                        else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }) { Text("Start Recording") }
                } else {
                    OutlinedButton(onClick = {
                        if (isPaused) { runCatching { recorder?.resume() }; isPaused = false }
                        else { runCatching { recorder?.pause() }; isPaused = true }
                    }) { Text(if (isPaused) "Resume" else "Pause") }
                    Button(onClick = { stopRec() }) {
                        Icon(Icons.Rounded.Stop, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Stop & Save")
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    val recordings = remember(seconds, isRecording) {
        MediaUtils.ltRootDir(context, "AudioStudio").listFiles()?.filter { it.extension == "m4a" }?.sortedByDescending { it.lastModified() }.orEmpty()
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(recordings, key = { it.absolutePath }) { f ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(f.name, style = MaterialTheme.typography.bodySmall)
                        Text(MediaUtils.formatBytes(f.length()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { LtPermissionManager.shareFile(context, f, "audio/mp4", "Share Audio") }) {
                        Icon(Icons.Rounded.Share, "Share", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { f.delete(); onToast("Deleted ${f.name}") }) {
                        Icon(Icons.Rounded.Delete, "Delete", tint = FluentDanger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private fun readAudioInfo(context: Context, uri: Uri): AudioTrackItem {
    val fallback = MediaUtils.queryDisplayName(context, uri)
    val mmr = MediaMetadataRetriever()
    return try {
        mmr.setDataSource(context, uri)
        val title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: fallback
        val artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
        val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull() ?: 0
        AudioTrackItem(title, artist, uri, dur)
    } catch (_: Throwable) {
        AudioTrackItem(fallback, "Local Audio", uri, 0)
    } finally {
        runCatching { mmr.release() }
    }
}
