package com.shilapi.xcertplay.airplay

/**
 * CarPlay's instrument cluster map, sized for the MG4 dashboard (test).
 *
 * Position, size and page number come from MG4Play (Skittle6938/MG4Link), which tried them on other
 * MG4 firmware. Not checked on SWI165.
 */
object ClusterMapDisplay {
    data class Bounds(val x: Int, val y: Int, val side: Int)

    /** The page the dashboard shows navigation on. */
    const val NAVIGATION_PAGE = 1
    private const val SIDE = 260
    private const val RIGHT_OF_CENTRE = 424
    private const val BELOW_CENTRE = 32
    private const val SCALE = 2
    private const val SAFE_MARGIN = 28
    private const val PHYSICAL_MM = 60

    /** Where the map goes on a dashboard of this size. */
    fun bounds(width: Int, height: Int): Bounds {
        val side = minOf(SIDE, width, height)
        val x = (width - side + if (width >= RIGHT_OF_CENTRE + side) RIGHT_OF_CENTRE else 0) / 2
        val y = (height - side + if (height >= BELOW_CENTRE + side) BELOW_CENTRE else 0) / 2
        return Bounds(x, y, side)
    }

    /** The stream is drawn at twice the size it is shown at, so text stays sharp. */
    fun config(bounds: Bounds): AirPlayDisplayConfig {
        val pixels = bounds.side * SCALE / 8 * 8
        return AirPlayDisplayConfig(
            widthPixels = pixels,
            heightPixels = pixels,
            widthPhysicalMm = PHYSICAL_MM,
            heightPhysicalMm = PHYSICAL_MM,
            fps = 30,
            primaryInputDevice = 0,
            features = 0,
            initialUrl = "maps:/car/instrumentcluster/map",
            safeArea = AirPlayInsets(top = SAFE_MARGIN, bottom = SAFE_MARGIN, left = SAFE_MARGIN, right = SAFE_MARGIN),
            safeAreaDrawOutside = true,
        )
    }

    /** Shown only on the dashboard's navigation page, and never in reverse or with the screen off. */
    fun visible(page: Int?, gear: Int?, screenOn: Boolean): Boolean =
        page == NAVIGATION_PAGE && gear != GEAR_REVERSE && screenOn

    private const val GEAR_REVERSE = 2
}
