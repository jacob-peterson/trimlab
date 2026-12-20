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
    fun colonialIsABeadOverACoveOverASmallerBead() {
        val section = Profile.COLONIAL.crossSection

        fun deepestBetween(range: ClosedFloatingPointRange<Double>) =
            section.filter { it.across in range }.maxOf { it.depth }

        fun shallowestBetween(range: ClosedFloatingPointRange<Double>) =
            section.filter { it.across in range }.minOf { it.depth }

        val topBead = deepestBetween(0.0..0.36)
        val cove = shallowestBetween(0.43..0.66)
        val lowerBead = deepestBetween(0.66..0.9)

        assertEquals(section.maxOf { it.depth }, topBead)
        assertTrue(cove < lowerBead && lowerBead < topBead)
    }

    @Test
    fun colonialHasFlatFilletsUnderTheTopBeadAndAtTheBottomLip() {
        val fillets =
            Profile.COLONIAL.crossSection
                .zipWithNext()
                .filter { (a, b) -> a.depth == b.depth }

        assertEquals(listOf(0.37, 0.91), fillets.map { (a, _) -> a.across })
    }
}
