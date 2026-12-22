package com.shilapi.xcertplay.network

import org.junit.Assert.assertEquals
import org.junit.Test

class CarHotspotStartTest {
    @Test fun alreadyRunningOrHiddenStateDoesNotRequestTethering() {
        for (initial in listOf(true, null)) {
            assertEquals(initial, awaitHotspot({ initial }, { error("unexpected start") }, { false }, { error("wait") }))
        }
    }

    @Test fun slowStartWaitsForEnabledAndOnlyRequestsOnce() {
        var requests = 0
        var polls = 0
        val result = awaitHotspot({ polls >= 10 }, { requests++; true }, { false }, { polls++ })
        assertEquals(true, result)
        assertEquals(10, polls)
        assertEquals(1, requests)
    }

    @Test fun acceptedRequestCanStillTimeOut() {
        var polls = 0
        assertEquals(false, awaitHotspot({ false }, { true }, { false }, { polls++ }))
        assertEquals(48, polls)
    }

    @Test fun rejectionAndCancellationDoNotWaitForTimeout() {
        assertEquals(false, awaitHotspot({ false }, { false }, { false }, { error("wait") }))
        var polls = 0
        assertEquals(false, awaitHotspot({ false }, { true }, { polls == 1 }, { polls++ }))
        assertEquals(1, polls)
    }
}
