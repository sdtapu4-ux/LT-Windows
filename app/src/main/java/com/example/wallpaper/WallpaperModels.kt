package com.example.wallpaper

import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.datastore.WallpaperScaleMode
import java.io.File

data class WallpaperPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val resId: Int,
)

val BuiltInWallpapers = listOf(
    WallpaperPreset(
        id = "azure",
        title = "Azure Bloom",
        subtitle = "Dark Sapphire Glass",
        resId = R.drawable.img_wallpaper_azure_1798745568227,
    ),
    WallpaperPreset(
        id = "dawn",
        title = "Dawn Silk",
        subtitle = "Light Pearl Petals",
        resId = R.drawable.img_wallpaper_dawn_1798745567782,
    ),
    WallpaperPreset(
        id = "aurora",
        title = "Aurora Drift",
        subtitle = "Emerald & Violet Wave",
        resId = R.drawable.img_wallpaper_aurora_1798745569145,
    ),
    WallpaperPreset(
        id = "sunset",
        title = "Sunset Prism",
        subtitle = "Amber Coral Dusk",
        resId = R.drawable.img_wallpaper_sunset_1798745570125,
    ),
)

fun saveCustomWallpaperToInternalStorage(context: Context, sourceUri: Uri): String? = runCatching {
    val destDir = File(context.filesDir, "wallpapers").apply { mkdirs() }
    val destFile = File(destDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(sourceUri)?.use { input ->
        destFile.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    // Clean old custom wallpapers to save storage
    destDir.listFiles()?.filter { it != destFile }?.forEach { it.delete() }
    destFile.absolutePath
}.getOrNull()

@Composable
fun DesktopWallpaperLayer(
    presetId: String,
    customWallpaperPath: String?,
    scaleMode: WallpaperScaleMode,
    dimAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preset = BuiltInWallpapers.firstOrNull { it.id == presetId } ?: BuiltInWallpapers.first()
    val customFile = customWallpaperPath?.let { File(it) }?.takeIf { it.exists() }
    val model: Any = customFile ?: preset.resId
    val contentScale = when (scaleMode) {
        WallpaperScaleMode.FILL -> ContentScale.Crop
        WallpaperScaleMode.FIT -> ContentScale.Fit
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(preset.resId) else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A101B)),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(model)
                .crossfade(true)
                .build(),
            contentDescription = "Desktop wallpaper",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
        if (dimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha)),
            )
        }
    }
}
