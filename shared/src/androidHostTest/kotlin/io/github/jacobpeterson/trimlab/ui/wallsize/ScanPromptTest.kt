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
        val asking = WallSight.entries.filter { prompt(it) == "Tap the wall's left edge" }

        assertEquals(listOf(WallSight.READY), asking)
    }

    @Test
    fun losingTrackWithNoReasonGivenStillSaysSo() {
        assertEquals("Finding its place. Move your phone slowly", prompt(WallSight.NOT_TRACKING))
    }

    @Test
    fun aMissedTapSaysSo() {
        assertEquals("That tap missed the wall. Try again", prompt(WallSight.READY, missed = true))
    }
}
