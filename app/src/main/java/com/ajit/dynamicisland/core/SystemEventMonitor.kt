package com.ajit.dynamicisland.core

import android.app.NotificationManager
import android.bluetooth.BluetoothDevice
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.provider.Settings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.ajit.dynamicisland.R

/**
 * iPhone-style system "glimpses": charging, low battery, silent/vibrate, bluetooth & wired
 * headphones, airplane mode, flashlight, and camera / microphone privacy indicators.
 */
class SystemEventMonitor(private val ctx: Context, private val prefs: Prefs) {
    private val handler = Handler(Looper.getMainLooper())
    private val cameraManager = ctx.getSystemService(CameraManager::class.java)
    private val audioManager = ctx.getSystemService(AudioManager::class.java)
    private val chargingMonitor = ChargingMonitor(ctx, prefs)
    private var lastRinger = -1
    private var lowWarned = false
    private val camerasInUse = mutableSetOf<String>()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_POWER_DISCONNECTED -> charging(false)
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = levelOf(i)
                    val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                    if (level in 1..20 && !plugged && !lowWarned) {
                        lowWarned = true
                        show("Low battery", "$level% remaining", "$level%", R.drawable.ic_battery, Colors.RED, 3500)
                    }
                    if (level > 25 || plugged) lowWarned = false
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    val mode = i.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
                    if (lastRinger != -1 && mode != lastRinger) when (mode) {
                        AudioManager.RINGER_MODE_SILENT -> show("Silent mode", "Calls and alerts are silenced", "Silent", R.drawable.ic_bell_off, Colors.RED)
                        AudioManager.RINGER_MODE_VIBRATE -> show("Vibrate", "Ringer set to vibrate", "Vibrate", R.drawable.ic_bell_off, Colors.ORANGE)
                        AudioManager.RINGER_MODE_NORMAL -> show("Ring", "Ringer is on", "Ring", R.drawable.ic_bell, Colors.GRAY)
                    }
                    lastRinger = mode
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    @Suppress("DEPRECATION")
                    val dev = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE) as? BluetoothDevice
                    val name = try { dev?.name } catch (e: SecurityException) { null }
                    lastBtName = name; lastBtAt = System.currentTimeMillis()
                    val level = btBattery(dev)
                    showBt(name, level)
                }
                ACTION_BT_BATTERY -> {
                    // Earbuds often report battery a moment after connecting: update the glimpse if it's recent.
                    val level = i.getIntExtra(EXTRA_BT_BATTERY, -1)
                    if (level >= 0 && System.currentTimeMillis() - lastBtAt < 15_000) showBt(lastBtName, level)
                }
                Intent.ACTION_USER_PRESENT -> if (prefs.unlockAnim) {
                    showUnlock()
                }
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                    val nm = ctx.getSystemService(NotificationManager::class.java)
                    val on = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
                    show("Do Not Disturb", if (on) "On – notifications are silenced" else "Off", if (on) "On" else "Off", R.drawable.ic_moon, if (on) Colors.PURPLE else Colors.GRAY)
                }
                ACTION_HOTSPOT -> {
                    val state = i.getIntExtra("wifi_state", 0)
                    when (state) {
                        13 -> hotspot(true) // WIFI_AP_STATE_ENABLED
                        10, 11 -> hotspot(false) // DISABLING / DISABLED
                    }
                }
                ACTION_HOTSPOT_CLIENT, ACTION_HOTSPOT_CLIENT_MTK, ACTION_HOTSPOT_CONNECTION -> {
                    val c = extractClientExtra(i)
                    if (c != null) {
                        notifOrBroadcastHotspotCount = c
                        IslandRepository.hotspotDevices.value = c
                        if (hotspotActive) publishHotspot(peek = false)
                    } else if (hotspotActive) {
                        probeHotspotClients()
                    }
                }
                ACTION_NFC -> if (prefs.connectivity) {
                    when (i.getIntExtra(EXTRA_NFC_STATE, 0)) {
                        3 -> show("NFC", "On – ready to tap & pay", "On", R.drawable.ic_nfc, Colors.BLUE)
                        1 -> show("NFC", "Off", "Off", R.drawable.ic_nfc, Colors.GRAY)
                    }
                }
                Intent.ACTION_HEADSET_PLUG -> if (!isInitialStickyBroadcast && i.getIntExtra("state", 0) == 1) {
                    show("Headphones", "Wired headphones connected", "Wired", R.drawable.ic_headphones, Colors.BLUE)
                }
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                    val on = i.getBooleanExtra("state", false)
                    show("Airplane mode", if (on) "On" else "Off", if (on) "On" else "Off", R.drawable.ic_airplane, if (on) Colors.ORANGE else Colors.GRAY)
                }
                ACTION_VOLUME_CHANGED -> {
                    val stream = i.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                    val level = i.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                    val prev = i.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
                    if (stream in MONITORED_STREAMS && level >= 0 && level != prev && lastVolumeByStream[stream] != level) {
                        lastVolumeByStream[stream] = level
                        showVolume(stream, level)
                    }
                }
            }
        }
    }

    private val lastVolumeByStream = HashMap<Int, Int>()

    private var lastBtName: String? = null
    private var lastBtAt = 0L
    private var offline = false
    private var hotspotActive = false
    private var notifOrBroadcastHotspotCount: Int? = null
    private var lastPublishedHotspotCount: Int? = Int.MIN_VALUE
    private val cm = ctx.getSystemService(ConnectivityManager::class.java)

    private val hotspotTick = object : Runnable {
        override fun run() {
            if (!hotspotActive || !prefs.connectivity) return
            val repoCount = IslandRepository.hotspotDevices.value
            if (repoCount != null) {
                notifOrBroadcastHotspotCount = repoCount
                if (repoCount != lastPublishedHotspotCount) publishHotspot(peek = false)
            } else {
                probeHotspotClients()
            }
            handler.postDelayed(this, 3000L)
        }
    }

    private val netCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { handler.post { online(true) } }
        override fun onLost(network: Network) {
            // Wait a moment: switching Wi-Fi → mobile data briefly loses the network.
            handler.postDelayed({
                val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
                if (caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) != true) online(false)
            }, 2500)
        }
    }

    private fun online(ok: Boolean) {
        if (!prefs.connectivity) return
        val airplane = Settings.Global.getInt(ctx.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        if (!ok && !offline && !airplane) { offline = true; show("No internet", "You're offline", "Offline", R.drawable.ic_wifi_off, Colors.RED, 3500) }
        if (ok && offline) { offline = false; show("Back online", "Internet connection restored", "Online", R.drawable.ic_wifi, Colors.GREEN, 2200) }
    }

    private fun extractClientExtra(i: Intent): Int? {
        val keys = listOf(
            "android.net.wifi.extra.WIFI_AP_CLIENT_COUNT",
            "connected_devices", "client_count", "num_clients", "device_count",
            "wifi_ap_client_count", "current_connect_num",
        )
        for (k in keys) {
            if (i.hasExtra(k)) {
                val v = i.getIntExtra(k, -1)
                if (v >= 0) return v.coerceIn(0, 99)
            }
        }
        return null
    }

    private fun probeHotspotClients() {
        try {
            val arp = java.io.File("/proc/net/arp")
            if (arp.canRead()) {
                val count = HotspotParser.countArpClients(arp.readText())
                if (notifOrBroadcastHotspotCount == null && count != lastPublishedHotspotCount) {
                    IslandRepository.hotspotDevices.value = count
                    publishHotspot(peek = false)
                }
            }
        } catch (_: Exception) {}
    }

    private fun hotspot(on: Boolean) {
        if (on && prefs.connectivity) {
            val wasActive = hotspotActive
            hotspotActive = true
            if (!wasActive) {
                lastPublishedHotspotCount = Int.MIN_VALUE
                notifOrBroadcastHotspotCount = IslandRepository.hotspotDevices.value
                publishHotspot(peek = true)
                handler.removeCallbacks(hotspotTick)
                handler.postDelayed(hotspotTick, 2500L)
            } else {
                publishHotspot(peek = false)
            }
        } else {
            hotspotActive = false
            notifOrBroadcastHotspotCount = null
            lastPublishedHotspotCount = Int.MIN_VALUE
            handler.removeCallbacks(hotspotTick)
            IslandRepository.hotspotDevices.value = null
            IslandRepository.remove(HOTSPOT_ID)
        }
    }

    private fun publishHotspot(peek: Boolean) {
        if (!prefs.connectivity) {
            IslandRepository.remove(HOTSPOT_ID)
            return
        }
        val count = IslandRepository.hotspotDevices.value ?: notifOrBroadcastHotspotCount
        lastPublishedHotspotCount = count
        IslandRepository.upsert(
            IslandActivity(
                id = HOTSPOT_ID,
                kind = Kind.HOTSPOT,
                packageName = ctx.packageName,
                title = "Personal hotspot",
                text = HotspotParser.expandedSubtitle(count),
                icon = ContextCompat.getDrawable(ctx, R.drawable.ic_hotspot),
                tintIcon = true,
                accent = Colors.GREEN,
                compactText = HotspotParser.compactLabel(count),
                actions = listOf(IslandAction("Settings", onClick = {
                    val tether = Intent("android.settings.TETHER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val fallback = Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    try { ctx.startActivity(tether) } catch (_: Exception) {
                        try { ctx.startActivity(fallback) } catch (_: Exception) {}
                    }
                })),
                peek = peek,
                peekMs = 3000L,
                contentHash = (count ?: -1) + if (peek) 1000 else 0,
            )
        )
    }

    private fun showUnlock() {
        val now = System.currentTimeMillis()
        IslandRepository.upsert(
            IslandActivity(
                id = UNLOCK_ID,
                kind = Kind.SYSTEM,
                packageName = ctx.packageName,
                title = "Unlocked",
                text = "Welcome back",
                icon = ContextCompat.getDrawable(ctx, R.drawable.ic_lock_open),
                tintIcon = true,
                accent = Colors.GREEN,
                compactText = "Unlocked",
                peek = false,
                expiresAt = now + 2200L,
                contentHash = now.toInt(),
            )
        )
    }

    /** Hidden-but-stable API; works on most phones, returns -1 when unavailable. */
    private fun btBattery(dev: BluetoothDevice?): Int = try {
        (dev?.javaClass?.getMethod("getBatteryLevel")?.invoke(dev) as? Int) ?: -1
    } catch (e: Exception) { -1 }

    private fun showBt(name: String?, level: Int) {
        val n = name ?: "Bluetooth device"
        if (level in 0..100) show(n, "Connected · battery $level%", "$level%", R.drawable.ic_headphones, if (level <= 20) Colors.RED else Colors.GREEN, 3200, level / 100f)
        else show(n, "Connected", "Connected", R.drawable.ic_bluetooth, Colors.BLUE)
    }

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) { camerasInUse += cameraId; updateCamera() }
        override fun onCameraAvailable(cameraId: String) { camerasInUse -= cameraId; updateCamera() }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            IslandRepository.torchOn.value = enabled
            if (enabled) {
                IslandRepository.upsert(
                    IslandActivity(
                        id = IslandTools.TORCH_ID, kind = Kind.TOOL, packageName = ctx.packageName,
                        title = "Flashlight", text = "Tap to turn off",
                        icon = ContextCompat.getDrawable(ctx, R.drawable.ic_torch), tintIcon = true,
                        accent = Colors.YELLOW, compactText = "On",
                        onTap = { IslandTools.toggleTorch(ctx) },
                        actions = listOf(IslandAction("Turn off", style = ActionStyle.NEGATIVE, onClick = { IslandTools.toggleTorch(ctx) })),
                        contentHash = 1,
                    )
                )
            } else {
                IslandRepository.remove(IslandTools.TORCH_ID)
            }
            updateCamera()
        }
    }

    private val recordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            IslandRepository.micInUse.value = configs.orEmpty().any { !it.isClientSilenced }
        }
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(Intent.ACTION_HEADSET_PLUG)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(ACTION_BT_BATTERY)
            addAction(ACTION_HOTSPOT)
            addAction(ACTION_HOTSPOT_CLIENT)
            addAction(ACTION_HOTSPOT_CLIENT_MTK)
            addAction(ACTION_HOTSPOT_CONNECTION)
            addAction(ACTION_NFC)
            addAction(ACTION_VOLUME_CHANGED)
        }
        lastRinger = audioManager.ringerMode
        MONITORED_STREAMS.forEach { s ->
            lastVolumeByStream[s] = try { audioManager.getStreamVolume(s) } catch (_: Exception) { -1 }
        }
        ContextCompat.registerReceiver(ctx, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        try { cm?.registerDefaultNetworkCallback(netCallback) } catch (_: Exception) {}
        try { cameraManager.registerAvailabilityCallback(cameraCallback, handler) } catch (_: Exception) {}
        try { cameraManager.registerTorchCallback(torchCallback, handler) } catch (_: Exception) {}
        try {
            audioManager.registerAudioRecordingCallback(recordingCallback, handler)
            IslandRepository.micInUse.value = audioManager.activeRecordingConfigurations.any { !it.isClientSilenced }
        } catch (_: Exception) {}
        chargingMonitor.start()
    }

    fun stop() {
        handler.removeCallbacks(hotspotTick)
        chargingMonitor.stop()
        try { ctx.unregisterReceiver(receiver) } catch (_: Exception) {}
        try { cm?.unregisterNetworkCallback(netCallback) } catch (_: Exception) {}
        try { cameraManager.unregisterAvailabilityCallback(cameraCallback) } catch (_: Exception) {}
        try { cameraManager.unregisterTorchCallback(torchCallback) } catch (_: Exception) {}
        try { audioManager.unregisterAudioRecordingCallback(recordingCallback) } catch (_: Exception) {}
    }

    private fun updateCamera() {
        // Turning on the torch makes the camera "unavailable" on many phones; ignore that case.
        IslandRepository.cameraInUse.value = camerasInUse.isNotEmpty() && !IslandRepository.torchOn.value
    }

    private fun levelOf(i: Intent): Int {
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        return if (level < 0 || scale <= 0) -1 else level * 100 / scale
    }

    private fun charging(connected: Boolean) {
        val sticky = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = sticky?.let { levelOf(it) } ?: -1
        val pct = if (level >= 0) "$level%" else ""
        if (connected) show("Charging", "Battery $pct", pct, R.drawable.ic_bolt, Colors.GREEN, 3000, if (level >= 0) level / 100f else -1f)
        else show("Not charging", "Battery $pct", pct, R.drawable.ic_battery, Colors.GRAY, 2000)
    }

    private fun showVolume(stream: Int, level: Int) {
        if (!prefs.fSystem) return
        val max = try { audioManager.getStreamMaxVolume(stream) } catch (_: Exception) { 15 }.coerceAtLeast(1)
        val frac = (level.toFloat() / max).coerceIn(0f, 1f)
        val pct = (frac * 100f).toInt()
        val label = when (stream) {
            AudioManager.STREAM_RING -> "Ring volume"
            AudioManager.STREAM_ALARM -> "Alarm volume"
            AudioManager.STREAM_VOICE_CALL -> "Call volume"
            else -> "Media volume"
        }
        val iconRes = when {
            level <= 0 -> R.drawable.ic_bell_off
            stream == AudioManager.STREAM_ALARM -> R.drawable.ic_alarm
            stream == AudioManager.STREAM_RING -> R.drawable.ic_bell
            stream == AudioManager.STREAM_VOICE_CALL -> R.drawable.ic_phone
            else -> R.drawable.ic_volume
        }
        val accent = if (level <= 0) Colors.GRAY else Colors.BLUE
        val now = System.currentTimeMillis()
        IslandRepository.upsert(
            IslandActivity(
                id = VOLUME_ID, kind = Kind.SYSTEM, packageName = ctx.packageName,
                title = label, text = if (level <= 0) "Muted" else "$pct%",
                icon = ContextCompat.getDrawable(ctx, iconRes), tintIcon = true,
                accent = accent, compactText = "$pct%", progress = frac,
                peek = false, expiresAt = now + 1850L, contentHash = stream * 1000 + level,
            )
        )
    }

    private fun show(title: String, text: String, compact: String, iconRes: Int, accent: Int, ms: Long = 2800, progress: Float = -1f) {
        if (!prefs.fSystem) return
        val now = System.currentTimeMillis()
        IslandRepository.upsert(
            IslandActivity(
                id = "sys", kind = Kind.SYSTEM, packageName = ctx.packageName, title = title, text = text,
                icon = ContextCompat.getDrawable(ctx, iconRes), tintIcon = true, accent = accent,
                compactText = compact, progress = progress, expiresAt = now + ms, contentHash = now.toInt(),
            )
        )
    }

    companion object {
        const val HOTSPOT_ID = "sys:hotspot"
        const val UNLOCK_ID = "sys:unlock"
        const val VOLUME_ID = "sys:volume"
        // Not in the public SDK but broadcast by the system on Android 12-16.
        const val ACTION_BT_BATTERY = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BT_BATTERY = "android.bluetooth.device.extra.BATTERY_LEVEL"
        const val ACTION_HOTSPOT = "android.net.wifi.WIFI_AP_STATE_CHANGED"
        const val ACTION_HOTSPOT_CLIENT = "android.net.wifi.WIFI_AP_CLIENT_CHANGED"
        const val ACTION_HOTSPOT_CLIENT_MTK = "com.mediatek.intent.action.WIFI_AP_CLIENT_CHANGED"
        const val ACTION_HOTSPOT_CONNECTION = "android.net.wifi.WIFI_AP_CONNECTION_CHANGED"
        const val ACTION_NFC = "android.nfc.action.ADAPTER_STATE_CHANGED"
        const val EXTRA_NFC_STATE = "android.nfc.extra.ADAPTER_STATE"
        const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"
        val MONITORED_STREAMS = setOf(
            AudioManager.STREAM_MUSIC,
            AudioManager.STREAM_RING,
            AudioManager.STREAM_ALARM,
            AudioManager.STREAM_VOICE_CALL,
        )
    }
}
