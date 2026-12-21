package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.scene.Point
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ViewportTest {
    private val wall = Rect(Length.Zero, Length.Zero, Length.inches(144), Length.inches(96))

    private fun assertNear(
        expected: Float,
        actual: Float,
        tolerance: Float = 0.01f,
    ) {
        assertTrue(abs(expected - actual) <= tolerance, "expected $expected but was $actual")
    }

    @Test
    fun wallPointsSurviveARoundTripExactly() {
        val viewport = Viewport(wall, width = 1170f, height = 2532f, padding = 48f)
        val points =
            listOf(
                Point(Length.Zero, Length.Zero),
                Point(Length.inches(144), Length.inches(96)),
                Point(Length.inches(36, 3, 8), Length.inches(34, 1, 2)),
                Point(Length.inches(143, 63, 64), Length.inches(1, 1, 64)),
                Point(Length.millimetres(1234), Length.millimetres(917)),
            )

        for (point in points) {
            assertEquals(point, viewport.toWall(viewport.toScreen(point)))
        }
    }

    @Test
    fun screenPointsSurviveARoundTripWithinATick() {
        val viewport = Viewport(wall, width = 800f, height = 600f, padding = 24f)
        val tick = viewport.pixelsPerTick.toFloat()

        for (x in 0..800 step 37) {
            for (y in 0..600 step 41) {
                val point = ScreenPoint(x.toFloat(), y.toFloat())
                val back = viewport.toScreen(viewport.toWall(point))

                assertNear(point.x, back.x, tick)
                assertNear(point.y, back.y, tick)
            }
        }
    }

    @Test
    fun lengthsSurviveARoundTrip() {
        val viewport = Viewport(wall, width = 800f, height = 600f)
        val length = Length.inches(34, 5, 16)

        assertEquals(length, viewport.toWall(viewport.toScreen(length)))
    }

    @Test
    fun aWideCanvasKeepsTheWallsAspectRatioAndCentresItAcross() {
        val viewport = Viewport(wall, width = 2000f, height = 500f, padding = 20f)
        val screen = viewport.toScreen(wall)

        assertNear(144f / 96f, screen.width / screen.height, 0.0001f)
        assertNear(20f, screen.top)
        assertNear(480f, screen.bottom)
        assertNear(2000f - screen.right, screen.left)
    }

    @Test
    fun aTallCanvasKeepsTheWallsAspectRatioAndCentresItDown() {
        val viewport = Viewport(wall, width = 1170f, height = 2532f, padding = 48f)
        val screen = viewport.toScreen(wall)

        assertNear(144f / 96f, screen.width / screen.height, 0.0001f)
        assertNear(48f, screen.left)
        assertNear(1122f, screen.right)
        assertNear(2532f - screen.bottom, screen.top)
    }

    @Test
    fun theFloorIsAtTheBottomOfTheScreen() {
        val viewport = Viewport(wall, width = 600f, height = 400f)

        val floor = viewport.toScreen(Point(Length.Zero, Length.Zero))
        val ceiling = viewport.toScreen(Point(Length.Zero, Length.inches(96)))

        assertNear(400f, floor.y)
        assertNear(0f, ceiling.y)
    }

    @Test
    fun boundsAwayFromTheOriginMapLikeBoundsAtIt() {
        val offset = Rect(Length.inches(10), Length.inches(20), Length.inches(154), Length.inches(116))
        val atOrigin = Viewport(wall, width = 600f, height = 400f).toScreen(wall)
        val shifted = Viewport(offset, width = 600f, height = 400f).toScreen(offset)

        assertEquals(atOrigin, shifted)
    }

    @Test
    fun rejectsEmptyBoundsAndCanvasesWithNoRoomInsideThePadding() {
        assertFailsWith<IllegalArgumentException> {
            Viewport(wall.copy(right = Length.Zero), width = 600f, height = 400f)
        }
        assertFailsWith<IllegalArgumentException> {
            Viewport(wall, width = 600f, height = 40f, padding = 20f)
        }
        assertFailsWith<IllegalArgumentException> {
            Viewport(wall, width = 600f, height = 400f, padding = -1f)
        }
    }

    @Test
    fun fitsWhenTheCanvasIsLargerThanItsPadding() {
        assertNotNull(Viewport.fitting(wall, width = 21f, height = 21f, padding = 10f))
    }

    @Test
    fun doesNotFitWhileEitherSideIsWithinThePadding() {
        assertNull(Viewport.fitting(wall, width = 20f, height = 400f, padding = 10f))
        assertNull(Viewport.fitting(wall, width = 400f, height = 20f, padding = 10f))
    }

    @Test
    fun doesNotFitAWallWithNoArea() {
        assertNull(Viewport.fitting(wall.copy(right = Length.Zero), 400f, 400f, 10f))
    }
}
