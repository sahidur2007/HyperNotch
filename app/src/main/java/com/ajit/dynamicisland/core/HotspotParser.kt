package com.ajit.dynamicisland.core

/**
 * Pure-Kotlin helper for parsing connected hotspot device counts from system hotspot
 * notifications, vendor broadcasts, or `/proc/net/arp`, and formatting display labels.
 */
object HotspotParser {
    private val HOTSPOT_KEYWORDS = Regex("(?i)\\b(hotspot|tether|tethering|ap\\s+mode|wi-?fi\\s+sharing|mobile\\s+ap)\\b")
    private val NO_DEVICES = Regex("(?i)\\b(no|zero|none)\\s+(devices?|clients?|users?)\\s*(connected|joined)?\\b")
    private val COUNT_BEFORE_WORD = Regex("(?i)\\b(\\d{1,3})\\s*(?:of\\s*\\d{1,3}\\s*)?(devices?|clients?|users?|connected|joined)\\b")
    private val COUNT_RATIO = Regex("(?i)\\b(\\d{1,3})\\s*/\\s*\\d{1,3}\\s*(devices?|clients?|users?)?\\b")
    private val COUNT_AFTER_LABEL = Regex("(?i)\\b(connected|devices?|clients?|users?)\\s*[:\\-]\\s*(\\d{1,3})\\b")

    private val HOTSPOT_PKGS = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.miui.securitycenter",
        "com.xiaomi.misettings",
        "com.oplus.wirelesssettings",
        "com.coloros.wirelesssettings",
        "com.oneplus.wirelesssettings",
        "com.samsung.android.settings",
        "com.samsung.android.mcfds",
        "com.vivo.settings",
    )

    private val AP_IFACE_PREFIXES = listOf("ap", "swlan", "softap", "wlan", "rndis", "tether")

    fun looksLikeHotspotNotification(pkg: String, title: CharSequence?, text: CharSequence?): Boolean {
        val combined = "${title ?: ""} ${text ?: ""}"
        if (combined.isBlank()) return false
        val hasKeyword = HOTSPOT_KEYWORDS.containsMatchIn(combined)
        return if (pkg in HOTSPOT_PKGS) hasKeyword else hasKeyword && (COUNT_BEFORE_WORD.containsMatchIn(combined) || NO_DEVICES.containsMatchIn(combined))
    }

    /** Returns the connected device count, or null if the text doesn't clearly specify one. */
    fun extractDeviceCount(text: CharSequence?): Int? {
        if (text.isNullOrBlank()) return null
        val s = text.toString()
        if (NO_DEVICES.containsMatchIn(s)) return 0
        COUNT_AFTER_LABEL.find(s)?.groupValues?.getOrNull(2)?.toIntOrNull()?.let { return it.coerceIn(0, 99) }
        COUNT_BEFORE_WORD.find(s)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it.coerceIn(0, 99) }
        COUNT_RATIO.find(s)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { return it.coerceIn(0, 99) }
        return null
    }

    /** Best-effort parse of `/proc/net/arp` lines (returns 0+ active hotspot clients). */
    fun countArpClients(arpContent: String): Int {
        var count = 0
        for (line in arpContent.lineSequence().drop(1)) {
            val cols = line.trim().split(Regex("\\s+"))
            if (cols.size < 6) continue
            val flags = cols[2]
            val mac = cols[3]
            val iface = cols[5].lowercase()
            if (flags == "0x0" || mac == "00:00:00:00:00:00") continue
            if (AP_IFACE_PREFIXES.any { iface.startsWith(it) } && !iface.startsWith("wlan0")) {
                count++
            }
        }
        return count
    }

    fun compactLabel(count: Int?): String = when {
        count == null -> "On"
        count <= 0 -> "0"
        else -> "$count"
    }

    fun expandedSubtitle(count: Int?): String = when {
        count == null -> "Active · Sharing your mobile data"
        count <= 0 -> "No devices connected"
        count == 1 -> "1 device connected"
        else -> "$count devices connected"
    }
}
