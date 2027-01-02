package com.shilapi.xcertplay

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.os.Binder
import android.os.IBinder
import android.os.Parcel
import android.os.Process
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The link without SnapeOS must do nothing at all; most people who use this app don't have it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class HomeLinkTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Suppress("DEPRECATION")
    private fun install(key: String) {
        fun sign(name: String, by: String) = shadowOf(context.packageManager).installPackage(
            PackageInfo().apply {
                packageName = name
                signatures = arrayOf(Signature(by))
                applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = name; uid = Process.myUid() }
            },
        )
        sign(context.packageName, "aa")
        sign(HomeLink.HOME_PACKAGE, key)
        shadowOf(context.packageManager).setPackagesForUid(Process.myUid(), context.packageName, HomeLink.HOME_PACKAGE)
    }

    private fun askForMap(width: Int, height: Int) = context.getSharedPreferences("home_link", Context.MODE_PRIVATE)
        .edit().putInt("map_width", width).putInt("map_height", height).commit()

    private fun call(binder: IBinder, code: Int, write: Parcel.() -> Unit): Int {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(HomeLink.DESCRIPTOR)
            data.write()
            data.setDataPosition(0)
            assertTrue(binder.transact(code, data, reply, 0))
            reply.setDataPosition(0)
            return reply.readInt()
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    @Test fun withoutSnapeOsNobodyIsAnsweredAndNoMapIsOffered() {
        askForMap(300, 400)
        assertFalse(HomeLink.accepts(context, Process.myUid()))
        assertNull(HomeLink.mapConfig(context, dashboardHasIt = false) {})
        assertFalse(HomeLink.hasMap)
    }

    @Test fun anAppWithItsNameButAnotherKeyIsRefused() {
        install("bb")
        askForMap(300, 400)
        assertFalse(HomeLink.accepts(context, Process.myUid()))
        assertNull(HomeLink.mapConfig(context, dashboardHasIt = false) {})
        val binder = Robolectric.buildService(HomeLinkService::class.java).create().get().onBind(Intent())
        // Binder turns the refusal into its error code, which is below any version.
        val answer = runCatching { call(binder, HomeLink.REGISTER) { writeStrongBinder(Binder()); writeInt(300); writeInt(400) } }
        assertTrue("$answer", answer.isFailure || answer.getOrThrow() < 0)
    }

    @Test fun theMapIsOfferedOnlyWhenAskedForAndNotOnTheDashboard() {
        install("aa")
        assertTrue(HomeLink.accepts(context, Process.myUid()))
        assertNull("nobody asked", HomeLink.mapConfig(context, dashboardHasIt = false) {})
        askForMap(300, 400)
        assertNull("the dashboard has it", HomeLink.mapConfig(context, dashboardHasIt = true) {})
        assertNotNull(HomeLink.mapConfig(context, dashboardHasIt = false) {})
        askForMap(0, 0)
        assertNull("turned off again", HomeLink.mapConfig(context, dashboardHasIt = false) {})
    }

    @Test fun snapeOsIsToldTheStateAtOnce() {
        install("aa")
        val told = java.util.concurrent.LinkedBlockingQueue<Int>()
        val home = object : Binder() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                data.enforceInterface(HomeLink.CLIENT_DESCRIPTOR)
                told += data.readInt()
                return true
            }
        }
        val binder = Robolectric.buildService(HomeLinkService::class.java).create().get().onBind(Intent())
        val version = call(binder, HomeLink.REGISTER) { writeStrongBinder(home); writeInt(0); writeInt(0) }
        assertEquals(HomeLink.VERSION, version)
        repeat(50) {
            if (told.isEmpty()) {
                org.robolectric.shadows.ShadowLooper.getAllLoopers().forEach { shadowOf(it).idle() }
                Thread.sleep(20)
            }
        }
        assertEquals(HomeLink.PHASE_OFF, told.poll())
    }

    @Test fun phases() {
        assertEquals(HomeLink.PHASE_OFF, HomeLink.phase(hasSession = false, active = false))
        assertEquals(HomeLink.PHASE_CONNECTING, HomeLink.phase(hasSession = true, active = false))
        assertEquals(HomeLink.PHASE_CONNECTED, HomeLink.phase(hasSession = true, active = true))
    }

    /** The order SnapeOS reads them in. */
    @Test fun stateLayout() {
        val parcel = Parcel.obtain()
        HomeLink.write(parcel, HomeLink.State(HomeLink.PHASE_CONNECTED, "Song", "Artist", true, HomeLink.MAP_READY, 296, 440))
        parcel.setDataPosition(0)
        parcel.enforceInterface(HomeLink.CLIENT_DESCRIPTOR)
        assertEquals(2, parcel.readInt())
        assertEquals("Song", parcel.readString())
        assertEquals("Artist", parcel.readString())
        assertEquals(listOf(1, 2, 296, 440), List(4) { parcel.readInt() })
        parcel.recycle()
    }
}
