package io.github.jacobpeterson.trimlab.model.trim

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileTest {
    @Test
    fun everySectionSpansTheWholeFaceFromEdgeToEdge() {
        Profile.entries.forEach { profile ->
            assertEquals(0.0, profile.crossSection.first().across, "$profile")
            assertEquals(1.0, profile.crossSection.last().across, "$profile")
            assertTrue(
                profile.crossSection.zipWithNext().all { (a, b) ->
                    b.across > a.across
                },
                "$profile runs edge to edge",
            )
            assertTrue(profile.crossSection.all { it.depth >= 0.0 }, "$profile stands off the wall")
        }
    }

    @Test
    fun aFlatBoardIsOneFace() {
        assertEquals(
            1,
            Profile.FLAT.crossSection
                .map { it.depth }
                .distinct()
                .size,
        )
    }

    @Test
    fun aBevelRisesAndFallsAQuarterOfTheFaceAtFortyFiveDegrees() {
        val (top, face, _, bottom) = Profile.BEVELED.crossSection

        assertEquals(face.across - top.across, face.depth - top.depth)
        assertEquals(face.depth, Profile.BEVELED.crossSection[2].depth)
        assertEquals(bottom.depth, top.depth)
    }

    @Test
    fun aRoundedNoseIsDeepestInTheMiddle() {
        val deepest = Profile.ROUNDED.crossSection.maxBy { it.depth }

        assertEquals(0.5, deepest.across)
    }

    @Test
    fun colonialStepsUpToItsFaceAndBackDown() {
        val depths = Profile.COLONIAL.crossSection.map { it.depth }
        val peak = depths.indexOf(depths.max())

        assertTrue(depths.take(peak + 1).zipWithNext().all { (a, b) -> b >= a })
        assertTrue(depths.drop(peak).zipWithNext().all { (a, b) -> b <= a })
        assertTrue(depths.zipWithNext().any { (a, b) -> a == b && a < depths.max() }, "a fillet between the curves")
    }
}
