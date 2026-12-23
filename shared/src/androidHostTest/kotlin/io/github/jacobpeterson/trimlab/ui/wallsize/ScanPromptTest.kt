package io.github.jacobpeterson.trimlab.ui.wallsize

import com.google.ar.core.TrackingFailureReason
import io.github.jacobpeterson.trimlab.measure.WallTap
import kotlin.test.Test
import kotlin.test.assertEquals

class ScanPromptTest {
    private fun prompt(
        sight: WallSight,
        missed: Boolean = false,
    ) = scanPrompt(sight, TrackingFailureReason.NONE, missed, WallTap.LEFT)

    @Test
    fun aTapIsAskedForOnlyWhenItCanLand() {
        val asking = WallSight.entries.filter { prompt(it).startsWith("Tap") }

        assertEquals(WallSight.entries.filter { it.canTap }, asking)
    }

    @Test
    fun losingTrackWithNoReasonGivenStillSaysSo() {
        assertEquals("Finding its place. Move your phone slowly", prompt(WallSight.NOT_TRACKING))
    }

    @Test
    fun aMissedTapSaysSo() {
        assertEquals("That tap missed. Try again", prompt(WallSight.ON_WALL, missed = true))
    }

    @Test
    fun withOnlyTheFloorFoundTheCornersAreAskedForOnTheFloor() {
        assertEquals("Tap the wall's bottom left corner, on the floor", prompt(WallSight.ON_FLOOR))
    }

    @Test
    fun thePhotoAsksToStepBackUntilTheCornersAreInView() {
        assertEquals(
            "For a photo of the wall, step back until all four corners are in view",
            photoPrompt(WallSight.ON_WALL, inView = false),
        )
        assertEquals("Take a photo to see your trim in the room", photoPrompt(WallSight.ON_FLOOR, inView = true))
    }

    @Test
    fun losingTheWallBeforeThePhotoStillOffersToSkipIt() {
        assertEquals(
            "Lost sight of the wall. Skip the photo, or go back to scan again",
            photoPrompt(WallSight.UNRELIABLE, inView = false),
        )
    }
}
