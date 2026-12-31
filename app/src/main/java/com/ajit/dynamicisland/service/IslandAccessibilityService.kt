package com.ajit.dynamicisland.service

import android.accessibilityservice.AccessibilityService
import android.content.SharedPreferences
import android.content.res.Configuration
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.ajit.dynamicisland.core.IslandRepository
import com.ajit.dynamicisland.core.IslandTools
import com.ajit.dynamicisland.core.Prefs
import com.ajit.dynamicisland.core.SystemEventMonitor
import com.ajit.dynamicisland.ui.IslandOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Hosts the island window. An accessibility overlay is the only way for a normal app to draw
 * on top of the status bar / lock screen and to know which app is in the foreground.
 * We only listen to window-state changes; no screen content is read.
 */
class IslandAccessibilityService : AccessibilityService() {

    private lateinit var prefs: Prefs
    private var overlay: IslandOverlay? = null
    private var monitor: SystemEventMonitor? = null
    private var scope: CoroutineScope? = null
    private val ignoredPackages = mutableSetOf("com.android.systemui")

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            Prefs.ISLAND_ON -> applyOnOff()
            Prefs.NOTE -> {}
            else -> overlay?.onSettingsChanged()
        }
    }

    /** The master switch: remove the island window when off, put it back when on. The service keeps running so this is instant. */
    private fun applyOnOff() {
        if (prefs.islandOn) {
            if (overlay == null) overlay = IslandOverlay(this, prefs, ::sampleStatusBarColor) { performGlobalAction(it) }.also { it.attach() }
        } else {
            overlay?.detach(); overlay = null
        }
        IslandToggleTile.refresh(this)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        running = true
        prefs = Prefs(this)
        try {
            getSystemService(InputMethodManager::class.java)?.inputMethodList?.forEach { ignoredPackages += it.packageName }
        } catch (_: Exception) {}

        if (prefs.islandOn) overlay = IslandOverlay(this, prefs, ::sampleStatusBarColor) { performGlobalAction(it) }.also { it.attach() }
        IslandToggleTile.refresh(this)
        monitor = SystemEventMonitor(this, prefs).also { it.start() }
        IslandTools.restore(this)

        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { s ->
            s.launch { IslandRepository.activities.collect { overlay?.refresh() } }
            s.launch { IslandRepository.peeks.collect { overlay?.onPeek(it) } }
            s.launch { com.ajit.dynamicisland.core.inbox.InboxStore.version.collect { overlay?.onInboxChanged() } }
            s.launch {
                var wasCameraOn = false
                combine(IslandRepository.cameraInUse, IslandRepository.micInUse, IslandRepository.torchOn) { a, b, c -> Triple(a, b, c) }
                    .collect { (cam, _, _) ->
                        if (cam && !wasCameraOn) overlay?.onCameraOpened()
                        wasCameraOn = cam
                        overlay?.refresh()
                    }
            }
        }
        prefs.sp.registerOnSharedPreferenceChangeListener(prefListener)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignoredPackages) return
        overlay?.setForeground(pkg)
    }

    override fun onInterrupt() {}

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlay?.onSettingsChanged()
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun sampleStatusBarColor(onResult: (Int?) -> Unit) {
        if (!prefs.hideStatusBarPopup) { onResult(null); return }
        try {
            takeScreenshot(
                android.view.Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(result: ScreenshotResult) {
                        val hb = result.hardwareBuffer
                        var hw: android.graphics.Bitmap? = null
                        var sw: android.graphics.Bitmap? = null
                        val color: Int? = try {
                            hw = android.graphics.Bitmap.wrapHardwareBuffer(hb, result.colorSpace)
                            sw = hw?.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                            if (sw != null && sw.width > 16 && sw.height > 16) {
                                val y = (sw.height * 0.008f).toInt().coerceIn(2, 14)
                                val xs = intArrayOf(
                                    (sw.width * 0.04f).toInt(),
                                    (sw.width * 0.14f).toInt(),
                                    (sw.width * 0.28f).toInt(),
                                    (sw.width * 0.36f).toInt(),
                                    (sw.width * 0.64f).toInt(),
                                    (sw.width * 0.72f).toInt(),
                                    (sw.width * 0.86f).toInt(),
                                    (sw.width * 0.96f).toInt(),
                                )
                                val buckets = HashMap<Int, Pair<Int, Int>>() // bucketKey -> (count, representativeColor)
                                for (x in xs) {
                                    val px = sw.getPixel(x.coerceIn(0, sw.width - 1), y)
                                    val r = (android.graphics.Color.red(px) / 16) * 16
                                    val g = (android.graphics.Color.green(px) / 16) * 16
                                    val b = (android.graphics.Color.blue(px) / 16) * 16
                                    val key = (r shl 16) or (g shl 8) or b
                                    val prev = buckets[key]
                                    buckets[key] = if (prev == null) 1 to (0xFF000000.toInt() or (px and 0x00FFFFFF))
                                    else (prev.first + 1) to prev.second
                                }
                                buckets.values.maxByOrNull { it.first }?.second
                            } else null
                        } catch (_: Throwable) {
                            null
                        } finally {
                            try { sw?.recycle() } catch (_: Throwable) {}
                            try { hw?.recycle() } catch (_: Throwable) {}
                            try { hb.close() } catch (_: Throwable) {}
                        }
                        onResult(color)
                    }

                    override fun onFailure(errorCode: Int) {
                        onResult(null)
                    }
                },
            )
        } catch (_: Throwable) {
            onResult(null)
        }
    }

    private fun cleanup() {
        running = false
        try { prefs.sp.unregisterOnSharedPreferenceChangeListener(prefListener) } catch (_: Exception) {}
        scope?.cancel(); scope = null
        monitor?.stop(); monitor = null
        overlay?.detach(); overlay = null
    }

    companion object {
        @Volatile var running = false
            private set
    }
}
