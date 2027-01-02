package com.shilapi.xcertplay.vehicle

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Parcel
import android.os.SystemClock
import com.shilapi.xcertplay.iap2.wire.Iap2Frame
import com.shilapi.xcertplay.media.AlbumCover
import com.shilapi.xcertplay.media.ArtworkImage
import com.shilapi.xcertplay.media.CarPlayNowPlaying
import com.shilapi.xcertplay.media.NowPlayingSong

/**
 * CarPlay's song on the MG4 SWI165 dashboard and home screen (test).
 *
 * The cluster and launcher read a CarPlay song from the stock media browser,
 * `com.allgo.remoteui.mediabrowserservice` (docs/MG4_SWI165_CLUSTER_MEDIA_NOTES.md). Its service is
 * exported with no permission and takes the song over a binder. The bind action, descriptor,
 * transaction codes and parcel layouts were read from MG4Play (Skittle6938/MG4Link); they have not
 * been checked against SWI165, so nothing is sent unless the service reports that descriptor.
 *
 * - 3 session status: int 1 on, 0 off.
 * - 1 metadata: title, album, artist, picture size twice, picture (JPEG), playlist, length in ms, rating.
 * - 2 playback: state (2 playing, 3 paused), source, position in s, shuffle, repeat, repeat one,
 *   position known.
 */
object Mg4ClusterMedia {
    private const val PACKAGE = "com.allgo.remoteui.mediabrowserservice"
    private const val SERVICE = "$PACKAGE.RemoteUIMediaBrowserService"
    private const val DESCRIPTOR = "$PACKAGE.RemoteUIMediaBrowserServiceInterface"

    /** The action the stock CarPlay app binds with, then the one in the service's own manifest. */
    private val ACTIONS = listOf("com.allgo.action.carplayservice", DESCRIPTOR)
    private const val TX_METADATA = 1
    private const val TX_PLAYBACK = 2
    private const val TX_SESSION_STATUS = 3
    private const val STATE_PLAYING = 2
    private const val STATE_PAUSED = 3
    private const val POSITION_MILLIS = 1_000L
    private const val MAX_PICTURES = 4

    /** How long the iPhone may say "no song" before the car is told. It does so for about 0.1 s as CarPlay starts. */
    private const val NO_SONG_MILLIS = 1_000L

    private val handler by lazy { Handler(HandlerThread("mg4-cluster-media").apply { start() }.looper) }

    // Everything below is only touched on the handler thread.
    private val nowPlaying = CarPlayNowPlaying()
    private val pictures = LinkedHashMap<Int, ByteArray>()
    private val cover = AlbumCover()
    private val sendNoSong = Runnable { sendSong() }
    private var app: Context? = null
    private var connection: ServiceConnection? = null
    private var binder: IBinder? = null
    private var report: (String) -> Unit = {}
    private var lastPlaying: Boolean? = null
    private var lastPositionAt = 0L
    private var lastFailure: String? = null

    /** One line for the diagnostic report. */
    @Volatile var summary: String = "not run yet"
        private set

    /** Binds the stock media browser for one CarPlay session. */
    fun start(context: Context, log: (String) -> Unit) = handler.post {
        report = log
        if (app != null) return@post
        app = context.applicationContext
        lastFailure = null
        bind(0)
    }

    /** Now-playing updates (0x5001) from the iPhone. */
    fun onFrame(frame: Iap2Frame) {
        if (frame.messageId != com.shilapi.xcertplay.media.CarPlayPlaybackStatus.NOW_PLAYING_UPDATE) return
        handler.post {
            val before = nowPlaying.song
            val change = nowPlaying.accept(frame) ?: return@post
            if (change.song) {
                // Transfer ids are reused, so the last song's picture must not turn up later.
                val old = before.artworkId
                if (old != null && old != nowPlaying.song.artworkId) pictures.remove(old)
                handler.removeCallbacks(sendNoSong)
                if (nowPlaying.song.title.isEmpty()) handler.postDelayed(sendNoSong, NO_SONG_MILLIS) else sendSong()
            }
            if (change.playback) sendPlayback()
        }
    }

    /** Album art from an iAP2 file transfer; [bytes] is null when a transfer starts or is empty. */
    fun onArtwork(id: Int, bytes: ByteArray?) = handler.post {
        if (bytes == null) {
            report("Cluster media: picture id=$id starting or empty")
            pictures.remove(id)
            return@post
        }
        val picture = ArtworkImage.shrink(bytes)
        report("Cluster media: picture id=$id bytes=${bytes.size} sent=${picture?.size ?: "unreadable"}")
        if (picture == null) return@post
        pictures.remove(id)
        pictures[id] = picture
        while (pictures.size > MAX_PICTURES) pictures.remove(pictures.keys.first())
        if (id == nowPlaying.song.artworkId && nowPlaying.song.title.isNotEmpty()) sendSong()
    }

    /** Clears the song and lets go of the media browser. */
    fun stop() = handler.post {
        handler.removeCallbacks(sendNoSong)
        nowPlaying.clear()
        pictures.clear()
        cover.clear()
        if (app == null) return@post
        if (binder != null) {
            sendSong()
            call(TX_SESSION_STATUS) { writeInt(0) }
            report("Cluster media: session ended")
        }
        unbind()
        app = null
        lastPlaying = null
    }

    private fun bind(index: Int) {
        val context = app ?: return
        val action = ACTIONS.getOrNull(index) ?: run {
            note("not available: no interface on ${ACTIONS.size} actions")
            return
        }
        val next = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                handler.post { if (connection === this) onConnected(service, index) }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                handler.post {
                    if (connection !== this) return@post
                    binder = null
                    report("Cluster media: media browser disconnected")
                }
            }

            override fun onNullBinding(name: ComponentName?) {
                handler.post { if (connection === this) onConnected(null, index) }
            }
        }
        connection = next
        val bound = runCatching {
            context.bindService(
                Intent(action).setComponent(ComponentName(PACKAGE, SERVICE)), next, Context.BIND_AUTO_CREATE,
            )
        }.getOrDefault(false)
        report("Cluster media: bind action=$action accepted=$bound")
        if (!bound) {
            unbind()
            bind(index + 1)
        }
    }

    private fun onConnected(service: IBinder?, index: Int) {
        val descriptor = runCatching { service?.interfaceDescriptor }.getOrNull()
        if (service == null || descriptor != DESCRIPTOR) {
            report("Cluster media: connected but interface=${descriptor ?: "none"}; not used")
            unbind()
            bind(index + 1)
            return
        }
        binder = service
        val on = call(TX_SESSION_STATUS) { writeInt(1) }
        note("connected action=${ACTIONS[index]} session sent=$on")
        lastPlaying = null
        sendSong()
        sendPlayback()
    }

    private fun unbind() {
        val context = app
        connection?.let { old -> runCatching { context?.unbindService(old) } }
        connection = null
        binder = null
    }

    private fun sendSong() {
        if (binder == null) return
        val song = nowPlaying.song
        val own = song.artworkId?.let { pictures[it] }
        val picture = cover.of(song, own) ?: ByteArray(0)
        val sent = call(TX_METADATA) {
            writeInt(1) // the metadata object is there
            writeSong(song, picture)
        }
        // Names nothing the owner played: the log only needs to show that a song went across.
        report(
            "Cluster media: song sent=$sent titleChars=${song.title.length} artistChars=${song.artist.length} " +
                "seconds=${song.durationMillis / 1000} picture=${picture.size}" +
                if (own == null && picture.isNotEmpty()) " (the album's last one)" else "",
        )
    }

    /** Play and pause at once; the position about once a second. */
    private fun sendPlayback() {
        if (binder == null) return
        val playback = nowPlaying.playback
        val now = SystemClock.elapsedRealtime()
        val changed = playback.playing != lastPlaying
        if (!changed && now - lastPositionAt < POSITION_MILLIS) return
        val sent = call(TX_PLAYBACK) {
            writeInt(1)
            writePlayback(playback.playing, playback.elapsedMillis)
        }
        if (changed) report("Cluster media: state=${if (playback.playing) "playing" else "paused"} sent=$sent")
        lastPlaying = playback.playing
        lastPositionAt = now
    }

    private fun Parcel.writeSong(song: NowPlayingSong, picture: ByteArray) {
        writeString(song.title)
        writeString(song.album)
        writeString(song.artist)
        writeInt(picture.size)
        writeInt(picture.size)
        writeByteArray(picture)
        writeString(song.album)
        writeInt(song.durationMillis.coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
        writeInt(0)
    }

    private fun Parcel.writePlayback(playing: Boolean, elapsedMillis: Long) {
        writeInt(if (playing) STATE_PLAYING else STATE_PAUSED)
        writeString(null)
        writeInt((elapsedMillis / 1000).coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
        writeInt(0)
        writeInt(0)
        writeInt(0)
        writeInt(1)
    }

    private inline fun call(code: Int, write: Parcel.() -> Unit): Boolean {
        val service = binder?.takeIf { it.isBinderAlive } ?: return false
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(DESCRIPTOR)
            data.write()
            val known = service.transact(code, data, reply, 0)
            reply.readException()
            if (!known) note("call $code not known to the media browser")
            known
        } catch (error: Exception) {
            note("call $code failed ${error.javaClass.simpleName}")
            false
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    private fun note(text: String) {
        summary = text
        if (text == lastFailure) return
        lastFailure = text
        report("Cluster media: $text")
    }
}
