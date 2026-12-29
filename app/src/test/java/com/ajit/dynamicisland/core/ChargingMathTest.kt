package com.ajit.dynamicisland.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ChargingMathTest {
    @Test
    fun normalizesCurrentUnitsAndSign() {
        assertEquals(3200.0, ChargingMath.normalizeCurrentMa(3_200_000L), 0.01)
        assertEquals(3200.0, ChargingMath.normalizeCurrentMa(-3_200_000L), 0.01)
        assertEquals(2100.0, ChargingMath.normalizeCurrentMa(-2100L), 0.01)
        assertEquals(0.0, ChargingMath.normalizeCurrentMa(Long.MIN_VALUE), 0.01)
    }

    @Test
    fun computesAndFormatsWatts() {
        assertEquals(18.0, ChargingMath.computeWatts(4000, 4500.0), 0.01)
        assertEquals("18.0W", ChargingMath.formatWatts(18.0))
        assertEquals("120W", ChargingMath.formatWatts(120.2))
        assertEquals("0W", ChargingMath.formatWatts(0.02))
    }

    @Test
    fun formatsEta() {
        assertEquals("1h 20m left", ChargingMath.formatEta(80))
        assertEquals("12m left", ChargingMath.formatEta(12))
        assertEquals(null, ChargingMath.formatEta(0))
    }
}
