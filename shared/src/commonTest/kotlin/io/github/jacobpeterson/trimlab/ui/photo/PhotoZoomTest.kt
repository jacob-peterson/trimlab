package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PhotoZoomTest {
    private val space = Size(400f, 400f)
    private val tallPhoto = Rect(100f, 0f, 300f, 400f)

    @Test
    fun aTallPhotoFillsTheWidthAroundTheTrim() {
        val zoom = PhotoZoom.framing(Rect(120f, 250f, 280f, 350f), tallPhoto, space)

        assertEquals(0f, zoom.zoomed(Offset(100f, 0f)).x)
        assertEquals(400f, zoom.zoomed(Offset(300f, 0f)).x)
        assertEquals(200f, zoom.zoomed(Offset(0f, 300f)).y)
    }

    @Test
    fun trimTallerThanTheScreenStaysWholeInView() {
        val zoom = PhotoZoom.framing(Rect(120f, 20f, 280f, 320f), tallPhoto, space)

        assertTrue(zoom.zoomed(Offset(0f, 20f)).y >= 0f)
        assertTrue(zoom.zoomed(Offset(0f, 320f)).y <= 400f)
    }

    @Test
    fun aPhotoThatAlreadyFillsTheWidthStaysPut() {
        assertEquals(
            PhotoZoom(),
            PhotoZoom.framing(Rect(10f, 200f, 390f, 250f), Rect(0f, 50f, 400f, 350f), space),
        )
    }
}
