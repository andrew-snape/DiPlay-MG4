package com.shilapi.xcertplay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import com.shilapi.xcertplay.airplay.AirPlayDisplayConfig
import com.shilapi.xcertplay.airplay.ClusterMapDisplay
import com.shilapi.xcertplay.media.AndroidMediaSink
import com.shilapi.xcertplay.orchestration.CarPlayController
import com.shilapi.xcertplay.vehicle.VehicleIntegration

/**
 * Apple Maps in the dashboard's navigation page (SWI165 test, off by default).
 *
 * Works only if the dashboard is an Android display. Nobody has seen an SWI165 display list yet, so
 * with no second screen the iPhone is never offered the map and nothing changes. The map window is
 * there only while the car reports its navigation page; a page that can't be read keeps it hidden.
 */
internal object Mg4ClusterMap {
    private const val STREAM_TYPE = 111
    private const val POLL_MILLIS = 500L
    private const val DISPLAY_TYPE_BUILT_IN = 1
    private const val DISPLAY_TYPE_HDMI = 2

    private val main = Handler(Looper.getMainLooper())
    private val worker by lazy { Handler(HandlerThread("mg4-cluster-map").apply { start() }.looper) }

    private class Run(
        val app: Context,
        val controller: CarPlayController,
        val sink: AndroidMediaSink,
        val display: Display,
        val log: (String) -> Unit,
    ) {
        @Volatile var ended = false
        // Worker thread.
        var page: Int? = -1
        var visible = false
        var toldStream = 0
        var toldVisible = false
        // Main thread.
        var view: SurfaceView? = null
        var surface: Surface? = null
    }

    @Volatile private var run: Run? = null

    /** The dashboard screen to offer the iPhone, or null when the test is off or there isn't one. */
    fun displayConfig(context: Context, log: (String) -> Unit): AirPlayDisplayConfig? {
        if (!AirPlayPersistence.loadClusterMap(context)) return null
        val display = findDisplay(context) ?: run {
            log("Cluster map: on, but Android has no dashboard display; not offered")
            return null
        }
        // The map is only ever shown on the navigation page, so a car that can't say which page is open
        // would send a second picture over Wi-Fi that nobody sees. The car's answer may not be ready yet
        // on the first connection; then the map is offered and the page decides later.
        val page = VehicleIntegration.clusterPage(context)
        if (page == null && VehicleIntegration.carPropertiesReady()) {
            log("Cluster map: on, but the car doesn't say which dashboard page is open; not offered")
            return null
        }
        val bounds = boundsOn(display)
        log("Cluster map: offered on display=${display.displayId} at ${bounds.x},${bounds.y} side=${bounds.side}")
        return ClusterMapDisplay.config(bounds)
    }

    fun attach(context: Context, controller: CarPlayController, sink: AndroidMediaSink, log: (String) -> Unit) {
        detach(run?.controller)
        if (!sink.hasClusterScreen) return
        val app = context.applicationContext
        val next = Run(app, controller, sink, findDisplay(app) ?: return, log)
        run = next
        worker.post { poll(next) }
    }

    fun detach(expected: CarPlayController?) {
        val old = run ?: return
        if (old.controller !== expected) return
        run = null
        old.ended = true
        main.post { hide(old) }
    }

    private fun poll(run: Run) {
        if (run.ended) return
        val page = VehicleIntegration.clusterPage(run.app)
        if (page != run.page) {
            run.page = page
            run.log("Cluster map: dashboard page=${page ?: "unreadable"}")
        }
        val screenOn = run.app.getSystemService(PowerManager::class.java)?.isInteractive != false
        val stream = run.controller.clusterStream
        val visible = stream > 0 && ClusterMapDisplay.visible(page, VehicleIntegration.rawGear(run.app), screenOn)
        if (visible != run.visible) {
            run.visible = visible
            run.log("Cluster map: ${if (visible) "shown" else "hidden"}")
            main.post { if (visible) show(run) else hide(run) }
        }
        // Lets the iPhone stop drawing a map nobody can see. Each new stream has to be told again.
        if (stream > 0 && (stream != run.toldStream || visible != run.toldVisible)) {
            if (run.controller.setClusterMapShown(visible)) {
                run.toldStream = stream
                run.toldVisible = visible
            }
        }
        worker.postDelayed({ poll(run) }, POLL_MILLIS)
    }

    private fun show(run: Run) {
        if (run.ended || run.view != null) return
        runCatching {
            val bounds = boundsOn(run.display)
            val context = run.app.createDisplayContext(run.display)
            val view = SurfaceView(context)
            view.holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(holder: SurfaceHolder) {
                    run.surface = holder.surface
                    run.sink.setSurface(STREAM_TYPE, holder.surface)
                }

                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

                override fun surfaceDestroyed(holder: SurfaceHolder) = releaseSurface(run)
            })
            @Suppress("DEPRECATION")
            val params = WindowManager.LayoutParams(
                bounds.side, bounds.side, bounds.x, bounds.y,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            ).apply { gravity = Gravity.TOP or Gravity.START }
            context.getSystemService(WindowManager::class.java).addView(view, params)
            run.view = view
        }.onFailure { run.log("Cluster map: window failed ${it.javaClass.simpleName}") }
    }

    private fun hide(run: Run) {
        val view = run.view ?: return
        run.view = null
        // The decoder has to let go of the surface before the window goes.
        releaseSurface(run)
        runCatching { view.context.getSystemService(WindowManager::class.java).removeViewImmediate(view) }
    }

    private fun releaseSurface(run: Run) {
        run.surface?.let { run.sink.clearSurface(STREAM_TYPE, it) }
        run.surface = null
    }

    private fun boundsOn(display: Display): ClusterMapDisplay.Bounds {
        val metrics = DisplayMetrics().also {
            @Suppress("DEPRECATION")
            display.getRealMetrics(it)
        }
        return ClusterMapDisplay.bounds(metrics.widthPixels, metrics.heightPixels)
    }

    /** A real second screen; virtual displays (screen casting, recording) don't count. */
    @SuppressLint("PrivateApi", "BlockedPrivateApi", "DiscouragedPrivateApi")
    private fun findDisplay(context: Context): Display? =
        context.getSystemService(DisplayManager::class.java)?.displays?.firstOrNull { display ->
            val type = runCatching { Display::class.java.getMethod("getType").invoke(display) as Int }.getOrNull()
            display.displayId != Display.DEFAULT_DISPLAY && (type == DISPLAY_TYPE_BUILT_IN || type == DISPLAY_TYPE_HDMI)
        }
}
