package com.shilapi.xcertplay.network

import com.shilapi.xcertplay.orchestration.ManualHotspotBand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Car5GhzHotspotTest {
    private fun channel(band: ManualHotspotBand, saved: Int, stored: Int) =
        Car5GhzHotspot.channelFor(Car5GhzRequest(band, saved), stored)

    @Test fun picksAChannelThatMatchesTheSavedDetails() {
        assertEquals(36, channel(ManualHotspotBand.AUTO, 0, 7))
        assertEquals(44, channel(ManualHotspotBand.AUTO, 0, 44))
        assertEquals(48, channel(ManualHotspotBand.GHZ_5, 48, 36))
    }

    @Test fun staysOutWhenTheSavedDetailsAskForSomethingElse() {
        assertNull(channel(ManualHotspotBand.GHZ_2_4, 0, 36))
        assertNull(channel(ManualHotspotBand.AUTO, 6, 36))
        assertNull(channel(ManualHotspotBand.GHZ_5, 149, 36))
    }

    @Test fun restartsOnlyARunningHotspotThatIsNotRightYet() {
        assertFalse(Car5GhzHotspot.needsRestart(up = false, wifiOn = true, band = 0, channel = 7, target = 36))
        assertFalse(Car5GhzHotspot.needsRestart(up = true, wifiOn = false, band = 1, channel = 36, target = 36))
        assertTrue(Car5GhzHotspot.needsRestart(up = true, wifiOn = true, band = 1, channel = 36, target = 36))
        assertTrue(Car5GhzHotspot.needsRestart(up = true, wifiOn = false, band = 0, channel = 7, target = 36))
        assertTrue(Car5GhzHotspot.needsRestart(up = true, wifiOn = false, band = 1, channel = 0, target = 36))
    }
}
