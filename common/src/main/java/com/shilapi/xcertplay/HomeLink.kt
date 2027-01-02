package com.shilapi.xcertplay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.os.RemoteException
import android.util.Log
import android.view.Surface
import com.shilapi.xcertplay.airplay.AirPlayDisplayConfig
import com.shilapi.xcertplay.airplay.CarPlayMediaButton
import com.shilapi.xcertplay.airplay.HomeMapDisplay
import com.shilapi.xcertplay.media.AndroidMediaSink
import com.shilapi.xcertplay.media.NowPlayingSong
import com.shilapi.xcertplay.orchestration.CarPlayController

/**
 * An optional link for the SnapeOS home screen: it can show whether CarPlay is connected, the song and
 * a small Apple Maps, and send play, pause and skip. Nothing here runs, shows or changes anything
 * unless SnapeOS asks, and the app needs nothing from it.
 *
 * The contract (raw binder, no AIDL), which SnapeOS's `CPlayLink` copies:
 * - [ACTION] binds the service. Only [HOME_PACKAGE], signed with the same key, is answered.
 * - [REGISTER]: the home screen's binder, then the map's width and height in pixels, 0 and 0 for no map.
 *   Answer: [VERSION]. The map size is kept, because the iPhone is only told of a map as it connects.
 * - [UNREGISTER]: its binder.
 * - [COMMAND], one-way: [PLAY_PAUSE], [NEXT], [PREVIOUS] or [RECONNECT].
 * - [ATTACH]: 1 and a surface to draw the map on. Answer: 1 when this connection has a map.
 * - [DETACH]: before that surface goes.
 * - The home screen's binder gets [STATE], one-way, at once and at each change: phase, title, artist,
 *   playing (1 or 0), then the map ([MAP_NONE], [MAP_WAITING] or [MAP_READY]), its width and height.
 * New values are only ever added at the end.
 */
internal object HomeLink {
    private const val TAG = "DiPlay-HomeLink"
    const val ACTION = "com.shihab.diplay.HOME_LINK"
    const val DESCRIPTOR = "com.shihab.diplay.IHomeLink"
    const val CLIENT_DESCRIPTOR = "com.shihab.diplay.IHomeLinkClient"
    const val HOME_PACKAGE = "app.mg4dash"
    const val VERSION = 1

    const val REGISTER = 1
    const val UNREGISTER = 2
    const val COMMAND = 3
    const val ATTACH = 4
    const val DETACH = 5
    const val STATE = 1

    const val PLAY_PAUSE = 1
    const val NEXT = 2
    const val PREVIOUS = 3
    const val RECONNECT = 4

    const val PHASE_OFF = 0
    const val PHASE_CONNECTING = 1
    const val PHASE_CONNECTED = 2

    /** This connection has no map: nobody asked before it started, or the dashboard has it. */
    const val MAP_NONE = 0
    /** The iPhone was offered a map but hasn't started one. */
    const val MAP_WAITING = 1
    const val MAP_READY = 2

    private const val STREAM_TYPE = 111
    private const val POLL_MILLIS = 500L
    private const val MAX_TEXT = 200
    private const val PREFS = "home_link"
    private const val KEY_WIDTH = "map_width"
    private const val KEY_HEIGHT = "map_height"

    data class State(
        val phase: Int = PHASE_OFF,
        val title: String = "",
        val artist: String = "",
        val playing: Boolean = false,
        val map: Int = MAP_NONE,
        val mapWidth: Int = 0,
        val mapHeight: Int = 0,
    )

    // All below on the link's own thread.
    private val worker by lazy { Handler(HandlerThread("diplay-home-link").apply { start() }.looper) }
    private var client: IBinder? = null
    private var death: IBinder.DeathRecipient? = null
    private var sent: State? = null
    private var song = NowPlayingSong()
    private var playing = false
    private var controller: CarPlayController? = null
    private var sink: AndroidMediaSink? = null
    private var surface: Surface? = null
    private var toldStream = 0
    private var toldShown = false
    private val poll = Runnable { pollMap() }

    /** The map offered to the iPhone in the session being set up, if it was for the home screen. */
    @Volatile private var offered: AirPlayDisplayConfig? = null

    /** The home screen's map for a connection about to start, or null: the usual answer without SnapeOS. */
    fun mapConfig(context: Context, dashboardHasIt: Boolean, log: (String) -> Unit): AirPlayDisplayConfig? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val config = if (dashboardHasIt || !homeInstalled(context)) null
            else HomeMapDisplay.config(prefs.getInt(KEY_WIDTH, 0), prefs.getInt(KEY_HEIGHT, 0))
        offered = config
        if (config != null) {
            used = true
            log("Home screen map: offered at ${config.widthPixels}x${config.heightPixels}")
        }
        return config
    }

    /** Whether the map of the session being set up is the home screen's, not the dashboard's. */
    val hasMap: Boolean get() = offered != null

    /** SnapeOS has asked for something; until then nothing below runs. */
    @Volatile private var used = false

    /** The CarPlay session changed: started, connected, lost or closed. */
    fun sessionChanged() {
        if (!used) return
        val snapshot = CarPlayBackgroundSession.snapshot()
        worker.post {
            if (snapshot?.controller !== controller) {
                controller?.songListener = null
                stopMap()
                song = NowPlayingSong()
                playing = false
                controller = snapshot?.controller
                sink = snapshot?.sink
                controller?.songListener = { nextSong, nextPlaying ->
                    worker.post { song = nextSong; playing = nextPlaying; push() }
                }
                surface?.let { sink?.setSurface(STREAM_TYPE, it) }
                worker.removeCallbacks(poll)
                if (sessionHasMap()) poll.run()
            }
            push()
        }
    }

    private fun sessionHasMap() = controller != null && offered != null

    fun register(context: Context, next: IBinder, width: Int, height: Int) {
        val app = context.applicationContext
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_WIDTH, width).putInt(KEY_HEIGHT, height).apply()
        used = true
        sessionChanged()
        worker.post {
            if (client !== next) {
                forget()
                val recipient = IBinder.DeathRecipient { worker.post { if (client === next) forget() } }
                try {
                    next.linkToDeath(recipient, 0)
                } catch (_: RemoteException) {
                    return@post
                }
                client = next
                death = recipient
            }
            sent = null
            push()
        }
    }

    fun unregister(old: IBinder) {
        worker.post { if (client === old) forget() }
    }

    private fun forget() {
        val old = client
        val recipient = death
        if (old != null && recipient != null) runCatching { old.unlinkToDeath(recipient, 0) }
        client = null
        death = null
        sent = null
        stopMap()
        surface = null
    }

    fun command(code: Int) {
        when (code) {
            PLAY_PAUSE -> controllerNow()?.sendMediaButton(CarPlayMediaButton.PLAY_PAUSE)
            NEXT -> controllerNow()?.sendMediaButton(CarPlayMediaButton.NEXT)
            PREVIOUS -> controllerNow()?.sendMediaButton(CarPlayMediaButton.PREVIOUS)
            RECONNECT -> CarPlayBackgroundSession.reconnect()
        }
    }

    private fun controllerNow() = CarPlayBackgroundSession.snapshot()?.controller

    /** True when this connection has a map to draw. */
    fun attachMap(next: Surface): Boolean {
        val able = offered != null && CarPlayBackgroundSession.snapshot() != null
        worker.post {
            surface?.takeIf { it !== next }?.let { sink?.clearSurface(STREAM_TYPE, it) }
            surface = next
            if (sessionHasMap()) {
                sink?.setSurface(STREAM_TYPE, next)
                worker.removeCallbacks(poll)
                poll.run()
            }
        }
        return able
    }

    fun detachMap() {
        // Waits for the picture to be let go, as the home screen's surface goes straight after.
        val done = java.util.concurrent.CountDownLatch(1)
        worker.post {
            stopMap()
            surface = null
            done.countDown()
            worker.removeCallbacks(poll)
            poll.run()
        }
        done.await(DETACH_WAIT_MILLIS, java.util.concurrent.TimeUnit.MILLISECONDS)
    }

    private fun stopMap() {
        surface?.let { sink?.clearSurface(STREAM_TYPE, it) }
        toldStream = 0
        toldShown = false
    }

    /** Tells the iPhone whether anyone sees the map, so it doesn't send a picture for nothing. */
    private fun pollMap() {
        val current = controller ?: return
        if (!sessionHasMap()) return
        val stream = current.clusterStream
        val shown = surface != null
        if (stream > 0 && (stream != toldStream || shown != toldShown) && current.setClusterMapShown(shown)) {
            toldStream = stream
            toldShown = shown
        }
        push()
        worker.postDelayed(poll, POLL_MILLIS)
    }

    private fun push() {
        val target = client ?: return
        val map = offered?.takeIf { controller != null }
        val state = State(
            phase = phase(CarPlayBackgroundSession.hasSession(), CarPlayBackgroundSession.active),
            title = song.title.take(MAX_TEXT),
            artist = song.artist.take(MAX_TEXT),
            playing = playing,
            map = when {
                map == null -> MAP_NONE
                (controller?.clusterStream ?: 0) > 0 -> MAP_READY
                else -> MAP_WAITING
            },
            mapWidth = map?.widthPixels ?: 0,
            mapHeight = map?.heightPixels ?: 0,
        )
        if (state == sent) return
        val data = Parcel.obtain()
        try {
            write(data, state)
            target.transact(STATE, data, null, IBinder.FLAG_ONEWAY)
            sent = state
        } catch (error: RemoteException) {
            Log.i(TAG, "home screen gone: ${error.javaClass.simpleName}")
            forget()
        } finally {
            data.recycle()
        }
    }

    internal fun phase(hasSession: Boolean, active: Boolean): Int = when {
        !hasSession -> PHASE_OFF
        active -> PHASE_CONNECTED
        else -> PHASE_CONNECTING
    }

    internal fun write(data: Parcel, state: State) {
        data.writeInterfaceToken(CLIENT_DESCRIPTOR)
        data.writeInt(state.phase)
        data.writeString(state.title)
        data.writeString(state.artist)
        data.writeInt(if (state.playing) 1 else 0)
        data.writeInt(state.map)
        data.writeInt(state.mapWidth)
        data.writeInt(state.mapHeight)
    }

    private fun homeInstalled(context: Context): Boolean =
        context.packageManager.checkSignatures(HOME_PACKAGE, context.packageName) == PackageManager.SIGNATURE_MATCH

    /** SnapeOS and nobody else: its package, and the same signing key as this app. */
    fun accepts(context: Context, uid: Int): Boolean =
        context.packageManager.getPackagesForUid(uid)?.contains(HOME_PACKAGE) == true && homeInstalled(context)

    private const val DETACH_WAIT_MILLIS = 200L
}

/** Where SnapeOS binds to [HomeLink]. Starts nothing by itself. */
class HomeLinkService : Service() {
    private val binder = object : Binder() {
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            if (code !in HomeLink.REGISTER..HomeLink.DETACH) return super.onTransact(code, data, reply, flags)
            if (!HomeLink.accepts(this@HomeLinkService, getCallingUid())) throw SecurityException("not SnapeOS")
            data.enforceInterface(HomeLink.DESCRIPTOR)
            when (code) {
                HomeLink.REGISTER -> {
                    val client = data.readStrongBinder() ?: return false
                    HomeLink.register(this@HomeLinkService, client, data.readInt(), data.readInt())
                    reply?.writeInt(HomeLink.VERSION)
                }
                HomeLink.UNREGISTER -> HomeLink.unregister(data.readStrongBinder() ?: return false)
                HomeLink.COMMAND -> {
                    val command = data.readInt()
                    Handler(Looper.getMainLooper()).post { HomeLink.command(command) }
                }
                HomeLink.ATTACH -> {
                    val surface = if (data.readInt() == 1) Surface.CREATOR.createFromParcel(data) else null
                    reply?.writeInt(if (surface != null && surface.isValid && HomeLink.attachMap(surface)) 1 else 0)
                }
                HomeLink.DETACH -> HomeLink.detachMap()
            }
            return true
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder
}
