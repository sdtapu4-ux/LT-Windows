package com.example.videostudio

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.LtPermissionManager
import com.example.core.MediaUtils
import com.example.database.MediaProjectEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID

data class VideoMetadataInfo(
    val name: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val thumbnail: Bitmap?,
)

@Composable
fun VideoStudioApp(
    projects: List<MediaProjectEntity>,
    onSaveProject: (MediaProjectEntity) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var meta by remember { mutableStateOf<VideoMetadataInfo?>(null) }
    var trimStartSec by remember { mutableFloatStateOf(0f) }
    var trimEndSec by remember { mutableFloatStateOf(10f) }
    var muteAudio by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var lastOutput by remember { mutableStateOf<File?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            videoUri = uri
            scope.launch {
                val info = withContext(Dispatchers.IO) { readVideoMeta(context, uri) }
                meta = info
                trimStartSec = 0f
                trimEndSec = (info.durationMs / 1000f).coerceAtLeast(1f)
                onToast("Loaded ${info.name}")
            }
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("LT Video Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Uses native Android MediaExtractor + MediaMuxer for lossless MP4 trim & audio extraction. Codec support varies by device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) {
                    Icon(Icons.Rounded.VideoLibrary, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import Video")
                }
                if (lastOutput != null) {
                    OutlinedButton(onClick = {
                        val mime = if (lastOutput!!.extension == "m4a") "audio/mp4" else "video/mp4"
                        LtPermissionManager.shareFile(context, lastOutput!!, mime, "Share Media")
                    }) {
                        Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share Output")
                    }
                }
            }
        }
        if (videoUri != null && meta != null) {
            val m = meta!!
            val totalSec = (m.durationMs / 1000f).coerceAtLeast(1f)
            item {
                Box(modifier = Modifier.fillMaxWidth().height(190.dp).background(Color.Black, RoundedCornerShape(12.dp))) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setMediaController(MediaController(ctx))
                                setVideoURI(videoUri)
                            }
                        },
                        update = { it.setVideoURI(videoUri) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        m.thumbnail?.let {
                            Image(bitmap = it.asImageBitmap(), contentDescription = "Video thumbnail", modifier = Modifier.size(56.dp))
                            Spacer(Modifier.width(10.dp))
                        }
                        Column {
                            Text(m.name, style = MaterialTheme.typography.titleSmall)
                            Text("${m.width}×${m.height} • ${"%.1f".format(totalSec)}s • ${MediaUtils.formatBytes(m.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Text("Trim Start: ${"%.1f".format(trimStartSec)}s", style = MaterialTheme.typography.labelSmall)
                Slider(trimStartSec, { trimStartSec = it.coerceAtMost(trimEndSec - 0.5f).coerceAtLeast(0f) }, valueRange = 0f..totalSec)
                Text("Trim End: ${"%.1f".format(trimEndSec)}s", style = MaterialTheme.typography.labelSmall)
                Slider(trimEndSec, { trimEndSec = it.coerceAtLeast(trimStartSec + 0.5f).coerceAtMost(totalSec) }, valueRange = 0f..totalSec)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mute audio track on export", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Switch(checked = muteAudio, onCheckedChange = { muteAudio = it })
                }
            }
            item {
                if (isExporting) {
                    LinearProgressIndicator(progress = { exportProgress }, modifier = Modifier.fillMaxWidth())
                    TextButtonSpacerCancel {
                        exportJob?.cancel()
                        isExporting = false
                        onToast("Export cancelled")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            isExporting = true; exportProgress = 0.05f
                            exportJob = scope.launch {
                                val outFile = File(MediaUtils.ltRootDir(context, "VideoStudio"), "LT_Trim_${System.currentTimeMillis()}.mp4")
                                val res = withContext(Dispatchers.IO) {
                                    remuxMedia(context, videoUri!!, outFile, (trimStartSec * 1_000_000).toLong(), (trimEndSec * 1_000_000).toLong(), includeVideo = true, includeAudio = !muteAudio) {
                                        exportProgress = it
                                    }
                                }
                                isExporting = false
                                res.onSuccess {
                                    lastOutput = outFile
                                    onSaveProject(MediaProjectEntity(UUID.randomUUID().toString(), "VIDEO", outFile.name, videoUri.toString(), outFile.absolutePath, "Trimmed ${"%.1f".format(trimStartSec)}s–${"%.1f".format(trimEndSec)}s"))
                                    onToast("Exported ${outFile.name}")
                                }.onFailure { onToast("Export error: ${it.localizedMessage}") }
                            }
                        }) {
                            Icon(Icons.Rounded.ContentCut, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Export Trim")
                        }
                        OutlinedButton(onClick = {
                            isExporting = true; exportProgress = 0.05f
                            exportJob = scope.launch {
                                val outFile = File(MediaUtils.ltRootDir(context, "VideoStudio"), "LT_Audio_${System.currentTimeMillis()}.m4a")
                                val res = withContext(Dispatchers.IO) {
                                    remuxMedia(context, videoUri!!, outFile, (trimStartSec * 1_000_000).toLong(), (trimEndSec * 1_000_000).toLong(), includeVideo = false, includeAudio = true) {
                                        exportProgress = it
                                    }
                                }
                                isExporting = false
                                res.onSuccess {
                                    lastOutput = outFile
                                    onSaveProject(MediaProjectEntity(UUID.randomUUID().toString(), "AUDIO", outFile.name, videoUri.toString(), outFile.absolutePath, "Extracted audio"))
                                    onToast("Extracted ${outFile.name}")
                                }.onFailure { onToast("Audio extract error: ${it.localizedMessage}") }
                            }
                        }) {
                            Icon(Icons.Rounded.AudioFile, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Extract Audio")
                        }
                    }
                }
            }
        }
        val videoProjects = projects.filter { it.studioType == "VIDEO" }
        if (videoProjects.isNotEmpty()) {
            item { Text("Recent Video Projects", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp)) }
            items(videoProjects.take(15), key = { it.id }) { p ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.title, style = MaterialTheme.typography.bodyMedium)
                            Text(p.metaSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val f = File(p.outputPath)
                        if (f.exists()) {
                            IconButton(onClick = { LtPermissionManager.shareFile(context, f, "video/mp4", "Share Video") }) {
                                Icon(Icons.Rounded.Share, "Share", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextButtonSpacerCancel(onCancel: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        OutlinedButton(onClick = onCancel) { Text("Cancel Export") }
    }
}

private fun readVideoMeta(context: Context, uri: Uri): VideoMetadataInfo {
    val name = MediaUtils.queryDisplayName(context, uri)
    val size = MediaUtils.queryFileSize(context, uri)
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val thumb = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        VideoMetadataInfo(name, dur, w, h, size, thumb)
    } catch (_: Throwable) {
        VideoMetadataInfo(name, 0L, 0, 0, size, null)
    } finally {
        runCatching { retriever.release() }
    }
}

private fun remuxMedia(
    context: Context,
    sourceUri: Uri,
    outputFile: File,
    startUs: Long,
    endUs: Long,
    includeVideo: Boolean,
    includeAudio: Boolean,
    onProgress: (Float) -> Unit,
): Result<File> = runCatching {
    val extractor = MediaExtractor()
    val pfd = context.contentResolver.openFileDescriptor(sourceUri, "r") ?: error("Cannot open selected video")
    pfd.use {
        extractor.setDataSource(it.fileDescriptor)
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            val trackMap = mutableMapOf<Int, Int>()
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                val keep = (includeVideo && mime.startsWith("video/")) || (includeAudio && mime.startsWith("audio/"))
                if (keep) {
                    extractor.selectTrack(i)
                    trackMap[i] = muxer.addTrack(fmt)
                }
            }
            if (trackMap.isEmpty()) error("No matching audio/video track found in source file.")
            muxer.start()
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = MediaCodec.BufferInfo()
            val span = (endUs - startUs).coerceAtLeast(1L)
            while (true) {
                val trackIndex = extractor.sampleTrackIndex
                if (trackIndex < 0) break
                val timeUs = extractor.sampleTime
                if (endUs > 0 && timeUs > endUs) break
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val outTrack = trackMap[trackIndex]
                if (outTrack != null) {
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = (timeUs - startUs).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(outTrack, buffer, info)
                    onProgress(((timeUs - startUs).toFloat() / span.toFloat()).coerceIn(0f, 1f))
                }
                extractor.advance()
            }
            muxer.stop()
        } finally {
            runCatching { muxer.release() }
            runCatching { extractor.release() }
        }
    }
    outputFile
}
