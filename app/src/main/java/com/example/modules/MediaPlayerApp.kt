package com.example.modules

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

private data class MediaPlaylistItem(
    val uri: Uri,
    val name: String,
    val isVideo: Boolean,
)

private data class SrtCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

@Composable
fun MediaPlayerApp(
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val playlist = remember { mutableStateListOf<MediaPlaylistItem>() }
    var activeIndex by remember { mutableIntStateOf(-1) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var subtitles by remember { mutableStateOf<List<SrtCue>>(emptyList()) }
    var subtitleLabel by remember { mutableStateOf<String?>(null) }

    var audioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    val activeItem = playlist.getOrNull(activeIndex)

    fun releaseAudio() {
        runCatching { audioPlayer?.stop() }
        runCatching { audioPlayer?.release() }
        audioPlayer = null
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseAudio()
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    // Start selected audio item safely
    LaunchedEffect(activeItem) {
        positionMs = 0
        durationMs = 0
        if (activeItem == null) {
            releaseAudio()
            isPlaying = false
            return@LaunchedEffect
        }
        if (!activeItem.isVideo) {
            runCatching { videoViewRef?.stopPlayback() }
            releaseAudio()
            runCatching {
                val mp = MediaPlayer().apply {
                    setDataSource(context, activeItem.uri)
                    setOnPreparedListener {
                        durationMs = it.duration.coerceAtLeast(0)
                        it.start()
                        isPlaying = true
                    }
                    setOnCompletionListener {
                        if (activeIndex + 1 < playlist.size) activeIndex++ else isPlaying = false
                    }
                    prepareAsync()
                }
                audioPlayer = mp
            }.onFailure {
                onToast("Could not play ${activeItem.name}")
                isPlaying = false
            }
        } else {
            releaseAudio()
            isPlaying = true
        }
    }

    // Poll playback position & subtitle cue
    LaunchedEffect(isPlaying, activeItem) {
        while (isPlaying && activeItem != null) {
            if (activeItem.isVideo) {
                videoViewRef?.let { vv ->
                    positionMs = vv.currentPosition.coerceAtLeast(0)
                    if (vv.duration > 0) durationMs = vv.duration
                }
            } else {
                audioPlayer?.let { mp ->
                    runCatching {
                        positionMs = mp.currentPosition.coerceAtLeast(0)
                        if (mp.duration > 0) durationMs = mp.duration
                    }
                }
            }
            delay(350L)
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val mime = context.contentResolver.getType(uri).orEmpty()
            val name = queryDisplayName(context, uri)
            val isVideo = mime.startsWith("video/") || name.lowercase().let {
                it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".webm") || it.endsWith(".3gp")
            }
            playlist.add(MediaPlaylistItem(uri, name, isVideo))
            if (activeIndex == -1) activeIndex = playlist.lastIndex
            onToast("Added $name to playlist")
        }
    }

    val srtPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val parsed = parseSrt(raw)
                subtitles = parsed
                subtitleLabel = queryDisplayName(context, uri)
                onToast("Loaded ${parsed.size} subtitle cues")
            }.onFailure { onToast("Could not read SRT subtitle file") }
        }
    }

    val activeSubtitleText = remember(subtitles, positionMs) {
        subtitles.firstOrNull { positionMs.toLong() in it.startMs..it.endMs }?.text
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp).testTag("media_player_app")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = { mediaPicker.launch(arrayOf("audio/*", "video/*")) }) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Media")
            }
            OutlinedButton(onClick = { srtPicker.launch(arrayOf("text/*", "application/x-subrip", "*/*")) }) {
                Icon(Icons.Rounded.ClosedCaption, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (subtitleLabel != null) "SRT Loaded" else "Load SRT")
            }
        }

        Spacer(Modifier.height(10.dp))

        // Stage (Video surface or Audio visualizer card)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0E1420)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                activeItem == null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Add local audio or video files", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium)
                }
                activeItem.isVideo -> AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setOnPreparedListener { mp ->
                                durationMs = mp.duration.coerceAtLeast(0)
                                start()
                                isPlaying = true
                            }
                            setOnCompletionListener {
                                if (activeIndex + 1 < playlist.size) activeIndex++ else isPlaying = false
                            }
                            setVideoURI(activeItem.uri)
                            videoViewRef = this
                        }
                    },
                    update = { vv ->
                        videoViewRef = vv
                        if (vv.tag != activeItem.uri.toString()) {
                            vv.tag = activeItem.uri.toString()
                            vv.setVideoURI(activeItem.uri)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    Icon(Icons.Rounded.MusicNote, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(46.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = activeItem.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (!activeSubtitleText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp),
                ) {
                    Text(
                        text = activeSubtitleText,
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        // Seek bar & timestamps
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(formatDuration(positionMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
            Slider(
                value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1).toFloat()),
                onValueChange = { next ->
                    val target = next.toInt()
                    positionMs = target
                    if (activeItem?.isVideo == true) videoViewRef?.seekTo(target)
                    else audioPlayer?.seekTo(target)
                },
                valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            Text(formatDuration(durationMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
        }

        // Transport controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { if (activeIndex > 0) activeIndex-- },
                enabled = activeIndex > 0,
            ) { Icon(Icons.Rounded.SkipPrevious, "Previous") }
            FilledIconButton(
                onClick = {
                    if (activeItem == null) return@FilledIconButton
                    if (activeItem.isVideo) {
                        val vv = videoViewRef ?: return@FilledIconButton
                        if (vv.isPlaying) { vv.pause(); isPlaying = false } else { vv.start(); isPlaying = true }
                    } else {
                        val mp = audioPlayer ?: return@FilledIconButton
                        if (mp.isPlaying) { mp.pause(); isPlaying = false } else { mp.start(); isPlaying = true }
                    }
                },
                modifier = Modifier.size(52.dp),
            ) {
                Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (isPlaying) "Pause" else "Play")
            }
            IconButton(
                onClick = { if (activeIndex + 1 < playlist.size) activeIndex++ },
                enabled = activeIndex + 1 < playlist.size,
            ) { Icon(Icons.Rounded.SkipNext, "Next") }
        }

        Spacer(Modifier.height(10.dp))
        Text("Playlist (${playlist.size})", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(playlist) { idx, item ->
                val selected = idx == activeIndex
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { activeIndex = idx },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (item.isVideo) Icons.Rounded.Videocam else Icons.Rounded.MusicNote, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(item.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            playlist.removeAt(idx)
                            if (activeIndex == idx) activeIndex = if (playlist.isEmpty()) -1 else 0
                            else if (activeIndex > idx) activeIndex--
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull() ?: uri.lastPathSegment ?: "Media File"

private fun formatDuration(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(totalSec / 60, totalSec % 60)
}

private fun parseSrt(raw: String): List<SrtCue> {
    val cues = mutableListOf<SrtCue>()
    val blocks = raw.replace("\r\n", "\n").split("\n\n")
    val timeRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")
    for (block in blocks) {
        val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val timeIdx = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
        if (timeIdx == -1) continue
        val m = timeRegex.find(lines[timeIdx]) ?: continue
        fun toMs(h: Int, mn: Int, s: Int, ms: Int): Long = (h * 3600L + mn * 60L + s) * 1000L + ms
        val start = toMs(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt(), m.groupValues[4].toInt())
        val end = toMs(m.groupValues[5].toInt(), m.groupValues[6].toInt(), m.groupValues[7].toInt(), m.groupValues[8].toInt())
        val text = lines.drop(timeIdx + 1).joinToString("\n")
        if (text.isNotEmpty()) cues.add(SrtCue(start, end, text))
    }
    return cues
}
