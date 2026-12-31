package com.shilapi.xcertplay

import android.content.Context
import com.shilapi.xcertplay.airplay.CarPlayClusterDisplay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class ClusterMapPreferenceMigrationTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val preferences get() = context.getSharedPreferences("xcertplay_airplay", Context.MODE_PRIVATE)

    @Test
    fun oldEnabledChoiceMigratesToMap() {
        preferences.edit().putBoolean("mg4_cluster_map", true).apply()

        assertEquals(CarPlayClusterDisplay.Content.MAP, AirPlayPersistence.loadClusterMap(context))
        assertEquals("MAP", preferences.getString("mg4_cluster_map", null))
    }

    @Test
    fun oldDisabledChoiceMigratesToOff() {
        preferences.edit().putBoolean("mg4_cluster_map", false).apply()

        assertNull(AirPlayPersistence.loadClusterMap(context))
        assertNull(preferences.getString("mg4_cluster_map", null))
    }
}
