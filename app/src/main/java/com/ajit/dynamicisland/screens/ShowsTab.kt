package com.ajit.dynamicisland.screens

import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.ajit.dynamicisland.core.Prefs
import com.ajit.dynamicisland.ui.hig.Hig

/** Middle tab: choose what appears in the island, including the built-in Charging information pill. */
class ShowsTab(private val a: AppCompatActivity, private val hig: Hig) : Tab {
    private val prefs = Prefs(a)
    private val page = hig.page("What shows")
    override val root: View get() = page.root
    private val dynamic = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }

    init { page.column.addView(dynamic, hig.mp()) }

    override fun refresh() {
        dynamic.removeAllViews()
        val ch = hig.section(dynamic, "Charging")
        sw(ch, "Charging information", Prefs.F_CHARGING, true, "Green circling energy ring around camera while charging (tap for %, watts, temp & ETA)")

        val s = hig.section(dynamic, "Show in the island")
        sw(s, "Messages and quick reply", Prefs.F_MESSAGES, true)
        sw(s, "Now playing", Prefs.F_MEDIA, true, "Any music or video app")
        sw(s, "Calls", Prefs.F_CALLS, true, "Phone, WhatsApp, Telegram…")
        sw(s, "Timers and stopwatches", Prefs.F_TIMERS, true)
        sw(s, "Navigation", Prefs.F_NAV, true)
        sw(s, "Downloads, deliveries, uploads", Prefs.F_PROGRESS, true)
        sw(s, "Live scores, rides, Live Updates", Prefs.F_LIVE, true)
        sw(s, "Payment confirmations", Prefs.F_PAYMENTS, true)
        sw(s, "Screen and voice recording", Prefs.F_RECORDING, true)
        sw(s, "Every other notification", Prefs.F_ALL, true)

        val sys = hig.section(dynamic, "System")
        sw(sys, "Silent, Bluetooth, flashlight", Prefs.F_SYSTEM, true)
        sw(sys, "Internet lost and back, hotspot, NFC", Prefs.CONNECTIVITY, true)
        sw(sys, "Camera and microphone in-use dots", Prefs.F_PRIVACY_DOTS, true)
        sw(sys, "Unlock animation", Prefs.UNLOCK_ANIM, true)
    }

    private fun sw(sec: Hig.Section, title: String, key: String, def: Boolean, sub: String? = null) {
        sec.add(hig.toggle(title, prefs.sp.getBoolean(key, def), sub) { on ->
            prefs.set(key, on)
        })
    }
}
