package com.shilapi.xcertplay.media

import com.shilapi.xcertplay.iap2.body.Iap2BodyReader
import com.shilapi.xcertplay.iap2.wire.Iap2Frame

/** The song the iPhone reports. [artworkId] is the iAP2 file transfer that carries its picture. */
data class NowPlayingSong(
    val title: String = "",
    val album: String = "",
    val artist: String = "",
    val durationMillis: Long = 0,
    val artworkId: Int? = null,
)

data class NowPlayingPlayback(val playing: Boolean = false, val elapsedMillis: Long = 0)

/** What a now-playing update changed. */
data class NowPlayingChange(val song: Boolean, val playback: Boolean)

/**
 * The song, artist, album, length and position from iAP2 NowPlayingUpdate (0x5001). Each update
 * carries only what changed, so it is merged into the last state. Not thread safe.
 */
class CarPlayNowPlaying {
    var song = NowPlayingSong()
        private set
    var playback = NowPlayingPlayback()
        private set

    /** What [frame] changed, or null when it changed nothing or can't be read. */
    fun accept(frame: Iap2Frame): NowPlayingChange? {
        if (frame.messageId != CarPlayPlaybackStatus.NOW_PLAYING_UPDATE) return null
        val (nextSong, nextPlayback) = runCatching {
            val body = Iap2BodyReader.of(frame)
            (body.optionalGroup(MEDIA_ITEM)?.let(::mergeSong) ?: song) to
                (body.optionalGroup(PLAYBACK)?.let(::mergePlayback) ?: playback)
        }.getOrNull() ?: return null
        val change = NowPlayingChange(song = nextSong != song, playback = nextPlayback != playback)
        song = nextSong
        playback = nextPlayback
        return change.takeIf { it.song || it.playback }
    }

    fun clear() {
        song = NowPlayingSong()
        playback = NowPlayingPlayback()
    }

    private fun mergeSong(item: Iap2BodyReader): NowPlayingSong {
        val title = item.optionalString(TITLE)
        val artwork = item.optionalU8(ARTWORK)
        return NowPlayingSong(
            title = title ?: song.title,
            album = item.optionalString(ALBUM) ?: song.album,
            artist = item.optionalString(ARTIST) ?: song.artist,
            durationMillis = item.optionalU32(DURATION) ?: song.durationMillis,
            // A new song without a new picture must not keep the last song's picture.
            artworkId = artwork ?: song.artworkId.takeIf { title == null || title == song.title },
        )
    }

    private fun mergePlayback(group: Iap2BodyReader) = NowPlayingPlayback(
        playing = group.optionalU8(STATUS)?.let { it == STATUS_PLAYING } ?: playback.playing,
        elapsedMillis = group.optionalU32(ELAPSED) ?: playback.elapsedMillis,
    )

    private companion object {
        const val MEDIA_ITEM = 0
        const val TITLE = 1
        const val DURATION = 4
        const val ALBUM = 6
        const val ARTIST = 12
        const val ARTWORK = 26
        const val PLAYBACK = 1
        const val STATUS = 0
        const val STATUS_PLAYING = 1
        const val ELAPSED = 1
    }
}
