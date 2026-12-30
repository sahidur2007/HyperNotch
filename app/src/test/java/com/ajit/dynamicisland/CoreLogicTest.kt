package com.ajit.dynamicisland

import com.ajit.dynamicisland.core.PeekDedupe
import com.ajit.dynamicisland.core.inbox.Otp
import com.ajit.dynamicisland.core.tools.ToolCatalog
import com.ajit.dynamicisland.core.tools.ToolLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    // ---- OTP detection (real-world message shapes) ----
    @Test fun otpKeyThenCode() {
        assertEquals("482913", Otp.extract("482913 is your OTP for login. Do not share it with anyone."))
        assertEquals("4821", Otp.extract("Your verification code is 4821"))
        assertEquals("829114", Otp.extract("Use code 829-114 to sign in"))
        assertEquals("123456", Otp.extract("OTP: 123456. Valid for 10 mins - HDFC Bank"))
        assertEquals("907112", Otp.extract("Dear customer, 907112 is the OTP for your transaction of Rs 2,499"))
    }

    @Test fun otpIgnoresNonCodes() {
        assertNull(Otp.extract("Your order #4567 has been shipped"))
        assertNull(Otp.extract("Meeting at 10:30 tomorrow"))
        assertNull(Otp.extract("Paid ₹349 to Blinkit"))
        assertNull(Otp.extract(null))
    }

    // ---- Tool layout ----
    @Test fun layoutParsesDefaultAndDedupes() {
        assertEquals(ToolLayout.parse(ToolCatalog.DEFAULT), ToolLayout.parse(null))
        assertEquals(listOf("torch", "note"), ToolLayout.parse(" torch, note ,torch,, "))
    }

    @Test fun layoutPagesAndMove() {
        val ids = (1..10).map { "t$it" }
        assertEquals(listOf(6, 4), ToolLayout.pages(ids, 6).map { it.size })
        assertEquals(listOf(8, 2), ToolLayout.pages(ids, 20).map { it.size }) // clamped to 8
        assertEquals(listOf("b", "a", "c"), ToolLayout.move(listOf("a", "b", "c"), 0, 1))
        assertEquals(listOf("a", "b"), ToolLayout.move(listOf("a", "b"), 0, 5)) // out of range: unchanged
    }

    @Test fun catalogKnowsDefaults() {
        ToolLayout.parse(null).forEach { assertTrue("unknown default tool $it", ToolCatalog.isKnown(it)) }
        assertTrue(ToolCatalog.isKnown("app:com.whatsapp"))
    }

    // ---- Peek de-duplication ----
    @Test fun dedupeSignatureIgnoresCaseAndSpaces() {
        assertEquals(
            PeekDedupe.signature("com.whatsapp", " Priya ", "Dinner at 7?"),
            PeekDedupe.signature("com.whatsapp", "priya", "dinner at 7? "),
        )
    }

    // ---- Hotspot device-count parsing ----
    @Test fun hotspotExtractsCountsFromCommonRomFormats() {
        assertEquals(0, com.ajit.dynamicisland.core.HotspotParser.extractDeviceCount("No devices connected"))
        assertEquals(1, com.ajit.dynamicisland.core.HotspotParser.extractDeviceCount("1 device connected"))
        assertEquals(3, com.ajit.dynamicisland.core.HotspotParser.extractDeviceCount("Personal hotspot · 3 devices connected"))
        assertEquals(2, com.ajit.dynamicisland.core.HotspotParser.extractDeviceCount("Connected devices: 2"))
        assertEquals(4, com.ajit.dynamicisland.core.HotspotParser.extractDeviceCount("4/10 devices"))
        assertNull(com.ajit.dynamicisland.core.HotspotParser.extractDeviceCount("Hotspot is turned on"))
    }

    @Test fun hotspotDetectsSystemNotificationsAndFormatsLabels() {
        assertTrue(com.ajit.dynamicisland.core.HotspotParser.looksLikeHotspotNotification("com.android.settings", "Hotspot", "2 devices connected"))
        assertEquals("0", com.ajit.dynamicisland.core.HotspotParser.compactLabel(0))
        assertEquals("2", com.ajit.dynamicisland.core.HotspotParser.compactLabel(2))
        assertEquals("On", com.ajit.dynamicisland.core.HotspotParser.compactLabel(null))
        assertEquals("No devices connected", com.ajit.dynamicisland.core.HotspotParser.expandedSubtitle(0))
        assertEquals("1 device connected", com.ajit.dynamicisland.core.HotspotParser.expandedSubtitle(1))
        assertEquals("3 devices connected", com.ajit.dynamicisland.core.HotspotParser.expandedSubtitle(3))
    }

    @Test fun hotspotCountsArpClientsSafely() {
        val sample = """
            IP address       HW type     Flags       HW address            Mask     Device
            192.168.43.12    0x1         0x2         aa:bb:cc:dd:ee:01     *        ap0
            192.168.43.25    0x1         0x2         aa:bb:cc:dd:ee:02     *        swlan0
            192.168.43.30    0x1         0x0         00:00:00:00:00:00     *        ap0
            192.168.1.5      0x1         0x2         11:22:33:44:55:66     *        wlan0
        """.trimIndent()
        assertEquals(2, com.ajit.dynamicisland.core.HotspotParser.countArpClients(sample))
    }
}
