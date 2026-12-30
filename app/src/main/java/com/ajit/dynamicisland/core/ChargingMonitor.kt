package com.ajit.dynamicisland.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.ajit.dynamicisland.R
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Pure-Kotlin math & formatting for the built-in compact charging pill. */
object ChargingMath {
    fun normalizeCurrentMa(rawCurrent: Long): Double {
        if (rawCurrent == Long.MIN_VALUE || rawCurrent == Int.MIN_VALUE.toLong()) return 0.0
        val mag = abs(rawCurrent.toDouble())
        return if (mag > 20_000.0) mag / 1000.0 else mag
    }

    fun computeWatts(voltageMv: Int, currentMa: Double, multiplier: Int = 1): Double {
        if (voltageMv <= 0 || currentMa <= 0.0) return 0.0
        return (voltageMv / 1000.0) * (currentMa / 1000.0) * multiplier.coerceIn(1, 2)
    }

    fun formatWatts(watts: Double): String {
        if (watts <= 0.05) return "0W"
        return if (watts >= 100.0) "${watts.roundToInt()}W" else String.format(Locale.US, "%.1fW", watts)
    }

    fun formatEta(minutes: Int?): String? {
        if (minutes == null || minutes <= 0) return null
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m left"
            h > 0 -> "${h}h left"
            else -> "${m}m left"
        }
    }

    fun accentFor(tempC: Double, watts: Double, isFull: Boolean): Int = when {
        isFull -> Colors.BLUE
        tempC >= 42.0 -> Colors.RED
        tempC >= 38.0 -> Colors.ORANGE
        else -> Colors.GREEN
    }
}

/**
 * Built-in real-time charging monitor: keeps a compact, smaller pill visible while charging
 * showing battery %, temperature (°C), and power delivery (W). Automatically hides when unplugged.
 */
class ChargingMonitor(private val ctx: Context, private val prefs: Prefs) {
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false
    private var isChargingActive = false
    private var lastHash = 0

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    update(i, peek = true)
                    scheduleTick()
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    isChargingActive = false
                    stopTick()
                    IslandRepository.remove(CHARGING_ID)
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val was = isChargingActive
                    update(i, peek = !was)
                    if (isChargingActive) scheduleTick() else stopTick()
                }
            }
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!prefs.fCharging) {
                IslandRepository.remove(CHARGING_ID)
                stopTick()
                return
            }
            update(sticky = null, peek = false)
            if (isChargingActive) {
                handler.postDelayed(this, POLL_INTERVAL_MS)
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        ContextCompat.registerReceiver(ctx, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        registered = true
        update(sticky = null, peek = false)
        if (isChargingActive) scheduleTick()
    }

    fun stop() {
        stopTick()
        if (registered) {
            try { ctx.unregisterReceiver(receiver) } catch (_: Exception) {}
            registered = false
        }
        IslandRepository.remove(CHARGING_ID)
    }

    private fun scheduleTick() {
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, POLL_INTERVAL_MS)
    }

    private fun stopTick() {
        handler.removeCallbacks(tick)
    }

    private fun update(sticky: Intent?, peek: Boolean) {
        if (!prefs.fCharging) {
            IslandRepository.remove(CHARGING_ID)
            isChargingActive = false
            return
        }
        val intent = sticky ?: ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) {
            (level * 100 / scale).coerceIn(0, 100)
        } else {
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        }

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || isFull || plugged != 0
        isChargingActive = charging

        if (!charging) {
            lastHash = 0
            IslandRepository.remove(CHARGING_ID)
            return
        }

        val pluggedLabel = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
            else -> "Power"
        }

        val tempC = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val rawNow = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val rawAvg = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
        val rawCurrent = if (rawNow != 0L && rawNow != Long.MIN_VALUE && rawNow != Int.MIN_VALUE.toLong()) rawNow else rawAvg
        val currentMa = ChargingMath.normalizeCurrentMa(rawCurrent)
        val watts = ChargingMath.computeWatts(voltageMv, currentMa)

        val etaMs = if (!isFull) {
            try { bm.computeChargeTimeRemaining() } catch (_: Throwable) { -1L }
        } else -1L
        val etaMin = if (etaMs > 0L) (etaMs / 60_000L).toInt() else null

        val wattsStr = ChargingMath.formatWatts(watts)
        val tempCompact = "${tempC.roundToInt()}°"
        val tempFull = String.format(Locale.US, "%.1f°C", tempC)
        val leftCompact = "$percent%"
        val rightCompact = "$tempCompact $wattsStr"

        val title = when {
            isFull -> "Full · $percent%"
            watts >= 18.0 -> "Fast charging · $percent%"
            else -> "Charging · $percent%"
        }
        val body = buildString {
            append("$wattsStr · $tempFull · ")
            append(String.format(Locale.US, "%.2fV", voltageMv / 1000.0))
            append(" · ${currentMa.roundToInt()} mA · $pluggedLabel")
            ChargingMath.formatEta(etaMin)?.let { append(" · $it") }
        }

        val hash = "$leftCompact|$rightCompact|$title|$body|$isFull".hashCode()
        if (hash == lastHash && !peek) return
        lastHash = hash

        val accent = ChargingMath.accentFor(tempC, watts, isFull)
        IslandRepository.upsert(
            IslandActivity(
                id = CHARGING_ID,
                kind = Kind.CHARGING,
                packageName = ctx.packageName,
                title = title,
                text = body,
                icon = ContextCompat.getDrawable(ctx, R.drawable.ic_bolt),
                tintIcon = true,
                accent = accent,
                // appLabel holds the left compact text (e.g. "78%"), compactText holds right ("34° 22.4W")
                appLabel = leftCompact,
                compactText = rightCompact,
                progress = percent / 100f,
                peek = peek,
                peekMs = 2800L,
                contentHash = hash,
            )
        )
    }

    companion object {
        const val CHARGING_ID = "sys:charging"
        const val POLL_INTERVAL_MS = 2000L
    }
}
