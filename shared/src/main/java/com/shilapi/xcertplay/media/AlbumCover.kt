package com.shilapi.xcertplay.media

/**
 * The last cover shown, for a song that comes without one. The iPhone sends an album's cover once: the next song of the
 * same album can come with no picture at all (car log, 2027-01-02). Not thread safe.
 */
internal class AlbumCover {
    private var album = ""
    private var artist = ""
    private var picture: ByteArray? = null

    /** What to show for [song], whose own picture is [own], or null without one. */
    fun of(song: NowPlayingSong, own: ByteArray?): ByteArray? {
        if (own != null) {
            album = song.album
            artist = song.artist
            picture = own
            return own
        }
        // The album's name alone could be another artist's.
        return picture?.takeIf { album.isNotBlank() && song.album == album && song.artist == artist }
    }

    fun clear() {
        album = ""
        artist = ""
        picture = null
    }
}
