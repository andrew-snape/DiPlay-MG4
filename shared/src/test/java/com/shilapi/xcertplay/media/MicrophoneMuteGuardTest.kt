package com.shilapi.xcertplay.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MicrophoneMuteGuardTest {
    private var muted = true
    private val lines = mutableListOf<String>()
    private val guard = MicrophoneMuteGuard({ muted }, { muted = it }, { lines += it })

    @Test fun opensAMutedMicrophoneUntilTheLastUserIsDone() {
        guard.acquire("call")
        assertFalse(muted)
        guard.acquire("siri")
        guard.release("call")
        assertFalse(muted)
        guard.release("siri")
        assertTrue(muted)
        assertEquals(2, lines.size)
    }

    @Test fun leavesAnOpenMicrophoneAlone() {
        muted = false
        guard.acquire("call")
        guard.release("call")
        assertFalse(muted)
        assertTrue(lines.isEmpty())
    }

    @Test fun sessionEndPutsTheMuteBackOnce() {
        guard.acquire("call")
        guard.releaseAll()
        guard.release("call")
        assertTrue(muted)
        assertEquals(2, lines.size)
    }
}
