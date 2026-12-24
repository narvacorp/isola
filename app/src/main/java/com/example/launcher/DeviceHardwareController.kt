package com.example.launcher

import com.example.R

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DeviceHardwareController(private val context: Context) {

    private val _battery = MutableStateFlow(readInitialBattery())
    val battery: StateFlow<BatteryTelemetry> = _battery.asStateFlow()

    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    private val _networkLabel = MutableStateFlow(readNetworkLabel())
    val networkLabel: StateFlow<String> = _networkLabel.asStateFlow()

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val _volumeFraction = MutableStateFlow(readVolumeFraction())
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            _battery.value = BatteryTelemetry(percent = pct, isCharging = charging)
        }
    }

    private val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: android.net.Network, capabilities: NetworkCapabilities) {
            _networkLabel.value = labelOf(capabilities)
        }
        override fun onLost(network: android.net.Network) { _networkLabel.value = context.getString(R.string.offline) }
    }

    private var batteryRegistered = false
    private var torchRegistered = false
    private var networkRegistered = false

    fun register() {
        try {
            if (!batteryRegistered) {
                val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    context.registerReceiver(batteryReceiver, filter)
                }
                batteryRegistered = true
            }
            if (!torchRegistered && cameraManager != null) {
                cameraManager.registerTorchCallback(torchCallback, null)
                torchRegistered = true
            }
            if (!networkRegistered && connectivity != null) {
                connectivity.registerDefaultNetworkCallback(networkCallback)
                networkRegistered = true
            }
        } catch (_: Exception) {
            unregister()
        }
        refreshTelemetry()
    }

    fun unregister() {
        if (batteryRegistered) {
            val result = runCatching { context.unregisterReceiver(batteryReceiver) }
            if (result.isSuccess || result.exceptionOrNull() is IllegalArgumentException) batteryRegistered = false
        }
        if (torchRegistered) {
            val result = runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
            if (result.isSuccess || result.exceptionOrNull() is IllegalArgumentException) torchRegistered = false
        }
        if (networkRegistered) {
            val result = runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
            if (result.isSuccess || result.exceptionOrNull() is IllegalArgumentException) networkRegistered = false
        }
    }

    fun refreshTelemetry() {
        _battery.value = readInitialBattery()
        _networkLabel.value = readNetworkLabel()
        _volumeFraction.value = readVolumeFraction()
    }

    private val torchCameraId: String? by lazy {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    // Lo stato arriva dal sistema: resta giusto anche se la torcia viene accesa altrove.
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) _torchOn.value = enabled
        }
    }

    /** false se il telefono non ha un flash utilizzabile in questo momento. */
    fun toggleTorch(): Boolean = runCatching {
        cameraManager!!.setTorchMode(torchCameraId!!, !_torchOn.value)
    }.isSuccess

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _volumeFraction.value = clamped
        try {
            val am = audioManager ?: return
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (clamped * max).toInt().coerceIn(0, max)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        } catch (_: Exception) {
            // Ignore on restricted audio devices
        }
    }

    fun isDefaultLauncher(): Boolean {
        // Il ruolo dice la verita: la sola risoluzione dell'intent, senza vedere gli altri launcher, darebbe sempre Isola.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME)) return roles.isRoleHeld(RoleManager.ROLE_HOME)
        }
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolve = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    intent,
                    android.content.pm.PackageManager.ResolveInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, 0)
            }
            resolve?.activityInfo?.packageName == context.packageName
        } catch (_: Exception) {
            false
        }
    }

    /** Richiesta di sistema per diventare la home. Va avviata da una Activity attendendo il risultato, o viene ignorata. */
    fun homeRoleRequest(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val roles = context.getSystemService(RoleManager::class.java) ?: return null
        if (!roles.isRoleAvailable(RoleManager.ROLE_HOME) || roles.isRoleHeld(RoleManager.ROLE_HOME)) return null
        return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }

    fun openHomeSettings() {
        try {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                // Safe fallback
            }
        }
    }

    private fun readInitialBattery(): BatteryTelemetry {
        return try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                ?.takeIf { it in 0..100 } ?: -1
            val charging = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                bm?.isCharging == true
            } else {
                false
            }
            BatteryTelemetry(percent = pct, isCharging = charging)
        } catch (_: Exception) {
            BatteryTelemetry()
        }
    }

    private fun readNetworkLabel(): String {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return context.getString(R.string.offline)
            val network = cm.activeNetwork ?: return context.getString(R.string.offline)
            val caps = cm.getNetworkCapabilities(network) ?: return context.getString(R.string.offline)
            labelOf(caps)
        } catch (_: Exception) {
            ""
        }
    }

    private fun labelOf(caps: NetworkCapabilities): String = when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> context.getString(R.string.wi_fi)
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> context.getString(R.string.mobile_network)
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> context.getString(R.string.wifi_label)
        else -> context.getString(R.string.connected)
    }

    private fun readVolumeFraction(): Float {
        return try {
            val am = audioManager ?: return 0f
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }
}
