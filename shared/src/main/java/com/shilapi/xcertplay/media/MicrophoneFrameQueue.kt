package com.shilapi.xcertplay.media

/**
 * Hands microphone frames from the capture thread to the encode/send thread.
 *
 * A slow Opus encode on the capture thread leaves the recorder unread, and Android then throws the
 * oldest audio away without telling anyone (MG4Play measured about 30% of a call lost that way on
 * an MG4). With this queue the recorder is always read. If the encoder falls behind for longer
 * than the queue holds, the oldest frame goes, so the caller hears a short gap and not a growing
 * delay, and [takeDropped] puts the loss in the log.
 */
internal class MicrophoneFrameQueue(private val capacity: Int) {
    private val lock = Object()
    private val frames = ArrayDeque<ByteArray>()
    private var closed = false
    private var dropped = 0
    private var deepest = 0

    init {
        require(capacity > 0)
    }

    /** Copies [frame] in; never blocks. */
    fun offer(frame: ByteArray) = synchronized(lock) {
        if (closed) return
        if (frames.size == capacity) {
            frames.removeFirst()
            dropped++
        }
        frames.addLast(frame.copyOf())
        deepest = maxOf(deepest, frames.size)
        lock.notifyAll()
    }

    /** Waits for the next frame; null once the queue is closed. */
    fun take(): ByteArray? = synchronized(lock) {
        while (frames.isEmpty() && !closed) lock.wait()
        if (closed) null else frames.removeFirst()
    }

    /** Ends [take] at once; frames still waiting are not sent. */
    fun close() = synchronized(lock) {
        closed = true
        frames.clear()
        lock.notifyAll()
    }

    /** Frames dropped since the last call. */
    fun takeDropped(): Int = synchronized(lock) { dropped.also { dropped = 0 } }

    /** The deepest the queue got since the last call. */
    fun takeDeepest(): Int = synchronized(lock) { deepest.also { deepest = frames.size } }

    companion object {
        private const val HOLD_MILLIS = 400

        /** Room for about 0.4 s of audio. */
        fun capacityFor(frameMillis: Int): Int = (HOLD_MILLIS / frameMillis.coerceAtLeast(1)).coerceIn(4, 50)
    }
}
