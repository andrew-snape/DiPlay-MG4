package com.shilapi.xcertplay.media

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MicrophoneFrameQueueTest {
    private fun frame(value: Int) = byteArrayOf(value.toByte())

    @Test fun keepsOrderAndItsOwnCopy() {
        val queue = MicrophoneFrameQueue(3)
        val buffer = frame(1)
        queue.offer(buffer)
        buffer[0] = 2 // the capture thread reuses its buffer
        queue.offer(buffer)
        assertEquals(1, queue.take()!![0].toInt())
        assertEquals(2, queue.take()!![0].toInt())
        assertEquals(0, queue.takeDropped())
    }

    @Test fun aStalledSenderLosesTheOldestFramesAndSaysHowMany() {
        val queue = MicrophoneFrameQueue(3)
        (1..5).forEach { queue.offer(frame(it)) }
        assertEquals(2, queue.takeDropped())
        assertEquals(0, queue.takeDropped())
        assertEquals(3, queue.takeDeepest())
        assertEquals(listOf(3, 4, 5), List(3) { queue.take()!![0].toInt() })
        assertEquals(3, queue.takeDeepest())
        assertEquals(0, queue.takeDeepest())
    }

    @Test fun closeWakesAWaitingSender() {
        val queue = MicrophoneFrameQueue(3)
        val ended = CountDownLatch(1)
        thread(isDaemon = true) {
            assertNull(queue.take())
            ended.countDown()
        }
        Thread.sleep(50)
        queue.close()
        assertTrue(ended.await(2, TimeUnit.SECONDS))
        queue.offer(frame(1))
        assertNull(queue.take())
    }

    @Test fun holdsAboutFourTenthsOfASecond() {
        assertEquals(20, MicrophoneFrameQueue.capacityFor(20))
        assertEquals(4, MicrophoneFrameQueue.capacityFor(200))
        assertEquals(50, MicrophoneFrameQueue.capacityFor(0))
    }
}
