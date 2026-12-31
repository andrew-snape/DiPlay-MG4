package com.shilapi.xcertplay.media

import com.shilapi.xcertplay.iap2.body.Iap2BodyBuilder
import com.shilapi.xcertplay.iap2.message.Iap2Messages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CarPlayNowPlayingTest {
    private val nowPlaying = CarPlayNowPlaying()

    private fun update(block: Iap2BodyBuilder.() -> Unit) =
        nowPlaying.accept(Iap2Messages.buildRaw(CarPlayPlaybackStatus.NOW_PLAYING_UPDATE, block))

    @Test fun mergesPartialUpdates() {
        assertEquals(NowPlayingChange(song = true, playback = false), update {
            group(0) {
                string(1, "Song")
                u32(4, 200_000L)
                string(6, "Album")
                string(12, "Artist")
                u8(26, 130)
            }
        })
        assertEquals(NowPlayingChange(song = false, playback = true), update { group(1) { u8(0, 1); u32(1, 5_000L) } })
        // Position alone keeps the play state, and says nothing about the song.
        assertEquals(NowPlayingChange(song = false, playback = true), update { group(1) { u32(1, 6_000L) } })
        assertEquals(NowPlayingSong("Song", "Album", "Artist", 200_000, 130), nowPlaying.song)
        assertEquals(NowPlayingPlayback(playing = true, elapsedMillis = 6_000), nowPlaying.playback)
        assertNull(update { group(1) { u32(1, 6_000L) } })
    }

    @Test fun aNewSongDropsTheOldPictureUnlessItBringsOne() {
        update { group(0) { string(1, "One"); u8(26, 130) } }
        update { group(0) { string(1, "One"); string(12, "Artist") } }
        assertEquals(130, nowPlaying.song.artworkId)
        update { group(0) { string(1, "Two") } }
        assertNull(nowPlaying.song.artworkId)
        update { group(0) { u8(26, 131) } }
        assertEquals(131, nowPlaying.song.artworkId)
        update { group(0) { string(1, "Three"); u8(26, 132) } }
        assertEquals(132, nowPlaying.song.artworkId)
    }

    @Test fun ignoresOtherMessagesAndBadValues() {
        assertNull(nowPlaying.accept(Iap2Messages.buildRaw(0x5201) { group(0) { string(1, "Song") } }))
        assertNull(update { group(0) { u8(4, 1) } }) // length has to be four bytes
        assertEquals(NowPlayingSong(), nowPlaying.song)
    }

    @Test fun clearForgetsEverything() {
        update { group(0) { string(1, "Song") }; group(1) { u8(0, 1) } }
        nowPlaying.clear()
        assertEquals(NowPlayingSong(), nowPlaying.song)
        assertEquals(NowPlayingPlayback(), nowPlaying.playback)
    }
}
