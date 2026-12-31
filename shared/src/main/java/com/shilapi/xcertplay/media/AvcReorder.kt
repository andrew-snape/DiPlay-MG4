package com.shilapi.xcertplay.media

/**
 * Whether an H.264 stream says it never reorders pictures.
 *
 * MediaTek's decoder holds pictures back in case later ones belong before them. When the stream
 * rules that out it can be told not to (`enableDecNoReorder`), which cut decode delay from about
 * 45 ms to 5 ms in MG4Play (Skittle6938/MG4Link). Anything unreadable or unclear is "no".
 */
internal object AvcReorder {
    /** [sps] is one sequence parameter set NAL unit, without a start code. */
    fun provesNone(sps: ByteArray): Boolean = try {
        parse(sps)
    } catch (_: Exception) {
        false
    }

    private fun parse(sps: ByteArray): Boolean {
        if (sps.size < 4 || (sps[0].toInt() and 0x1f) != NAL_SPS) return false
        val bits = BitReader(removeEmulation(sps, 1))
        val profile = bits.u(8)
        bits.u(16) // constraint flags and level
        bits.ue() // id
        if (profile in HIGH_PROFILES) {
            if (bits.ue() == 3) bits.u(1)
            bits.ue()
            bits.ue()
            bits.u(1)
            // Scaling lists: none of CarPlay's streams use them, so don't guess past one.
            if (bits.u(1) == 1) return false
        }
        bits.ue() // log2_max_frame_num
        val orderType = bits.ue()
        when (orderType) {
            0 -> bits.ue()
            1 -> {
                bits.u(1)
                bits.ue()
                bits.ue()
                repeat(bits.ue().also { require(it <= 255) }) { bits.ue() }
            }
            2 -> Unit
            else -> return false
        }
        bits.ue() // max_num_ref_frames
        bits.u(1)
        bits.ue()
        bits.ue()
        if (bits.u(1) == 0) bits.u(1) // frame_mbs_only, else mb_adaptive
        bits.u(1)
        if (bits.u(1) == 1) repeat(4) { bits.ue() } // cropping
        val stated = if (bits.u(1) == 1) reorderFromVui(bits) else null
        // Baseline has no B pictures, and order type 2 means output order is decode order.
        return if (stated != null) stated == 0 else profile == BASELINE || orderType == 2
    }

    /** max_num_reorder_frames, or null when the stream doesn't state it. */
    private fun reorderFromVui(bits: BitReader): Int? {
        if (bits.u(1) == 1 && bits.u(8) == 255) bits.u(32) // aspect ratio
        if (bits.u(1) == 1) bits.u(1) // overscan
        if (bits.u(1) == 1) { // video signal type
            bits.u(4)
            if (bits.u(1) == 1) bits.u(24)
        }
        if (bits.u(1) == 1) { // chroma location
            bits.ue()
            bits.ue()
        }
        if (bits.u(1) == 1) { // timing
            bits.u(32)
            bits.u(32)
            bits.u(1)
        }
        val nal = bits.u(1) == 1
        if (nal) skipHrd(bits)
        val vcl = bits.u(1) == 1
        if (vcl) skipHrd(bits)
        if (nal || vcl) bits.u(1)
        bits.u(1) // pic_struct
        if (bits.u(1) == 0) return null
        bits.u(1)
        repeat(4) { bits.ue() }
        return bits.ue()
    }

    private fun skipHrd(bits: BitReader) {
        val count = bits.ue() + 1
        require(count <= 32)
        bits.u(8)
        repeat(count) {
            bits.ue()
            bits.ue()
            bits.u(1)
        }
        bits.u(20)
    }

    /** Drops the 0x03 that H.264 puts after two zero bytes. */
    private fun removeEmulation(data: ByteArray, from: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream(data.size)
        var zeros = 0
        for (index in from until data.size) {
            val value = data[index].toInt() and 0xff
            if (zeros >= 2 && value == 3) {
                zeros = 0
                continue
            }
            zeros = if (value == 0) zeros + 1 else 0
            out.write(value)
        }
        return out.toByteArray()
    }

    /** Throws past the end, which [provesNone] turns into "no". */
    private class BitReader(private val data: ByteArray) {
        private var position = 0

        fun u(count: Int): Int {
            var value = 0
            repeat(count) {
                value = (value shl 1) or ((data[position ushr 3].toInt() ushr (7 - (position and 7))) and 1)
                position++
            }
            return value
        }

        fun ue(): Int {
            var zeros = 0
            while (u(1) == 0) require(++zeros < 31)
            return (1 shl zeros) - 1 + u(zeros)
        }
    }

    private const val NAL_SPS = 7
    private const val BASELINE = 66
    private val HIGH_PROFILES = setOf(100, 110, 122, 244, 44, 83, 86, 118, 128, 138, 139, 134, 135)
}
