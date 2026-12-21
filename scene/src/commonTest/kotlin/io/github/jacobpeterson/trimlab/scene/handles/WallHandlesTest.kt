package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import kotlin.test.Test
import kotlin.test.assertEquals

class WallHandlesTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    private fun handles(units: UnitSystem = UnitSystem.IMPERIAL) =
        SceneBuilder().build(WallDesign(wall, emptyList(), units)).handles

    @Test
    fun theRightEdgeSetsTheWidthAndTheTopEdgeTheHeight() {
        val (width, height) = handles()

        assertEquals(HandleId.WallWidth, width.id)
        assertEquals(Axis.HORIZONTAL, width.axis)
        assertEquals(Point(wall.width, Length.inches(48)), width.at)
        assertEquals(wall.width, width.value)
        assertEquals(HandleId.WallHeight, height.id)
        assertEquals(Axis.VERTICAL, height.axis)
        assertEquals(Point(Length.inches(72), wall.height), height.at)
        assertEquals(wall.height, height.value)
    }

    @Test
    fun theWallSnapsToWholeInchesAndToStandardCeilings() {
        val (width, height) = handles()

        assertEquals(Snapped(Length.inches(150), null), width.snap(Length.inches(150, 7, 16), Length.Zero))
        assertEquals(Snapped(Length.inches(151), null), width.snap(Length.inches(150, 9, 16), Length.Zero))
        assertEquals(
            Snapped(Length.feetAndInches(9), Guide.FromGeometry(Geometry.CEILING_HEIGHT, Length.feetAndInches(9))),
            height.snap(Length.inches(107), Length.inches(2)),
        )
    }

    @Test
    fun aMetricWallSnapsToWholeCentimetres() {
        val (width) = handles(UnitSystem.METRIC)

        assertEquals(Snapped(Length.millimetres(3670), null), width.snap(Length.millimetres(3666), Length.Zero))
    }

    @Test
    fun aWallCannotBeDraggedSmallerThanAFoot() {
        val (width, height) = handles()

        assertEquals(Length.inches(12), width.snap(Length.inches(2), Length.Zero).value)
        assertEquals(Length.inches(12), height.snap(Length.Zero, Length.Zero).value)
    }

    @Test
    fun draggingAnEdgeLeavesHalfAgainAsMuchRoomBeyondIt() {
        val bounds = Rect(Length.Zero, Length.Zero, wall.width, wall.height)

        assertEquals(bounds.copy(right = Length.feetAndInches(18)), bounds.withRoomFor(HandleId.WallWidth))
        assertEquals(bounds.copy(top = Length.feetAndInches(12)), bounds.withRoomFor(HandleId.WallHeight))
        assertEquals(bounds, bounds.withRoomFor(null))
    }
}
