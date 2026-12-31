package com.example.commonui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.launcher.AppRepository
import com.example.ui.theme.FluentFolderBody
import com.example.ui.theme.FluentFolderTop
import com.example.ui.theme.LocalAcrylicColors
import com.example.windowmanager.WindowType

@Composable
fun AcrylicPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    shadowElevation: Dp = 18.dp,
    content: @Composable () -> Unit,
) {
    val acrylic = LocalAcrylicColors.current
    Surface(
        modifier = modifier,
        shape = shape,
        color = acrylic.panelBackground,
        border = BorderStroke(1.dp, acrylic.panelBorder),
        shadowElevation = shadowElevation,
        content = content,
    )
}

/**
 * Original 4-tile geometric glass emblem inspired by modern desktop launchers.
 * Not a Microsoft logo asset.
 */
@Composable
fun OriginalStartEmblem(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 24.dp,
) {
    val topStart = Color(0xFF69DAFF)
    val topEnd = Color(0xFF39B2FA)
    val bottomStart = Color(0xFF2196F3)
    val bottomEnd = Color(0xFF0E6BD8)
    Canvas(modifier = modifier.size(sizeDp)) {
        val gap = size.width * 0.11f
        val tile = (size.width - gap) / 2f
        val radius = CornerRadius(tile * 0.22f, tile * 0.22f)

        drawRoundRect(
            brush = Brush.linearGradient(listOf(topStart, Color(0xFF47C2FF))),
            topLeft = Offset(0f, 0f),
            size = Size(tile, tile),
            cornerRadius = radius,
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(topEnd, Color(0xFF1F9CF2))),
            topLeft = Offset(tile + gap, 0f),
            size = Size(tile, tile),
            cornerRadius = radius,
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(bottomStart, Color(0xFF1976D2))),
            topLeft = Offset(0f, tile + gap),
            size = Size(tile, tile),
            cornerRadius = radius,
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(bottomEnd, Color(0xFF0B53B5))),
            topLeft = Offset(tile + gap, tile + gap),
            size = Size(tile, tile),
            cornerRadius = radius,
        )
    }
}

/**
 * Custom original LT Browser geometric swirl-globe emblem inspired by Fluent glass design.
 */
@Composable
fun LtBrowserLogo(
    sizeDp: Dp = 42.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        // Outer luminous ocean ring
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    Color(0xFF0078D4),
                    Color(0xFF28D7B4),
                    Color(0xFF60CDFF),
                    Color(0xFF0E53B5),
                    Color(0xFF0078D4),
                )
            ),
            radius = r,
            center = center,
        )
        // Crisp inner glass crescent ribbon
        drawArc(
            brush = Brush.linearGradient(
                listOf(Color(0xFF9CE8FF), Color(0xFF39F2CE))
            ),
            startAngle = -140f,
            sweepAngle = 215f,
            useCenter = false,
            topLeft = Offset(size.width * 0.14f, size.height * 0.14f),
            size = Size(size.width * 0.72f, size.height * 0.72f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = size.minDimension * 0.16f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            ),
        )
        // Center frosted globe core
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFFFFFF), Color(0xFF7FD9FF)),
                center = Offset(center.x - r * 0.12f, center.y - r * 0.12f),
            ),
            radius = r * 0.30f,
            center = center,
        )
    }
}

@Composable
fun BuiltInAppBadge(
    type: WindowType,
    sizeDp: Dp = 42.dp,
    iconSizeDp: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    if (type == WindowType.BROWSER) {
        LtBrowserLogo(sizeDp = sizeDp, modifier = modifier)
        return
    }
    val shape = RoundedCornerShape(sizeDp * 0.26f)
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        type.accent.copy(alpha = 0.96f),
                        type.accent.copy(alpha = 0.68f),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = type.icon,
            contentDescription = type.title,
            tint = Color.White,
            modifier = Modifier.size(iconSizeDp),
        )
    }
}

@Composable
fun DesktopFolderBadge(
    sizeDp: Dp = 46.dp,
    itemCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Folder back tab
            drawRoundRect(
                color = FluentFolderBody,
                topLeft = Offset(w * 0.06f, h * 0.14f),
                size = Size(w * 0.44f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            )
            // Back body
            drawRoundRect(
                color = FluentFolderBody,
                topLeft = Offset(w * 0.06f, h * 0.22f),
                size = Size(w * 0.88f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            )
            // Inner paper sheet hint
            if (itemCount > 0) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.88f),
                    topLeft = Offset(w * 0.16f, h * 0.24f),
                    size = Size(w * 0.68f, h * 0.18f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                )
            }
            // Front flap
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(FluentFolderTop, FluentFolderBody)
                ),
                topLeft = Offset(w * 0.06f, h * 0.34f),
                size = Size(w * 0.88f, h * 0.52f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            )
        }
    }
}

@Composable
fun RealAppIcon(
    packageName: String,
    appRepository: AppRepository,
    label: String,
    sizeDp: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    var iconBitmap by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(packageName) {
        iconBitmap = appRepository.loadAppIcon(packageName)
    }

    val shape = RoundedCornerShape(sizeDp * 0.24f)
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(shape)
            .background(Color.White.copy(alpha = if (iconBitmap == null) 0.18f else 0f)),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Android,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(sizeDp * 0.58f),
            )
        }
    }
}

@Composable
fun SettingsSectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val acrylic = LocalAcrylicColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp, start = 4.dp),
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = acrylic.cardBackground,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
fun MenuActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = tint,
            )
        }
    }
}

@Composable
fun FolderHeaderIcon(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.Rounded.Folder,
        contentDescription = null,
        tint = FluentFolderBody,
        modifier = modifier,
    )
}
