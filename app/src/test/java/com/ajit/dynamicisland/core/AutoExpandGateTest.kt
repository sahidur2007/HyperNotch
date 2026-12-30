package com.ajit.dynamicisland.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoExpandGateTest {
    @Test fun sameKeyDebouncedWithinWindow() {
        val gate = AutoExpandGate(sameKeyDebounceMs = 6000, burstWindowMs = 12000)
        assertTrue(gate.shouldAutoExpand("n:1", "com.app", isMessage = false, isCall = false, nowMs = 1000))
        assertFalse(gate.shouldAutoExpand("n:1", "com.app", isMessage = false, isCall = false, nowMs = 3000))
        assertTrue(gate.shouldAutoExpand("n:1", "com.app", isMessage = false, isCall = false, nowMs = 7500))
    }

    @Test fun messageBurstFromSameAppStaysCompactAfterFirst() {
        val gate = AutoExpandGate(sameKeyDebounceMs = 6000, burstWindowMs = 12000)
        assertTrue(gate.shouldAutoExpand("n:1", "com.whatsapp", isMessage = true, isCall = false, nowMs = 1000))
        assertFalse(gate.shouldAutoExpand("n:2", "com.whatsapp", isMessage = true, isCall = false, nowMs = 4000))
        assertTrue(gate.shouldAutoExpand("n:3", "org.telegram", isMessage = true, isCall = false, nowMs = 5000))
        assertTrue(gate.shouldAutoExpand("n:4", "com.whatsapp", isMessage = true, isCall = false, nowMs = 20000))
    }

    @Test fun callsAlwaysBypassAntiSpam() {
        val gate = AutoExpandGate(sameKeyDebounceMs = 6000, burstWindowMs = 12000)
        assertTrue(gate.shouldAutoExpand("n:call", "com.whatsapp", isMessage = false, isCall = true, nowMs = 1000))
        assertTrue(gate.shouldAutoExpand("n:call", "com.whatsapp", isMessage = false, isCall = true, nowMs = 1500))
    }
}
