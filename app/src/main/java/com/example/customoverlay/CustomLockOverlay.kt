package com.example.customoverlay

import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.commonui.SettingsSectionCard
import com.example.database.DesktopProfileEntity
import com.example.datastore.LauncherSettings
import com.example.windowmanager.WindowType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LockOverlaySettingsApp(
    settings: LauncherSettings,
    onSetEnabled: (Boolean) -> Unit,
    onSetGreeting: (String) -> Unit,
    onSetHidePrivateNotes: (Boolean) -> Unit,
    onSetPin: (String?) -> Unit,
    onLockNow: () -> Unit,
    onToast: (String) -> Unit,
) {
    var greetingDraft by remember(settings.lockGreeting) { mutableStateOf(settings.lockGreeting) }
    var newPin by remember { mutableStateOf("") }
    val hasPin = !settings.lockPinHash.isNullOrBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("lock_overlay_settings_app"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSectionCard(title = "App-Level Welcome & Privacy Overlay") {
                Text(
                    "Note: This is an in-app launcher privacy overlay. It does not replace Android's secure system lock screen.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Overlay on Launch", style = MaterialTheme.typography.bodyMedium)
                        Text("Displays clock, greeting, quick tools & optional PIN.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.lockOverlayEnabled, onCheckedChange = onSetEnabled)
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide Private Sticky Notes", style = MaterialTheme.typography.bodyMedium)
                        Text("Conceals notes marked private from the desktop canvas.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.hidePrivateNotesOnDesktop, onCheckedChange = onSetHidePrivateNotes)
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = onLockNow, modifier = Modifier.fillMaxWidth().testTag("lock_now_button")) {
                    Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Show Welcome / Lock Overlay Now")
                }
            }
        }

        item {
            SettingsSectionCard(title = "Custom Greeting") {
                OutlinedTextField(
                    value = greetingDraft,
                    onValueChange = { greetingDraft = it.take(60) },
                    label = { Text("Overlay greeting text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    onSetGreeting(greetingDraft.trim().ifBlank { "Welcome back" })
                    onToast("Greeting updated")
                }) {
                    Text("Save Greeting")
                }
            }
        }

        item {
            SettingsSectionCard(title = "Optional Overlay PIN") {
                Text(
                    if (hasPin) "A salted SHA-256 app PIN is currently configured." else "No app PIN set — overlay unlocks with one tap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("Set 4–6 digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = newPin.length in 4..6,
                        onClick = {
                            onSetPin(newPin)
                            newPin = ""
                            onToast("Overlay PIN saved")
                        },
                    ) { Text(if (hasPin) "Update PIN" else "Enable PIN") }
                    if (hasPin) {
                        TextButton(onClick = { onSetPin(null); onToast("Overlay PIN removed") }) {
                            Text("Remove PIN")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LauncherLockOverlay(
    settings: LauncherSettings,
    profiles: List<DesktopProfileEntity>,
    verifyPin: (String) -> Boolean,
    onSelectProfile: (DesktopProfileEntity) -> Unit,
    onUnlock: () -> Unit,
    onUnlockAndOpen: (WindowType) -> Unit,
) {
    val context = LocalContext.current
    val keyguard = remember(context) { context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }
    val hasDeviceSecure = remember(keyguard) { keyguard?.isDeviceSecure == true }
    val hasPin = !settings.lockPinHash.isNullOrBlank()
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }
    val timeText = SimpleDateFormat(if (settings.use24HourClock) "HH:mm" else "h:mm", Locale.getDefault()).format(now)
    val dateText = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(now)

    val credentialLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            onUnlock()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.62f), Color(0xFF0A1424).copy(alpha = 0.86f))
                )
            )
            .padding(24.dp)
            .testTag("launcher_lock_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(timeText, fontSize = 64.sp, fontWeight = FontWeight.Light, color = Color.White)
            Text(dateText, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.88f))
            Spacer(Modifier.height(4.dp))
            Text(settings.lockGreeting, style = MaterialTheme.typography.titleLarge, color = Color.White)

            if (profiles.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    profiles.take(5).forEach { profile ->
                        FilterChip(
                            selected = settings.activeProfileId == profile.id,
                            onClick = { onSelectProfile(profile) },
                            label = { Text(profile.name) },
                        )
                    }
                }
            }

            if (hasPin) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (enteredPin.isEmpty()) "Enter PIN" else "•".repeat(enteredPin.length),
                            fontSize = 24.sp,
                            letterSpacing = 6.sp,
                            color = if (pinError) Color(0xFFFF8A80) else Color.White,
                        )
                        if (pinError) {
                            Text("Incorrect PIN", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF8A80))
                        }
                        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "<"))
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { key ->
                                    Surface(
                                        onClick = {
                                            pinError = false
                                            when (key) {
                                                "C" -> enteredPin = ""
                                                "<" -> enteredPin = enteredPin.dropLast(1)
                                                else -> if (enteredPin.length < 6) {
                                                    enteredPin += key
                                                    if (verifyPin(enteredPin)) {
                                                        enteredPin = ""
                                                        onUnlock()
                                                    }
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier.size(width = 72.dp, height = 48.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (key == "<") Icon(Icons.Rounded.Backspace, "Delete", tint = Color.White, modifier = Modifier.size(18.dp))
                                            else Text(key, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                if (verifyPin(enteredPin)) onUnlock() else { pinError = true; enteredPin = "" }
                            }) {
                                Icon(Icons.Rounded.LockOpen, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Unlock")
                            }
                            if (hasDeviceSecure) {
                                @Suppress("DEPRECATION")
                                OutlinedButton(onClick = {
                                    keyguard?.createConfirmDeviceCredentialIntent("Unlock LT Windows 11 Launcher", "Confirm device screen lock")
                                        ?.let { credentialLauncher.launch(it) }
                                }) {
                                    Icon(Icons.Rounded.Fingerprint, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Device Lock", color = Color.White)
                                }
                            }
                        }
                    }
                }
            } else {
                Button(onClick = onUnlock, modifier = Modifier.testTag("lock_unlock_button")) {
                    Icon(Icons.Rounded.LockOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enter Desktop")
                }
            }

            if (!hasPin) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUnlockAndOpen(WindowType.SCANNER) }) {
                        Icon(Icons.Rounded.DocumentScanner, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scanner", color = Color.White)
                    }
                    OutlinedButton(onClick = { onUnlockAndOpen(WindowType.STICKY_NOTES) }) {
                        Icon(Icons.Rounded.StickyNote2, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Notes", color = Color.White)
                    }
                    OutlinedButton(onClick = { onUnlockAndOpen(WindowType.BROWSER) }) {
                        Icon(Icons.Rounded.Public, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Browser", color = Color.White)
                    }
                }
            }
            Text(
                "App-level privacy overlay • Does not replace Android system security",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
            )
        }
    }
}
