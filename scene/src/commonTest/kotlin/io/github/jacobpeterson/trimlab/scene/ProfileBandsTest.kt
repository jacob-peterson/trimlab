package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileBandsTest {
    private val paint = Rgb(0x808080)
    private val rail = Rect(Length.Zero, Length.inches(30), Length.inches(100), Length.inches(34))
    private val post = Rect(Length.inches(10), Length.Zero, Length.inches(14), Length.inches(40))

    private val Rgb.level: Int get() = (hex shr 16) and 0xFF

    @Test
    fun aFlatFaceIsOneFillInItsOwnColor() {
        assertEquals(listOf(Fill(rail, paint)), Profile.FLAT.bands(rail, Edge.TOP, paint))
    }

    @Test
    fun aBevelCatchesTheLightAlongItsTopAndFallsIntoShadowAlongItsBottom() {
        val (top, face, bottom) = Profile.BEVELED.bands(rail, Edge.TOP, paint)

        assertEquals(rail.copy(bottom = Length.inches(33)), top.rect)
        assertEquals(rail.copy(bottom = Length.inches(31), top = Length.inches(33)), face.rect)
        assertEquals(rail.copy(top = Length.inches(31)), bottom.rect)
        assertTrue(top.color.level > paint.level)
        assertEquals(paint, face.color)
        assertTrue(bottom.color.level < paint.level)
    }

    @Test
    fun aHighlightOnColouredTrimStaysTheTrimsColourInsteadOfFadingToWhite() {
        val green = Rgb(0x4F7A4A)
        val highlight =
            Profile.BEVELED
                .bands(rail, Edge.TOP, green)
                .first()
                .color

        fun Rgb.channels() = listOf(hex shr 16 and 0xFF, hex shr 8 and 0xFF, hex and 0xFF)
        val (r, g, b) = highlight.channels()

        assertTrue(g > 0x7A, "brighter than the trim")
        assertTrue(
            g - r >= 0x7A - 0x4F && g - b >= 0x7A - 0x4A,
            "as green as the trim, was ${highlight.hex.toString(16)}",
        )
    }

    @Test
    fun theBottomStripOfAFrameHasItsHighlightOnItsInnerEdge() {
        val (outer, _, inner) = Profile.BEVELED.bands(rail, Edge.BOTTOM, paint)

        assertEquals(rail.copy(top = Length.inches(31)), outer.rect)
        assertTrue(outer.color.level < paint.level)
        assertTrue(inner.color.level > paint.level)
    }

    @Test
    fun theSidesOfAnUprightBevelFaceAwayFromTheLightAlike() {
        val (left, face, right) = Profile.BEVELED.bands(post, Edge.LEFT, paint)

        assertEquals(post.copy(right = Length.inches(11)), left.rect)
        assertEquals(post.copy(left = Length.inches(13)), right.rect)
        assertEquals(paint, face.color)
        assertEquals(left.color, right.color)
        assertTrue(left.color.level < paint.level)
    }

    @Test
    fun aRoundedNoseDarkensSteadilyFromTopToBottom() {
        val bands = Profile.ROUNDED.bands(rail, Edge.TOP, paint)

        assertTrue(bands.size >= 4)
        assertTrue(bands.zipWithNext().all { (above, below) -> above.color.level > below.color.level })
        assertTrue(bands.first().color.level > paint.level && bands.last().color.level < paint.level)
    }

    @Test
    fun everyProfileFillsItsMoldingEdgeToEdgeWithoutGaps() {
        Profile.entries.forEach { profile ->
            val bands = profile.bands(rail, Edge.TOP, paint)

            assertEquals(rail.top, bands.first().rect.top, "$profile")
            assertEquals(rail.bottom, bands.last().rect.bottom, "$profile")
            assertTrue(bands.zipWithNext().all { (above, below) -> above.rect.bottom == below.rect.top }, "$profile")
            assertTrue(
                bands.zipWithNext().all { (above, below) ->
                    above.color != below.color
                },
                "$profile merges matching bands",
            )
        }
    }

    @Test
    fun colonialShowsBothHighlightsAndShadows() {
        val levels = Profile.COLONIAL.bands(rail, Edge.TOP, paint).map { it.color.level }

        assertTrue(levels.any { it > paint.level } && levels.any { it < paint.level } && paint.level in levels)
    }
}
