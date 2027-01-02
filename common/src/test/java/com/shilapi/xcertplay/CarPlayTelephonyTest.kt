package com.shilapi.xcertplay

import com.shilapi.xcertplay.airplay.AirPlayHid
import com.shilapi.xcertplay.media.CarPlayCall
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarPlayTelephonyTest {
    @Test
    fun decliningARingingCallNeverPressesTheHookSwitchWhichWouldAnswerIt() {
        assertEquals(AirPlayHid.TELEPHONY_DROP, CarCallButton.end(CarPlayCall.STATUS_RINGING))
        assertEquals(AirPlayHid.TELEPHONY_HOOK_SWITCH, CarCallButton.end(CarPlayCall.STATUS_ACTIVE))
        assertEquals(AirPlayHid.TELEPHONY_HOOK_SWITCH, CarCallButton.end(CarPlayCall.STATUS_SENDING))
    }

    @Test
    fun onlyARingingCallIsAnswered() {
        assertEquals(AirPlayHid.TELEPHONY_HOOK_SWITCH, CarCallButton.answer(CarPlayCall.STATUS_RINGING))
        assertNull(CarCallButton.answer(CarPlayCall.STATUS_ACTIVE))
    }

    @Test
    fun oneWheelPressSeenTwiceCountsOnce() {
        var now = 10_000L
        val guard = CallPressGuard { now }
        assertTrue(guard.allow(CallPressGuard.Source.WHEEL))
        now += 200
        assertFalse(guard.allow(CallPressGuard.Source.CAR))
        // A second press of the wheel is deliberate.
        assertTrue(guard.allow(CallPressGuard.Source.WHEEL))
        now += CallPressGuard.WINDOW_MILLIS
        assertTrue(guard.allow(CallPressGuard.Source.CAR))
        now += 200
        assertFalse(guard.allow(CallPressGuard.Source.WHEEL))
    }
}
