package com.shilapi.xcertplay.media

/**
 * Opens the car's microphone while CarPlay uses it. Android's microphone mute is shared by every
 * app, so one left on by the car's own phone makes CarPlay calls and Siri silent. The mute comes
 * back once CarPlay is finished with the microphone.
 */
internal class MicrophoneMuteGuard(
    private val isMuted: () -> Boolean,
    private val setMuted: (Boolean) -> Unit,
    private val report: (String) -> Unit,
) {
    private val users = HashSet<Any>()
    private var unmuted = false

    @Synchronized
    fun acquire(user: Any) {
        if (!users.add(user) || users.size > 1) return
        runCatching {
            if (!isMuted()) return
            setMuted(false)
            unmuted = true
            report("Microphone: the car had it muted; opened for CarPlay muted=${isMuted()}")
        }
    }

    @Synchronized
    fun release(user: Any) {
        if (!users.remove(user) || users.isNotEmpty() || !unmuted) return
        unmuted = false
        runCatching { setMuted(true) }
        report("Microphone: car mute put back")
    }

    @Synchronized
    fun releaseAll() = users.toList().forEach(::release)
}
