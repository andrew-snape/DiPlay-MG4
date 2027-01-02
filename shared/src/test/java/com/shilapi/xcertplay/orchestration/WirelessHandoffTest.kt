package com.shilapi.xcertplay.orchestration

import java.io.IOException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WirelessHandoffTest {
    @Test
    fun activeTunnelKeepsHandoffAliveAfterBluetoothBootstrapCloses() {
        assertTrue(
            isWirelessHandoffInProgress(
                handoffRequested = false,
                tunnelActive = true,
                sessionActive = true,
            ),
        )
    }

    @Test
    fun ordinaryBootstrapLossStillFailsWithoutHandoffState() {
        assertFalse(
            isWirelessHandoffInProgress(
                handoffRequested = false,
                tunnelActive = false,
                sessionActive = false,
            ),
        )
    }

    @Test
    fun bluetoothClosingKeepsCarPlayOnlyOnceTheSessionIsUp() {
        val closed = IOException("iAP2 link ended")
        assertTrue(isRfcommEofAfterAirPlaySession(closed, sessionActive = true, frameRendered = false))
        assertTrue(isRfcommEofAfterAirPlaySession(closed, sessionActive = false, frameRendered = true))
        assertFalse(isRfcommEofAfterAirPlaySession(closed, sessionActive = false, frameRendered = false))
        assertFalse(isRfcommEofAfterAirPlaySession(IOException("authentication failed"), sessionActive = true, frameRendered = true))
        assertFalse(isRfcommEofAfterAirPlaySession(IllegalStateException("iAP2 link ended"), sessionActive = true, frameRendered = true))
    }
}
