package io.github.jacobpeterson.trimlab.ui.canvas

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.scene.SceneElement.Floor
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.layers.whole
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FloorTest {
    private val width = Length.inches(120)
    private val floor =
        Floor(
            left = Length.Zero,
            right = width,
            level = Length.Zero,
            seams = listOf(Length.inches(30), Length.inches(60), Length.inches(90)),
            back = Rgb(0xAAAAAA),
            front = Rgb(0xCCCCCC),
            seam = Rgb(0x888888),
        )
    private val wall = Rect(Length.Zero, Length.Zero, width, Length.inches(96))
    private val whole = Viewport(wall, 400f, 340f, 12f)
    private val zoomed = Viewport(wall.copy(top = Length.inches(10)), 400f, 340f, 12f)

    @Test
    fun theBackEdgeRunsAlongTheFootOfTheWall() {
        val shape = floor.onScreen(whole, 200f, 12f)
        val foot = whole.toScreen(wall)

        assertEquals(foot.left, shape.backLeft.x, 0.01f)
        assertEquals(foot.right, shape.backRight.x, 0.01f)
        assertEquals(foot.bottom, shape.backLeft.y, 0.01f)
        assertEquals(foot.bottom, shape.backRight.y, 0.01f)
    }

    @Test
    fun theFloorIsTheSameDepthOnScreenHoweverFarTheWallIsZoomed() {
        listOf(whole, zoomed).forEach { viewport ->
            val shape = floor.onScreen(viewport, 200f, 12f)

            assertEquals(12f, shape.frontLeft.y - shape.backLeft.y, 0.01f)
            assertEquals(12f, shape.frontRight.y - shape.backRight.y, 0.01f)
        }
    }

    @Test
    fun theFrontEdgeWidensEvenlyAroundTheVanishingPoint() {
        val shape = floor.onScreen(whole, 200f, 12f)

        assertTrue(shape.frontLeft.x < shape.backLeft.x && shape.frontRight.x > shape.backRight.x)
        assertEquals(200f - shape.frontLeft.x, shape.frontRight.x - 200f, 0.01f)
    }

    @Test
    fun boardSeamsRunTowardTheViewerAndFanOutFromTheMiddle() {
        val seams = floor.onScreen(whole, 200f, 12f).seams
        val (left, middle, right) = seams.map { (back, front) -> front.x - back.x }

        assertEquals(3, seams.size)
        assertEquals(0f, middle, 0.01f)
        assertTrue(left < 0f && right > 0f)
        assertEquals(abs(left), right, 0.01f)
    }
}
