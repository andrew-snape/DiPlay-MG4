package com.shilapi.xcertplay.transport

import java.io.ByteArrayOutputStream

/**
 * Receives the files the iPhone sends on the iAP2 file transfer session (album artwork).
 *
 * Each payload is a transfer id, a type byte, then data. The iPhone sends Setup with the size, we
 * answer Start, it sends the data in pieces, and we answer Success or Failure. The message types
 * were read from MG4Play (Skittle6938/MG4Link). Not thread safe: only the link thread calls it.
 */
class Iap2FileReceiver(
    private val maximumBytes: Int = 2 * 1024 * 1024,
    /** A finished file. [bytes] is null when a transfer starts or is empty: ids are reused, so any older file under this id is out of date. */
    private val onFile: (id: Int, bytes: ByteArray?) -> Unit,
) {
    private class Transfer(val size: Int) {
        val data = ByteArrayOutputStream(size)
    }

    private val transfers = LinkedHashMap<Int, Transfer>()

    /** Handles one session payload and returns what to send back, if anything. */
    fun accept(payload: ByteArray): ByteArray? {
        if (payload.size < HEADER_BYTES) return null
        val id = payload[0].toInt() and 0xff
        return when (val type = payload[1].toInt() and 0xff) {
            SETUP -> setup(id, payload)
            FIRST_DATA, DATA, LAST_DATA, ONLY_DATA -> data(id, type, payload)
            CANCEL, FAILURE -> {
                transfers.remove(id)
                null
            }
            else -> null
        }
    }

    private fun setup(id: Int, payload: ByteArray): ByteArray? {
        transfers.remove(id)
        onFile(id, null)
        if (payload.size < HEADER_BYTES + Long.SIZE_BYTES) return reply(id, FAILURE)
        var size = 0L
        for (index in 0 until Long.SIZE_BYTES) {
            size = (size shl 8) or (payload[HEADER_BYTES + index].toLong() and 0xff)
        }
        // Empty (no picture) or too big: nothing to fetch.
        if (size !in 1..maximumBytes.toLong()) return reply(id, CANCEL)
        if (transfers.size >= MAX_TRANSFERS) transfers.remove(transfers.keys.first())
        transfers[id] = Transfer(size.toInt())
        return reply(id, START)
    }

    private fun data(id: Int, type: Int, payload: ByteArray): ByteArray? {
        // Data for a transfer we refused or gave up on: nothing to answer.
        val transfer = transfers[id] ?: return null
        if (type == FIRST_DATA || type == ONLY_DATA) transfer.data.reset()
        val count = payload.size - HEADER_BYTES
        if (count > transfer.size - transfer.data.size()) {
            transfers.remove(id)
            return reply(id, FAILURE)
        }
        transfer.data.write(payload, HEADER_BYTES, count)
        if (type != LAST_DATA && type != ONLY_DATA) return null
        transfers.remove(id)
        if (transfer.data.size() != transfer.size) return reply(id, FAILURE)
        onFile(id, transfer.data.toByteArray())
        return reply(id, SUCCESS)
    }

    private fun reply(id: Int, type: Int) = byteArrayOf(id.toByte(), type.toByte())

    private companion object {
        const val HEADER_BYTES = 2
        const val MAX_TRANSFERS = 8
        const val DATA = 0x00
        const val START = 0x01
        const val SETUP = 0x04
        const val CANCEL = 0x08
        const val SUCCESS = 0x10
        const val FAILURE = 0x20
        const val LAST_DATA = 0x40
        const val FIRST_DATA = 0x80
        const val ONLY_DATA = 0xc0
    }
}
