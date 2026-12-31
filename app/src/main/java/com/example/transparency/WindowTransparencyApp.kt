package com.example.transparency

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.commonui.SettingsSectionCard

@Composable
fun WindowTransparencyApp(
    opacity: Float,
    cornerRadiusDp: Float,
    shadowEnabled: Boolean,
    animationsEnabled: Boolean,
    onUpdateAppearance: (opacity: Float, cornerRadiusDp: Float, shadowEnabled: Boolean) -> Unit,
    onSetAnimationsEnabled: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("window_transparency_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "Live Window Preview") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFFEC4899))),
                            RoundedCornerShape(12.dp),
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val shape = RoundedCornerShape(cornerRadiusDp.dp)
                    Surface(
                        shape = shape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = opacity.coerceIn(0.60f, 1.0f)),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (shadowEnabled) Modifier.shadow(16.dp, shape) else Modifier),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.Center) {
                            Text("LT Window Frame", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Opacity ${(opacity * 100).toInt()}% • Radius ${cornerRadiusDp.toInt()} dp • Shadow ${if (shadowEnabled) "On" else "Off"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Note: These controls customize LT Windows 11 Launcher-managed windows only — external Android apps keep their own system appearance.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SettingsSectionCard(title = "Surface Controls") {
                Text("Window Opacity: ${(opacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = opacity,
                    onValueChange = { onUpdateAppearance(it, cornerRadiusDp, shadowEnabled) },
                    valueRange = 0.60f..1.0f,
                )
                Spacer(Modifier.height(6.dp))
                Text("Corner Radius: ${cornerRadiusDp.toInt()} dp", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = cornerRadiusDp,
                    onValueChange = { onUpdateAppearance(opacity, it, shadowEnabled) },
                    valueRange = 0f..24f,
                )
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Floating Window Shadow", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = shadowEnabled,
                        onCheckedChange = { onUpdateAppearance(opacity, cornerRadiusDp, it) },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Window Open / Close Animations", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = animationsEnabled, onCheckedChange = onSetAnimationsEnabled)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUpdateAppearance(0.84f, 16f, true) }) { Text("Glass Preset") }
                    OutlinedButton(onClick = { onUpdateAppearance(1.0f, 8f, false) }) { Text("Crisp Solid") }
                    Button(onClick = { onUpdateAppearance(0.97f, 12f, true) }) { Text("Reset") }
                }
            }
        }
    }
}
