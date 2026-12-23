package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.scene.Point
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WarpedViewTest {
    private val bounds = Rect(Length.Zero, Length.Zero, Length.inches(144), Length.inches(96))
    private val leaning =
        ScreenQuad(ScreenPoint(50f, 40f), ScreenPoint(350f, 100f), ScreenPoint(350f, 200f), ScreenPoint(50f, 280f))
    private val view = assertNotNull(WarpedView.onto(leaning, bounds))

    @Test
    fun theWallsCornersLandOnThePhotosCorners() {
        assertNear(leaning.topLeft, view.toScreen(Point(bounds.left, bounds.top)))
        assertNear(leaning.bottomRight, view.toScreen(Point(bounds.right, bounds.bottom)))
    }

    @Test
    fun aTouchFindsTheSpotOnTheWallThatIsDrawnUnderIt() {
        val spot = Point(Length.inches(100), Length.inches(32))

        val touched = assertNotNull(view.toWall(view.toScreen(spot)))

        assertNear(spot.x, touched.x)
        assertNear(spot.y, touched.y)
    }

    @Test
    fun theSameFingerTravelsFurtherOnTheFarEndOfTheWall() {
        fun rise(x: Float) = assertNotNull(view.travel(ScreenPoint(x, 160f), ScreenPoint(x, 150f))).y

        assertTrue(rise(330f) > rise(70f) * 2)
        assertTrue(view.toWall(24f, ScreenPoint(330f, 150f)) > view.toWall(24f, ScreenPoint(70f, 150f)))
    }

    @Test
    fun pastTheHorizonThereIsNoWall() {
        assertNull(view.toWall(ScreenPoint(5000f, 150f)))
    }

    @Test
    fun crossedCornersHoldNoWall() {
        assertNull(WarpedView.onto(leaning.copy(topLeft = leaning.topRight, topRight = leaning.topLeft), bounds))
    }

    private fun assertNear(
        expected: ScreenPoint,
        actual: ScreenPoint,
    ) {
        assertEquals(expected.x, actual.x, 0.01f)
        assertEquals(expected.y, actual.y, 0.01f)
    }

    private fun assertNear(
        expected: Length,
        actual: Length,
    ) = assertTrue(abs((expected - actual).ticks) < Length.inches(0, 1, 32).ticks, "$expected but was $actual")
}
