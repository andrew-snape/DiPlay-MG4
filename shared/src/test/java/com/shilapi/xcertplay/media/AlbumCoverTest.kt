package com.shilapi.xcertplay.media

import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class AlbumCoverTest {
    private val cover = AlbumCover()
    private val first = byteArrayOf(1)
    private val second = byteArrayOf(2)
    private fun song(title: String, album: String = "Album", artist: String = "Artist") = NowPlayingSong(title, album, artist)

    /** Car log, 2027-01-02 11:08:45: the next song of the album came with no picture, and the cover went. */
    @Test fun theNextSongOfTheAlbumKeepsTheCover() {
        assertSame(first, cover.of(song("One"), first))
        assertSame(first, cover.of(song("Two"), null))
        assertSame(first, cover.of(song("Three"), null))
    }

    @Test fun anotherAlbumOrArtistDoesNot() {
        cover.of(song("One"), first)
        assertNull(cover.of(song("Two", album = "Other"), null))
        assertNull(cover.of(song("Two", artist = "Other"), null))
        assertSame("back to the album", first, cover.of(song("Three"), null))
        assertSame(second, cover.of(song("Two", album = "Other"), second))
        assertNull(cover.of(song("One"), null))
    }

    @Test fun withoutAnAlbumNothingIsKept() {
        cover.of(song("One", album = ""), first)
        assertNull(cover.of(song("Two", album = ""), null))
    }

    @Test fun clearForgetsTheCover() {
        cover.of(song("One"), first)
        cover.clear()
        assertNull(cover.of(song("One"), null))
    }
}
