package com.shilapi.xcertplay.media

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtworkImageTest {
    @Test fun decodesNoLargerThanNeededAndKeepsTheShape() {
        assertEquals(1, ArtworkImage.sampleSize(600, 600))
        assertEquals(2, ArtworkImage.sampleSize(1200, 1200))
        assertEquals(1, ArtworkImage.sampleSize(-1, -1))
        assertEquals(512 to 512, ArtworkImage.fit(600, 600))
        assertEquals(512 to 256, ArtworkImage.fit(1000, 500))
        assertEquals(300 to 200, ArtworkImage.fit(300, 200))
        assertEquals(1 to 512, ArtworkImage.fit(1, 5000))
    }
}
