package io.github.jacobpeterson.trimlab.measure

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PhotoCameraTest {
    private val lens =
        Lens(focalX = 1000.0, focalY = 1000.0, centerX = 960.0, centerY = 720.0, width = 1920.0, height = 1440.0)
    private val camera = PhotoCamera(Vec3(0.0, 1.2, 2.0), Vec3(1.0, 0.0, 0.0), Vec3.Up, lens)
    private val corners =
        WallCorners(
            topLeft = Vec3(-1.5, 2.4, -2.0),
            topRight = Vec3(1.0, 2.4, -2.0),
            bottomRight = Vec3(1.0, 0.0, -2.0),
            bottomLeft = Vec3(-1.5, 0.0, -2.0),
        )

    private fun assertAt(
        across: Double,
        down: Double,
        actual: PhotoPoint?,
    ) {
        assertNotNull(actual)
        assertEquals(across, actual.across, 1e-9)
        assertEquals(down, actual.down, 1e-9)
    }

    @Test
    fun aPointStraightAheadIsAtTheLensCenter() = assertAt(0.5, 0.5, camera.onPhoto(Vec3(0.0, 1.2, -2.0)))

    @Test
    fun rightIsAcrossThePhotoAndUpIsTowardItsTop() =
        assertAt((960.0 + 250) / 1920, (720.0 - 125) / 1440, camera.onPhoto(Vec3(1.0, 1.7, -2.0)))

    @Test
    fun aPointBehindTheCameraOrAtItIsNotInThePhoto() {
        assertNull(camera.onPhoto(Vec3(0.0, 1.2, 3.0)))
        assertNull(camera.onPhoto(camera.place))
        assertNull(camera.onPhoto(corners.copy(topRight = Vec3(1.0, 2.4, 5.0))))
    }

    @Test
    fun aPhoneHeldUprightTurnsItsSidewaysPhotoOnce() {
        val sideways = camera.copy(right = Vec3.Up * -1.0, up = Vec3(1.0, 0.0, 0.0))
        val upright = sideways.turnedClockwise(sideways.turnsToUpright)

        assertEquals(1, sideways.turnsToUpright)
        assertEquals(1440.0, upright.lens.width)
        assertAt((720.0 + 250) / 1440, (960.0 - 125) / 1920, upright.onPhoto(Vec3(1.0, 1.7, -2.0)))
    }

    @Test
    fun turningThePhotoMovesItsTopToTheRight() {
        val point = Vec3(0.7, 1.9, -2.0)
        val before = assertNotNull(camera.onPhoto(point))

        assertAt(1 - before.down, before.across, camera.turnedClockwise(1).onPhoto(point))
        assertAt(1 - before.across, 1 - before.down, camera.turnedClockwise(2).onPhoto(point))
    }

    @Test
    fun aPhoneOnEitherSideOrUpsideDownComesOutUpright() {
        (0..3).forEach { turns ->
            val held = camera.turnedClockwise(turns)

            assertEquals((4 - turns) % 4, held.turnsToUpright)
        }
    }

    @Test
    fun theCornersAreInViewOnlyWhenAllFourAre() {
        assertEquals(true, camera.onPhoto(corners)?.areInView)
        assertEquals(false, camera.copy(place = Vec3(0.0, 1.2, -1.0)).onPhoto(corners)?.areInView)
        assertEquals(false, camera.copy(place = Vec3(2.0, 1.2, 0.5)).onPhoto(corners)?.areInView)
    }

    @Test
    fun edgesTappedTheWrongWayRoundStillComeOutLeftToRight() {
        val swapped = WallCorners(corners.topRight, corners.topLeft, corners.bottomLeft, corners.bottomRight)

        assertEquals(camera.onPhoto(corners), camera.onPhoto(swapped))
    }
}
