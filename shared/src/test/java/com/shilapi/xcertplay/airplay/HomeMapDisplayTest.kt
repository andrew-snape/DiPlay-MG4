package com.shilapi.xcertplay.airplay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeMapDisplayTest {
    @Test fun offeredAtTheCardsSizeInWholeBlocks() {
        val config = HomeMapDisplay.config(301, 444)!!
        assertEquals(296 to 440, config.widthPixels to config.heightPixels)
        assertEquals("maps:/car/instrumentcluster/map", config.initialUrl)
    }

    @Test fun noMapForNoSizeOrAnOddOne() {
        assertNull(HomeMapDisplay.config(0, 0))
        assertNull(HomeMapDisplay.config(300, 40))
        assertNull(HomeMapDisplay.config(-300, 300))
        assertNull(HomeMapDisplay.config(4000, 300))
    }
}
