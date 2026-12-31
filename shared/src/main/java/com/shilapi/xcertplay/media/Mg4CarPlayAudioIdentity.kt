package com.shilapi.xcertplay.media

import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager

/**
 * An [AudioManager] that asks for sound under the stock CarPlay app's package name (MG4 test).
 *
 * SWI165's audio policy tells listeners which app holds the sound as well as its car source, and
 * MG4Play (Skittle6938/MG4Link) found that the car's launcher and system screens only believe
 * "CarPlay" (source 50) from `com.allgo.carplay.service`. DiPlay shares the system user with that
 * app, so Android accepts the name; if it doesn't, the ordinary manager is used.
 */
internal object Mg4CarPlayAudioIdentity {
    const val PACKAGE = "com.allgo.carplay.service"

    fun manager(context: Context, report: (String) -> Unit): AudioManager? = runCatching {
        val base = context.createPackageContext(PACKAGE, Context.CONTEXT_IGNORE_SECURITY)
        val named = object : ContextWrapper(base) {
            override fun getPackageName(): String = PACKAGE
            override fun getOpPackageName(): String = PACKAGE
            override fun getApplicationContext(): Context = this
        }
        AudioManager::class.java.getConstructor(Context::class.java).newInstance(named)
    }.onSuccess {
        report("Audio: focus asked as the car's CarPlay app")
    }.onFailure {
        report("Audio: focus as the car's CarPlay app not available (${it.javaClass.simpleName}); using DiPlay's own")
    }.getOrNull()
}
