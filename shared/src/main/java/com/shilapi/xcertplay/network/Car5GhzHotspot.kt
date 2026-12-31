package com.shilapi.xcertplay.network

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import com.shilapi.xcertplay.orchestration.ManualHotspotBand

/** The hotspot details saved in DiPlay, which the car's hotspot has to keep matching. */
data class Car5GhzRequest(val savedBand: ManualHotspotBand, val savedChannel: Int)

/**
 * Keeps the car's own hotspot on 5 GHz (test, Android 9 only).
 *
 * The head unit has one Wi-Fi radio. MG4Play (Skittle6938/MG4Link) found that when the car's own
 * Wi-Fi is on, the hotspot follows it, often onto a crowded 2.4 GHz channel. So before a session
 * this turns the car's Wi-Fi off and saves 5 GHz and a channel from 36 to 48 in the hotspot's
 * settings. The network name and password are never touched. The old settings are kept, and
 * [restore] puts them back when the switch is turned off.
 */
object Car5GhzHotspot {
    internal val CHANNELS = listOf(36, 40, 44, 48)
    private const val BAND_5GHZ = 1
    private const val PREFS = "mg4_hotspot_5ghz"
    private const val KEY_WIFI_PAUSED = "wifi_paused"
    private const val KEY_OLD_BAND = "old_band"
    private const val KEY_OLD_CHANNEL = "old_channel"
    private const val WAIT_STEPS = 30
    private const val WAIT_MILLIS = 200L
    private const val TETHERING_WIFI = 0

    /** The channel to use, or null when DiPlay's saved details rule 5 GHz (36 to 48) out. */
    internal fun channelFor(request: Car5GhzRequest, storedChannel: Int): Int? = when {
        request.savedBand == ManualHotspotBand.GHZ_2_4 -> null
        request.savedChannel in CHANNELS -> request.savedChannel
        request.savedChannel != 0 -> null
        storedChannel in CHANNELS -> storedChannel
        else -> CHANNELS.first()
    }

    /** Whether a hotspot that is already up has to be restarted to end up on 5 GHz. */
    internal fun needsRestart(up: Boolean, wifiOn: Boolean, band: Int, channel: Int, target: Int): Boolean =
        up && (wifiOn || band != BAND_5GHZ || channel != target)

    /**
     * Worker thread only, before a session. Returns true when the hotspot's saved settings were
     * changed, so a hotspot that then won't start can be put back with [undoSettings].
     */
    @Synchronized
    fun prepare(
        context: Context,
        request: Car5GhzRequest,
        cancelled: () -> Boolean,
        log: (String) -> Unit,
    ): Boolean {
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java) ?: return false
        val config = readConfig(wifi) ?: run {
            log("Hotspot 5 GHz: settings unreadable; left as they are")
            return false
        }
        val band = config.field("apBand") ?: return false
        val channel = config.field("apChannel") ?: return false
        val target = channelFor(request, channel) ?: run {
            log("Hotspot 5 GHz: not used, saved hotspot details ask for band=${request.savedBand} channel=${request.savedChannel}")
            return false
        }
        val wifiOn = wifi.isBusy()
        val up = CarHotspotStatus.isEnabled(context) == true
        log("Hotspot 5 GHz: before up=$up band=$band channel=$channel carWifi=${if (wifiOn) "on" else "off"} target=$target")
        if (cancelled()) return false
        if (wifiOn) pauseWifi(context, wifi, cancelled, log)
        if (cancelled()) return false
        if (needsRestart(up, wifiOn, band, channel, target)) {
            val stopped = stopHotspot(context, wifi) &&
                waitFor(cancelled) { CarHotspotStatus.isEnabled(context) == false }
            log("Hotspot 5 GHz: running hotspot stopped=$stopped to change band")
            if (!stopped) return false
        }
        if (band == BAND_5GHZ && channel == target) return false
        val prefs = prefs(context)
        if (!prefs.contains(KEY_OLD_BAND)) {
            prefs.edit().putInt(KEY_OLD_BAND, band).putInt(KEY_OLD_CHANNEL, channel).commit()
        }
        val saved = writeConfig(wifi, config, BAND_5GHZ, target)
        log("Hotspot 5 GHz: saved band=5GHz channel=$target result=$saved")
        return saved
    }

    /** Puts the hotspot's own band and channel back, if this changed them. */
    @Synchronized
    fun undoSettings(context: Context, log: (String) -> Unit) {
        val prefs = prefs(context)
        if (!prefs.contains(KEY_OLD_BAND)) return
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java) ?: return
        val config = readConfig(wifi) ?: return
        val band = prefs.getInt(KEY_OLD_BAND, 0)
        val channel = prefs.getInt(KEY_OLD_CHANNEL, 0)
        val saved = writeConfig(wifi, config, band, channel)
        if (saved) prefs.edit().remove(KEY_OLD_BAND).remove(KEY_OLD_CHANNEL).commit()
        log("Hotspot 5 GHz: old settings back band=$band channel=$channel result=$saved")
    }

    /** The switch was turned off: old hotspot settings back, and the car's Wi-Fi on if this paused it. */
    @Synchronized
    fun restore(context: Context, log: (String) -> Unit) {
        undoSettings(context, log)
        val prefs = prefs(context)
        if (!prefs.getBoolean(KEY_WIFI_PAUSED, false)) return
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java) ?: return
        @Suppress("DEPRECATION")
        val on = wifi.isWifiEnabled || runCatching { wifi.setWifiEnabled(true) }.getOrDefault(false)
        if (on) prefs.edit().remove(KEY_WIFI_PAUSED).commit()
        log("Hotspot 5 GHz: car Wi-Fi back on=$on")
    }

    private fun pauseWifi(context: Context, wifi: WifiManager, cancelled: () -> Boolean, log: (String) -> Unit) {
        // Remembered first, so a crash can't leave the car's Wi-Fi off with no way back.
        prefs(context).edit().putBoolean(KEY_WIFI_PAUSED, true).commit()
        @Suppress("DEPRECATION")
        val asked = runCatching { wifi.setWifiEnabled(false) }.getOrDefault(false)
        if (!asked) prefs(context).edit().remove(KEY_WIFI_PAUSED).commit()
        val off = asked && waitFor(cancelled) { !wifi.isBusy() }
        log("Hotspot 5 GHz: car Wi-Fi paused accepted=$asked off=$off")
    }

    private fun WifiManager.isBusy(): Boolean = wifiState != WifiManager.WIFI_STATE_DISABLED &&
        wifiState != WifiManager.WIFI_STATE_UNKNOWN

    private fun waitFor(cancelled: () -> Boolean, done: () -> Boolean): Boolean {
        repeat(WAIT_STEPS) {
            if (done()) return true
            if (cancelled()) return false
            Thread.sleep(WAIT_MILLIS)
        }
        return done()
    }

    private fun stopHotspot(context: Context, wifi: WifiManager): Boolean = runCatching {
        val connectivity = context.applicationContext.getSystemService(ConnectivityManager::class.java)
        ConnectivityManager::class.java.getMethod("stopTethering", Int::class.javaPrimitiveType)
            .invoke(connectivity, TETHERING_WIFI)
        true
    }.recoverCatching {
        WifiManager::class.java.getMethod("stopSoftAp").invoke(wifi) as Boolean
    }.getOrDefault(false)

    @SuppressLint("PrivateApi")
    private fun readConfig(wifi: WifiManager): WifiConfiguration? = runCatching {
        WifiManager::class.java.getMethod("getWifiApConfiguration").invoke(wifi) as? WifiConfiguration
    }.getOrNull()

    private fun WifiConfiguration.field(name: String): Int? =
        runCatching { WifiConfiguration::class.java.getField(name).getInt(this) }.getOrNull()

    private fun writeConfig(wifi: WifiManager, config: WifiConfiguration, band: Int, channel: Int): Boolean = runCatching {
        WifiConfiguration::class.java.getField("apBand").setInt(config, band)
        WifiConfiguration::class.java.getField("apChannel").setInt(config, channel)
        WifiManager::class.java.getMethod("setWifiApConfiguration", WifiConfiguration::class.java)
            .invoke(wifi, config) as Boolean
    }.getOrDefault(false)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
