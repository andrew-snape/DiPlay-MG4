package com.shilapi.xcertplay.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CarPropertiesValueTest {
    @Suppress("unused")
    class Holder(private val status: Int, private val value: Any?) {
        fun getStatus() = status
        fun getValue() = value
    }

    @Test fun aBareNumberIsTheValue() = assertEquals(6, CarProperties.value(6))

    @Test fun aHolderCountsOnlyWhileAvailable() {
        assertEquals(6, CarProperties.value(Holder(0, 6)))
        assertNull(CarProperties.value(Holder(1, 6)))
        assertNull(CarProperties.value(null))
    }
}
