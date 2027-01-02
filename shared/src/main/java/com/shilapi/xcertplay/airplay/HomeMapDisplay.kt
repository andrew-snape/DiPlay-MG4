package com.shilapi.xcertplay.airplay

/** Apple Maps for a card on the SnapeOS home screen, which asks for it by size. Not tried in a car. */
object HomeMapDisplay {
    private const val MIN_SIDE = 160
    private const val MAX_WIDTH = 960
    private const val MAX_HEIGHT = 720

    /** The MG4's centre screen: 1920 pixels across about 290 mm. */
    private const val MM_PER_PIXEL = 290.0 / 1920
    private const val SAFE_MARGIN = 12

    /** Drawn pixel for pixel in the card, or null when the size asked for is none or makes no sense. */
    fun config(width: Int, height: Int): AirPlayDisplayConfig? {
        if (width !in MIN_SIDE..MAX_WIDTH || height !in MIN_SIDE..MAX_HEIGHT) return null
        val wide = width / 8 * 8
        val high = height / 8 * 8
        return AirPlayDisplayConfig(
            widthPixels = wide,
            heightPixels = high,
            widthPhysicalMm = (wide * MM_PER_PIXEL).toInt(),
            heightPhysicalMm = (high * MM_PER_PIXEL).toInt(),
            fps = 30,
            primaryInputDevice = 0,
            features = 0,
            initialUrl = "maps:/car/instrumentcluster/map",
            safeArea = AirPlayInsets(top = SAFE_MARGIN, bottom = SAFE_MARGIN, left = SAFE_MARGIN, right = SAFE_MARGIN),
            safeAreaDrawOutside = true,
        )
    }
}
