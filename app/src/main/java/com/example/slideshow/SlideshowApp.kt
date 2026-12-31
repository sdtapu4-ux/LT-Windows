package com.example.slideshow

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NavigateBefore
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard
import com.example.datastore.WallpaperScaleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun listSlideshowImageUris(context: Context, treeUriString: String?): List<Uri> {
    if (treeUriString.isNullOrBlank()) return emptyList()
    return runCatching {
        val treeUri = Uri.parse(treeUriString)
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val out = mutableListOf<Uri>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                val mime = cursor.getString(1).orEmpty()
                if (mime.startsWith("image/")) {
                    out.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, id))
                }
            }
        }
        out
    }.getOrDefault(emptyList())
}

@Composable
fun SlideshowApp(
    folderUri: String?,
    enabled: Boolean,
    intervalMinutes: Int,
    randomOrder: Boolean,
    currentIndex: Int,
    scaleMode: WallpaperScaleMode,
    onSetFolderUri: (String?) -> Unit,
    onSetConfig: (enabled: Boolean, intervalMinutes: Int, randomOrder: Boolean) -> Unit,
    onSetScaleMode: (WallpaperScaleMode) -> Unit,
    onApplyImageUri: (Uri) -> Unit,
    onSetCurrentIndex: (Int) -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    var images by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onSetFolderUri(uri.toString())
            onSetCurrentIndex(0)
            onToast("Slideshow folder selected")
        }
    }

    LaunchedEffect(folderUri) {
        images = withContext(Dispatchers.IO) { listSlideshowImageUris(context, folderUri) }
    }

    val safeIndex = if (images.isNotEmpty()) currentIndex.coerceIn(0, images.lastIndex) else 0
    val activeUri = images.getOrNull(safeIndex)

    LaunchedEffect(activeUri) {
        previewBitmap = if (activeUri != null) {
            withContext(Dispatchers.IO) { decodeDownscaledThumbnail(context, activeUri, 640) }
        } else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("slideshow_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Desktop Wallpaper Slideshow") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { folderPicker.launch(null) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (folderUri == null) "Select Image Folder" else "Change Folder")
                    }
                    if (folderUri != null) {
                        OutlinedButton(onClick = { onSetFolderUri(null); onSetConfig(false, intervalMinutes, randomOrder) }) {
                            Text("Clear")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (folderUri == null) "Uses zero-permission Android SAF folder access."
                    else "${images.size} image(s) found • Slide ${if (images.isEmpty()) 0 else safeIndex + 1} of ${images.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (previewBitmap != null) {
            item {
                SettingsSectionCard(title = "Current Slide Preview") {
                    Image(
                        bitmap = previewBitmap!!.asImageBitmap(),
                        contentDescription = "Slideshow wallpaper preview",
                        contentScale = if (scaleMode == WallpaperScaleMode.FILL) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (images.isNotEmpty()) {
                                    val prev = (safeIndex - 1 + images.size) % images.size
                                    onSetCurrentIndex(prev)
                                    onApplyImageUri(images[prev])
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.NavigateBefore, null, modifier = Modifier.size(18.dp))
                            Text("Prev")
                        }
                        Button(
                            onClick = { activeUri?.let { onApplyImageUri(it) } },
                            modifier = Modifier.weight(1f),
                        ) { Text("Apply") }
                        OutlinedButton(
                            onClick = {
                                if (images.isNotEmpty()) {
                                    val next = (safeIndex + 1) % images.size
                                    onSetCurrentIndex(next)
                                    onApplyImageUri(images[next])
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Next")
                            Icon(Icons.Rounded.NavigateNext, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionCard(title = "Playback Settings") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable Automatic Slideshow", style = MaterialTheme.typography.bodyMedium)
                        Text("Rotates wallpapers automatically while launcher is visible.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = enabled,
                        enabled = images.isNotEmpty(),
                        onCheckedChange = { onSetConfig(it, intervalMinutes, randomOrder) },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Shuffle / Random Order", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = randomOrder,
                        onCheckedChange = { onSetConfig(enabled, intervalMinutes, it) },
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("Rotation Interval", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(5, 15, 30, 60).forEach { m ->
                        FilterChip(
                            selected = intervalMinutes == m,
                            onClick = { onSetConfig(enabled, m, randomOrder) },
                            label = { Text("${m} min") },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Scale Mode", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallpaperScaleMode.entries.forEach { mode ->
                        FilterChip(
                            selected = scaleMode == mode,
                            onClick = { onSetScaleMode(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
            }
        }
    }
}

private fun decodeDownscaledThumbnail(context: Context, uri: Uri, maxDim: Int): Bitmap? = runCatching {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    var sample = 1
    while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) sample *= 2
    val loadOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, loadOpts) }
}.getOrNull()
