package com.example.launcher

import android.app.ActivityManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager

data class LiveSystemStatus(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempCelsius: Float = 0f,
    val batteryHealth: String = "Good",
    val isWifiConnected: Boolean = false,
    val isNetworkAvailable: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val isAirplaneModeOn: Boolean = false,
    val mediaVolume: Int = 0,
    val maxMediaVolume: Int = 15,
    val screenBrightness: Int = 128,
    val canWriteBrightness: Boolean = false,
)

data class DeviceHardwareSummary(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val apiLevel: Int,
    val cpuAbi: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val totalStorageGb: Float,
    val freeStorageGb: Float,
    val screenResolution: String,
    val screenDensityDpi: Int,
)

class SystemStatusHelper(private val context: Context) {

    fun readStatus(): LiveSystemStatus {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPercent = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val healthCode = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthText = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Needs service"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Normal"
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        val btEnabled = runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter: BluetoothAdapter? = bm?.adapter
            adapter?.isEnabled == true
        }.getOrDefault(false)

        val airplaneOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val vol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val maxVol = (audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)

        val brightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        }.getOrDefault(128)

        val canWrite = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

        return LiveSystemStatus(
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            batteryTempCelsius = tempTenths / 10f,
            batteryHealth = healthText,
            isWifiConnected = isWifi,
            isNetworkAvailable = isOnline,
            isBluetoothEnabled = btEnabled,
            isAirplaneModeOn = airplaneOn,
            mediaVolume = vol,
            maxMediaVolume = maxVol,
            screenBrightness = brightness,
            canWriteBrightness = canWrite,
        )
    }

    fun setMediaVolume(value: Int) {
        runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(0, max), 0)
        }
    }

    fun setScreenBrightness(value: Int): Boolean = runCatching {
        if (!Settings.System.canWrite(context)) return false
        Settings.System.putInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            value.coerceIn(10, 255),
        )
        true
    }.getOrDefault(false)

    fun readHardwareSummary(): DeviceHardwareSummary {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalGb = (stat.totalBytes / (1024.0 * 1024.0 * 1024.0)).toFloat()
        val freeGb = (stat.availableBytes / (1024.0 * 1024.0 * 1024.0)).toFloat()

        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val dm = DisplayMetrics()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm?.currentWindowMetrics?.bounds
            dm.widthPixels = bounds?.width() ?: context.resources.displayMetrics.widthPixels
            dm.heightPixels = bounds?.height() ?: context.resources.displayMetrics.heightPixels
            dm.densityDpi = context.resources.displayMetrics.densityDpi
        } else {
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.getRealMetrics(dm)
        }

        return DeviceHardwareSummary(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            totalStorageGb = totalGb,
            freeStorageGb = freeGb,
            screenResolution = "${dm.widthPixels} × ${dm.heightPixels}",
            screenDensityDpi = dm.densityDpi,
        )
    }
}
