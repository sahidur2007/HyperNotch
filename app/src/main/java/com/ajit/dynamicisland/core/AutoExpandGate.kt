package com.ajit.dynamicisland.core

/**
 * Pure-Kotlin anti-spam gate for auto-expanding peeks (inspired by ColorIsland's AutoExpandRules):
 * - Incoming calls always expand immediately.
 * - The same activity id never re-expands within [SAME_KEY_DEBOUNCE_MS].
 * - Rapid back-to-back messages from the same app only expand the first one; subsequent messages
 *   within [BURST_WINDOW_MS] stay compact inside the pill instead of hijacking the screen.
 */
class AutoExpandGate(
    private val sameKeyDebounceMs: Long = SAME_KEY_DEBOUNCE_MS,
    private val burstWindowMs: Long = BURST_WINDOW_MS,
) {
    private val lastByKey = HashMap<String, Long>()
    private val lastMsgByPkg = HashMap<String, Long>()

    @Synchronized
    fun shouldAutoExpand(
        id: String,
        pkg: String,
        isMessage: Boolean,
        isCall: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        if (isCall) {
            lastByKey[id] = nowMs
            return true
        }
        prune(nowMs)
        val prevKeyAt = lastByKey[id]
        if (prevKeyAt != null && nowMs - prevKeyAt < sameKeyDebounceMs) {
            return false
        }
        if (isMessage) {
            val prevMsgAt = lastMsgByPkg[pkg]
            if (prevMsgAt != null && nowMs - prevMsgAt < burstWindowMs) {
                lastMsgByPkg[pkg] = nowMs
                return false
            }
            lastMsgByPkg[pkg] = nowMs
        }
        lastByKey[id] = nowMs
        return true
    }

    private fun prune(nowMs: Long) {
        val cutoff = maxOf(sameKeyDebounceMs, burstWindowMs) * 2
        lastByKey.entries.removeAll { nowMs - it.value > cutoff }
        lastMsgByPkg.entries.removeAll { nowMs - it.value > cutoff }
    }

    companion object {
        const val SAME_KEY_DEBOUNCE_MS = 6_000L
        const val BURST_WINDOW_MS = 12_000L
    }
}
