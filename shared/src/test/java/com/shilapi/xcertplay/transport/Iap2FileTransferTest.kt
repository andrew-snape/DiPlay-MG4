package com.shilapi.xcertplay.transport

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Iap2FileTransferTest {
    private val files = mutableListOf<Pair<Int, List<Byte>?>>()
    private val receiver = Iap2FileReceiver(maximumBytes = 100) { id, bytes -> files += id to bytes?.toList() }

    private fun message(type: Int, vararg data: Int) =
        byteArrayOf(130.toByte(), type.toByte()) + data.map { it.toByte() }.toByteArray()

    private fun setup(size: Int) = message(0x04, 0, 0, 0, 0, 0, 0, 0, size)

    private fun answer(type: Int) = byteArrayOf(130.toByte(), type.toByte())

    @Test fun joinsTheDataPieces() {
        assertArrayEquals(answer(0x01), receiver.accept(setup(5)))
        assertNull(receiver.accept(message(0x80, 1, 2)))
        assertNull(receiver.accept(message(0x00, 3, 4)))
        assertArrayEquals(answer(0x10), receiver.accept(message(0x40, 5)))
        assertEquals(listOf(130 to null, 130 to listOf<Byte>(1, 2, 3, 4, 5)), files)
    }

    @Test fun takesAFileInOnePiece() {
        receiver.accept(setup(2))
        assertArrayEquals(answer(0x10), receiver.accept(message(0xc0, 7, 8)))
        assertEquals(listOf<Byte>(7, 8), files.last().second)
    }

    @Test fun refusesEmptyHugeShortAndOverlongFiles() {
        assertArrayEquals(answer(0x08), receiver.accept(setup(0)))
        assertArrayEquals(answer(0x08), receiver.accept(setup(101)))
        receiver.accept(setup(3))
        assertArrayEquals(answer(0x20), receiver.accept(message(0x40, 1)))
        receiver.accept(setup(1))
        assertArrayEquals(answer(0x20), receiver.accept(message(0x40, 1, 2)))
        assertTrue(files.all { it.second == null })
    }

    @Test fun ignoresDataItDidNotAskForAndCancelledTransfers() {
        assertNull(receiver.accept(message(0x40, 1)))
        receiver.accept(setup(1))
        assertNull(receiver.accept(message(0x08)))
        assertNull(receiver.accept(message(0x40, 1)))
        assertNull(receiver.accept(byteArrayOf(1)))
        assertTrue(files.all { it.second == null })
    }

    @Test fun linkCarriesFileTransfersBesideControlMessages() {
        val car = Iap2LinkEngine(Iap2LinkConfig(maxOutgoing = 4, controlSessionVersion = 2, zeroAcknowledgements = true))
        val phone = Iap2LinkEngine(Iap2LinkConfig(maxOutgoing = 4, controlSessionVersion = 2, zeroAcknowledgements = true))
        fun exchange() = repeat(10) {
            car.takeOutput().let { phone.feed(it, 0) }
            phone.takeOutput().let { car.feed(it, 0) }
        }
        fun received(engine: Iap2LinkEngine) = generateSequence { engine.pollEvent() }
            .filterNot { it is Iap2LinkEngine.Event.Writable }.toList()
        car.start(wiredInitiator = true, nowMillis = 0)
        phone.start(wiredInitiator = false, nowMillis = 0)
        exchange()
        phone.sendFileTransfer(byteArrayOf(1, 2), 0)
        phone.sendControl(byteArrayOf(3), 0)
        car.sendFileTransfer(byteArrayOf(4), 0)
        exchange()
        val atCar = received(car)
        assertArrayEquals(byteArrayOf(1, 2), (atCar[0] as Iap2LinkEngine.Event.FileTransfer).bytes)
        assertArrayEquals(byteArrayOf(3), (atCar[1] as Iap2LinkEngine.Event.Control).bytes)
        assertArrayEquals(byteArrayOf(4), (received(phone).single() as Iap2LinkEngine.Event.FileTransfer).bytes)
    }
}
