package com.shilapi.xcertplay.airplay

import java.io.Closeable
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.security.SecureRandom
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [29], manifest = Config.NONE)
class CarPlayAudioStreamIsolationTest {
    @Test fun guidanceSetupAndMediaReplacementKeepTheOtherAudioStreamAlive() {
        val session = session()
        val engine = CarPlayMediaEngine(object : MediaSink {})
        try {
            assertNotNull(engine.onAudio(session, 100, setup("media")))
            val streams = streams(engine)
            val mediaKey = CarPlayMediaEngine.StreamKey(session, 100, "media")
            val firstMedia = streams[mediaKey]
            assertNotNull(engine.onAudio(session, 100, setup("default")))
            val guidanceKey = CarPlayMediaEngine.StreamKey(session, 100, "default")
            val guidance = streams[guidanceKey]
            assertSame(firstMedia, streams[mediaKey])
            assertEquals(2, streams.size)
            assertNotNull(engine.onAudio(session, 100, setup("MEDIA")))
            assertNotSame(firstMedia, streams[mediaKey])
            assertSame(guidance, streams[guidanceKey])
            assertEquals(2, streams.size)
        } finally {
            engine.onSessionClosed(session)
            session.close()
        }
    }

    @Test fun typeTeardownClosesEveryVariantButKeepsOtherTypes() {
        val stopped = mutableListOf<AudioStreamId>()
        val engine = CarPlayMediaEngine(object : MediaSink {
            override fun onAudioStopped(id: AudioStreamId) { stopped.add(id) }
        })
        val session = session()
        try {
            assertNotNull(engine.onAudio(session, 100, setup("media")))
            assertNotNull(engine.onAudio(session, 100, setup("default")))
            assertNotNull(engine.onAudio(session, 102, setup("media")))
            stopped.clear()
            engine.onTeardown(session, 100)
            assertEquals(setOf(AudioStreamId(100, "media"), AudioStreamId(100, "default")), stopped.toSet())
            assertEquals(setOf(CarPlayMediaEngine.StreamKey(session, 102, "media")), streams(engine).keys)
        } finally {
            engine.onSessionClosed(session)
            session.close()
        }
    }

    @Test fun noPlaybackStartsOnlyTheCurrentRecordingAndSessionCloseStopsIt() {
        val events = LinkedBlockingQueue<String>()
        val engine = CarPlayMediaEngine(object : MediaSink {
            override fun onMicrophoneStarted(id: AudioStreamId, config: MicrophoneConfig) {
                events.add("start ${id.audioType} ${config.port}")
            }
            override fun onMicrophoneStopped(id: AudioStreamId) {
                events.add("stop ${id.audioType}")
            }
        }, microphoneEnabled = true)
        val session = session()
        fun request(type: String, port: Int) = setup(type) + mapOf("audioFormat" to 0x4000L, "dataPort" to port)
        try {
            engine.onAudio(session, 100, request("telephony", 7000))
            engine.onAudio(session, 100, request("default", 7001))
            engine.onAudio(session, 100, request("default", 7002) + ("input" to false))
            engine.onAudio(session, 100, request("compatibility", 7003))
            assertEquals("start compatibility 7003", events.poll(3, TimeUnit.SECONDS))
            engine.onTeardown(session, 100)
            assertEquals("stop compatibility", events.poll())
            engine.onAudio(session, 100, request("speechRecognition", 7004))
            engine.onTeardown(session, 100)
            engine.onAudio(session, 100, request("default", 7005))
            assertEquals("start default 7005", events.poll(3, TimeUnit.SECONDS))
            engine.onSessionClosed(session)
            assertEquals("stop default", events.poll())
            assertTrue(events.isEmpty())
        } finally {
            engine.onSessionClosed(session)
            session.close()
        }
    }

    @Test fun sessionClosedDuringSetupNeverOpensTheMicrophone() {
        val started = LinkedBlockingQueue<String>()
        val engine = CarPlayMediaEngine(object : MediaSink {
            override fun onMicrophoneStarted(id: AudioStreamId, config: MicrophoneConfig) {
                started.add(id.audioType)
            }
        }, microphoneEnabled = true)
        val session = session()
        val secret = session.sharedSecret
        try {
            session.close()
            engine.onSessionClosed(session)
            session.pairVerify.javaClass.getDeclaredField("sharedSecret").apply { isAccessible = true }
                .set(session.pairVerify, secret)
            // SETUP finishes after the close has already cleaned up.
            assertNotNull(engine.onAudio(session, 100, setup("default") + mapOf("audioFormat" to 0x4000L, "dataPort" to 7001)))
            assertNull(started.poll(1500, TimeUnit.MILLISECONDS))
        } finally {
            engine.onSessionClosed(session)
        }
    }

    private fun setup(audioType: String): Map<String, Any?> = mapOf(
        "audioType" to audioType,
        "audioFormat" to 0x8000L,
        "streamConnectionID" to 42L,
    )

    @Suppress("UNCHECKED_CAST")
    private fun streams(engine: CarPlayMediaEngine): MutableMap<CarPlayMediaEngine.StreamKey, Closeable> =
        CarPlayMediaEngine::class.java.getDeclaredField("streams").apply { isAccessible = true }
            .get(engine) as MutableMap<CarPlayMediaEngine.StreamKey, Closeable>

    private fun session(): AirPlaySession {
        val session = AirPlaySession(
            socket = object : Socket() {
                override fun getRemoteSocketAddress() = InetSocketAddress("127.0.0.1", 1234)
            },
            config = AirPlayConfig(
                deviceName = "test", deviceId = "02:00:00:00:00:02", btMac = "02:00:00:00:00:01",
                sourceVersion = "1.0", main = AirPlayDisplayConfig(widthPixels = 800, heightPixels = 480),
            ),
            identity = AirPlayIdentity.generate(), pairings = PairingStore(), mfi = null,
            listener = object : AirPlaySessionListener {}, media = object : AirPlayMediaHandler {},
        )
        val secret = ByteArray(32).also(SecureRandom()::nextBytes)
        session.pairVerify.javaClass.getDeclaredField("sharedSecret").apply { isAccessible = true }
            .set(session.pairVerify, secret)
        return session
    }
}
