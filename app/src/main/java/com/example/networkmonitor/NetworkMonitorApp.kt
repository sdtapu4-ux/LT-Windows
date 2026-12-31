package com.example.networkmonitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.NearbyTransferEntity
import com.example.launcher.AppRepository
import com.example.modules.LtWorkspaceFiles
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentDanger
import com.example.ui.theme.FluentSuccess
import com.example.ui.theme.LocalAcrylicColors
import java.net.Inet4Address
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NetworkSnapshot(
    val connected: Boolean = false,
    val transportLabel: String = "Offline",
    val isValidated: Boolean = false,
    val isMetered: Boolean = false,
    val downKbps: Int = 0,
    val upKbps: Int = 0,
    val localIpv4: String = "Unavailable",
)

private data class NetworkLogEntry(
    val timestamp: Long,
    val message: String,
)

@Composable
fun NetworkMonitorApp(
    nearbyTransfers: List<NearbyTransferEntity>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val acrylic = LocalAcrylicColors.current
    val appRepo = remember(context) { AppRepository(context) }
    val cm = remember(context) { context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    var snapshot by remember { mutableStateOf(readCurrentNetwork(cm)) }
    val eventLog = remember { mutableStateListOf(NetworkLogEntry(System.currentTimeMillis(), "Monitor started: ${snapshot.transportLabel}")) }

    DisposableEffect(cm) {
        if (cm == null) return@DisposableEffect onDispose {}
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val next = readCurrentNetwork(cm)
                snapshot = next
                eventLog.add(0, NetworkLogEntry(System.currentTimeMillis(), "Connected: ${next.transportLabel}"))
                if (eventLog.size > 40) eventLog.removeAt(eventLog.lastIndex)
            }

            override fun onLost(network: Network) {
                val next = readCurrentNetwork(cm)
                snapshot = next
                eventLog.add(0, NetworkLogEntry(System.currentTimeMillis(), "Network lost — now ${next.transportLabel}"))
                if (eventLog.size > 40) eventLog.removeAt(eventLog.lastIndex)
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                snapshot = readCurrentNetwork(cm)
            }
        }
        runCatching { cm.registerDefaultNetworkCallback(callback) }
        onDispose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (snapshot.connected) FluentSuccess.copy(alpha = 0.14f) else FluentDanger.copy(alpha = 0.12f),
                ),
                border = BorderStroke(1.dp, acrylic.panelBorder),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    val icon = when (snapshot.transportLabel) {
                        "Wi-Fi" -> Icons.Rounded.Wifi
                        "Cellular" -> Icons.Rounded.SignalCellularAlt
                        "Ethernet" -> Icons.Rounded.SettingsEthernet
                        else -> Icons.Rounded.WifiOff
                    }
                    Icon(
                        icon,
                        contentDescription = snapshot.transportLabel,
                        tint = if (snapshot.connected) FluentSuccess else FluentDanger,
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(snapshot.transportLabel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (snapshot.connected) {
                                "${if (snapshot.isValidated) "Internet Validated" else "No Validation"} • ${if (snapshot.isMetered) "Metered" else "Unmetered"}"
                            } else "No active default network",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricBox("Downstream Hint", if (snapshot.downKbps > 0) "${snapshot.downKbps / 1000.0} Mbps" else "—", Modifier.weight(1f))
                MetricBox("Upstream Hint", if (snapshot.upKbps > 0) "${snapshot.upKbps / 1000.0} Mbps" else "—", Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            MetricBox("Local IPv4 (no location perm)", snapshot.localIpv4, Modifier.fillMaxWidth())
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, acrylic.panelBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = "Privacy note", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Uses Android ConnectivityManager callbacks only. Never monitors private traffic of other apps or captures packets.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Text("Troubleshooting Shortcuts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { appRepo.openAndroidSettings(Settings.ACTION_WIFI_SETTINGS) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("network_wifi_settings_btn"),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Wi-Fi") }
                OutlinedButton(
                    onClick = { appRepo.openAndroidSettings(Settings.ACTION_WIRELESS_SETTINGS) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("network_wireless_settings_btn"),
                    shape = RoundedCornerShape(10.dp),
                ) { Text("Network") }
                OutlinedButton(
                    onClick = { appRepo.openAndroidSettings(Settings.ACTION_AIRPLANE_MODE_SETTINGS) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("network_airplane_btn"),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Rounded.AirplanemodeActive, contentDescription = "Airplane mode", modifier = Modifier.size(16.dp))
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NetworkCheck, contentDescription = "History", tint = FluentAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Status Change History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
        }
        items(eventLog) { entry ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = acrylic.panelBackground,
                border = BorderStroke(1.dp, acrylic.panelBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(timeFmt.format(Date(entry.timestamp)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(entry.message, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (nearbyTransfers.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("Recent LT Nearby Share Transfers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            items(nearbyTransfers.take(10), key = { it.id }) { tx ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = acrylic.panelBackground,
                    border = BorderStroke(1.dp, acrylic.panelBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${tx.direction}: ${tx.fileName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("${tx.peerName} • ${LtWorkspaceFiles.formatBytes(tx.sizeBytes)} • ${tx.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    val acrylic = LocalAcrylicColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = acrylic.panelBackground,
        border = BorderStroke(1.dp, acrylic.panelBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun readCurrentNetwork(cm: ConnectivityManager?): NetworkSnapshot {
    val active = cm?.activeNetwork
    val caps = active?.let { cm.getNetworkCapabilities(it) }
    val transport = when {
        caps == null -> "Offline"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
        else -> "Connected"
    }
    val ipv4 = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
            ?.hostAddress ?: "Unavailable"
    }.getOrDefault("Unavailable")

    return NetworkSnapshot(
        connected = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
        transportLabel = transport,
        isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
        isMetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false,
        downKbps = caps?.linkDownstreamBandwidthKbps ?: 0,
        upKbps = caps?.linkUpstreamBandwidthKbps ?: 0,
        localIpv4 = ipv4,
    )
}
