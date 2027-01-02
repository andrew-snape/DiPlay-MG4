package com.shilapi.xcertplay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Download to iPhone window on the car's screen: its QR code was cut off at the bottom (photo, 2027-01-02). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w1920dp-h720dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportDownloadViewTest {
    private val url = "http://192.168.43.1:40000/0123456789abcdef0123456789abcdef"

    /** Laid out in a window [height] high with Full screen off, less the Close button's row. */
    private fun show(height: Int): Pair<View, ImageView> {
        val activity = Robolectric.buildActivity(DiPlayActivity::class.java).get()
        val status = TextView(activity).apply { text = "Waiting for the iPhone"; setTextColor(Color.WHITE) }
        val view = activity.reportDownloadView(url, status, height) as ViewGroup
        view.measure(View.MeasureSpec.makeMeasureSpec(980, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height - 100, View.MeasureSpec.AT_MOST))
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        return view to view.getChildAt(0) as ImageView
    }

    @Test fun theWholeCodeFits() {
        for (height in listOf(720, 660, 560)) {
            val (view, qr) = show(height)
            assertTrue("$height: ${qr.bottom} of ${view.height}", qr.top >= 0 && qr.bottom <= view.height)
            val picture = qr.drawable
            assertTrue("$height: not cropped", picture.intrinsicWidth <= qr.width && picture.intrinsicHeight <= qr.height)
            assertTrue("$height: big enough to scan", picture.intrinsicHeight >= 300)
        }
    }

    @Test fun everyModuleIsDrawn() {
        val (view, qr) = show(660)
        val shot = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(shot).apply { drawColor(Color.rgb(21, 30, 44)) })
        System.getenv("QR_SHOT")?.let { f -> java.io.File(f).outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        val code = QrCode.encode(url)
        val scale = qr.drawable.intrinsicWidth / (code.size + 8)
        val left = qr.left + (qr.width - qr.drawable.intrinsicWidth) / 2
        val top = qr.top + (qr.height - qr.drawable.intrinsicHeight) / 2
        for (y in 0 until code.size) for (x in 0 until code.size) {
            val at = shot.getPixel(left + (x + 4) * scale + scale / 2, top + (y + 4) * scale + scale / 2)
            assertEquals("$x,$y", if (code.isDark(x, y)) Color.BLACK else Color.WHITE, at)
        }
    }
}
