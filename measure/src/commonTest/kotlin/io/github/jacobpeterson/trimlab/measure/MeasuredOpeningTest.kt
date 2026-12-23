package io.github.jacobpeterson.trimlab.measure

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MeasuredOpeningTest {
    private val facing = Vec3(0.0, 0.0, 1.0)
    private val wall =
        WallPoints(
            left = Vec3(-1.5, 1.0, -2.0),
            right = Vec3(2.1, 1.2, -2.0),
            floor = Vec3(0.3, 0.1, -2.0),
            ceiling = Vec3(-0.4, 2.5, -2.0),
            wallNormal = facing,
        )
    private val window = corners(left = -0.5, right = 0.4, bottom = 1.0, top = 2.2)
    private val measuredWindow =
        MeasuredOpening(
            left = WallGeometry.metres(1.0),
            bottom = WallGeometry.metres(0.9),
            width = WallGeometry.metres(0.9),
            height = WallGeometry.metres(1.2),
        )

    @Test
    fun anOpeningIsMeasuredFromTheLeftEdgeAndTheFloor() {
        assertEquals(listOf(measuredWindow), measure(wall, window))
    }

    @Test
    fun theCornersCanBeTappedInAnyOrder() {
        assertEquals(listOf(measuredWindow), measure(wall, listOf(window[2], window[0], window[3], window[1])))
        assertEquals(listOf(measuredWindow), measure(wall, window.reversed()))
    }

    @Test
    fun cornersOffTheWallAreProjectedOntoIt() {
        val recessed = window.mapIndexed { index, corner -> corner - facing * (0.02 * index) }

        assertEquals(listOf(measuredWindow), measure(wall, recessed))
    }

    @Test
    fun crookedCornersAreAveragedPerSide() {
        val crooked =
            window.mapIndexed { index, corner -> if (index == 0) corner + Vec3(0.02, -0.02, 0.0) else corner }

        val opening = measure(wall, crooked).single()

        assertEquals(WallGeometry.metres(1.01), opening.left)
        assertEquals(WallGeometry.metres(1.19), opening.height)
    }

    @Test
    fun aNormalPointingIntoTheWallDoesNotMirrorTheOpening() {
        assertEquals(listOf(measuredWindow), measure(wall.copy(wallNormal = facing * -1.0), window))
    }

    @Test
    fun sizeAndPlaceSnapToWholeInchesOrCentimetres() {
        val opening =
            MeasuredOpening(
                left = WallGeometry.metres(0.507),
                bottom = WallGeometry.metres(0.921),
                width = WallGeometry.metres(0.918),
                height = WallGeometry.metres(1.226),
            )

        assertEquals(
            MeasuredOpening(Length.inches(20), Length.inches(36), Length.inches(36), Length.inches(48)),
            opening.snappedFor(UnitSystem.IMPERIAL),
        )
        assertEquals(
            MeasuredOpening(
                Length.millimetres(510),
                Length.millimetres(920),
                Length.millimetres(920),
                Length.millimetres(1230),
            ),
            opening.snappedFor(UnitSystem.METRIC),
        )
    }

    @Test
    fun anOpeningNearTheFloorIsMovedOntoItAtItsOwnSize() {
        listOf(Length.inches(4), -Length.inches(2)).forEach { bottom ->
            val door = MeasuredOpening(Length.inches(12), bottom, Length.inches(36), Length.inches(80))

            assertEquals(
                MeasuredOpening(Length.inches(12), Length.Zero, Length.inches(36), Length.inches(80)),
                door.snappedFor(UnitSystem.IMPERIAL),
            )
        }
    }

    @Test
    fun anOpeningPastTheWallsEdgeIsMovedBackOntoIt() {
        val width = Length.inches(143)
        val height = Length.inches(96, 7, 8)
        val closet = MeasuredOpening(Length.inches(94), Length.Zero, Length.inches(54), Length.inches(80))
        val fromTheLeft = closet.copy(left = -Length.inches(3))

        assertEquals(closet.copy(left = Length.inches(89)), closet.keptOn(width, height))
        assertEquals(closet.copy(left = Length.Zero), fromTheLeft.keptOn(width, height))
    }

    @Test
    fun anOpeningBiggerThanTheWallIsCutToIt() {
        val width = Length.inches(60)
        val height = Length.inches(78)
        val opening = MeasuredOpening(Length.inches(5), Length.inches(2), Length.inches(70), Length.inches(80))

        assertEquals(MeasuredOpening(Length.Zero, Length.Zero, width, height), opening.keptOn(width, height))
    }

    @Test
    fun cornersAllTappedInOneSpotAreNoOpening() {
        assertEquals(emptyList(), measure(wall, List(4) { window[0] }))
    }

    @Test
    fun anOpeningNeedsFourCorners() {
        assertFailsWith<IllegalArgumentException> { OpeningPoints(window.take(3)) }
    }

    private fun measure(
        wall: WallPoints,
        corners: List<Vec3>,
    ) = WallGeometry.measure(wall.copy(openings = listOf(OpeningPoints(corners)))).openings

    private fun corners(
        left: Double,
        right: Double,
        bottom: Double,
        top: Double,
    ) = listOf(Vec3(left, top, -2.0), Vec3(right, top, -2.0), Vec3(right, bottom, -2.0), Vec3(left, bottom, -2.0))
}
