package com.shilapi.xcertplay.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallEchoRuleTest {
    private fun rule(enabled: Boolean = true, telephony: Boolean = true, channels: Int = 1, carMic: Boolean, fellBack: Boolean) =
        CallEchoRule.needsSuppressor(enabled, telephony, channels, carMic, fellBack)

    @Test
    fun theCarsCancellerIsLeftAloneWhileBothItsPathsAreInUse() = assertFalse(rule(carMic = true, fellBack = false))

    @Test
    fun eitherPathFallingBackTurnsTheSuppressorOn() {
        assertTrue(rule(carMic = true, fellBack = true))
        assertTrue(rule(carMic = false, fellBack = false))
    }

    @Test
    fun neverForSiriOrWhenSwitchedOff() {
        assertFalse(rule(telephony = false, carMic = false, fellBack = true))
        assertFalse(rule(enabled = false, carMic = false, fellBack = true))
    }
}
