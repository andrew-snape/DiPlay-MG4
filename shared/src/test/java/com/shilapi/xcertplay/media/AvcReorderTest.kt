package com.shilapi.xcertplay.media

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The parameter sets are from real 1920x720 x264 streams. */
class AvcReorderTest {
    private fun bytes(hex: String) = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private val highNoB = bytes("6764002aacb200f00b760220000003002000000f01e30649")
    private val highTwoB = bytes("6764002aacd9407805bb0110000003001000000780f1831960")
    private val baseline = bytes("6742c02ad9007805bb0110000003001000000780f1832480")

    @Test fun acceptsStreamsThatRuleReorderingOut() {
        assertTrue(AvcReorder.provesNone(highNoB))
        assertTrue(AvcReorder.provesNone(baseline))
    }

    @Test fun refusesReorderingAndAnythingUnclear() {
        assertFalse(AvcReorder.provesNone(highTwoB))
        assertFalse(AvcReorder.provesNone(ByteArray(0)))
        assertFalse(AvcReorder.provesNone(highNoB.copyOf(8)))
        assertFalse(AvcReorder.provesNone(highNoB.also { it[0] = 0x68 }))
    }
}
