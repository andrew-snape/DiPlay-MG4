package com.shilapi.xcertplay.airplay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClusterMapDisplayTest {
    @Test fun sitsRightOfCentreAndFitsSmallScreens() {
        assertEquals(ClusterMapDisplay.Bounds(1042, 246, 260), ClusterMapDisplay.bounds(1920, 720))
        assertEquals(ClusterMapDisplay.Bounds(20, 0, 200), ClusterMapDisplay.bounds(240, 200))
    }

    @Test fun streamsAtTwiceTheShownSizeInWholeBlocks() {
        val config = ClusterMapDisplay.config(ClusterMapDisplay.bounds(1920, 720))
        assertEquals(520, config.widthPixels)
        assertEquals(520, config.heightPixels)
        assertEquals(0, ClusterMapDisplay.config(ClusterMapDisplay.Bounds(0, 0, 201)).widthPixels % 8)
    }

    @Test fun hiddenUnlessTheNavigationPageIsKnownToBeUp() {
        assertTrue(ClusterMapDisplay.visible(page = 1, gear = 4, screenOn = true))
        assertTrue(ClusterMapDisplay.visible(page = 1, gear = null, screenOn = true))
        assertFalse(ClusterMapDisplay.visible(page = null, gear = 4, screenOn = true))
        assertFalse(ClusterMapDisplay.visible(page = 2, gear = 4, screenOn = true))
        assertFalse(ClusterMapDisplay.visible(page = 1, gear = 2, screenOn = true))
        assertFalse(ClusterMapDisplay.visible(page = 1, gear = 4, screenOn = false))
    }
}
