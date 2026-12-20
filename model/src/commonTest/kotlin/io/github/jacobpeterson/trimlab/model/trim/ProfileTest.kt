package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileTest {
    @Test
    fun everySectionSpansTheWholeFaceFromEdgeToEdge() {
        val sections = Profile.entries.flatMap { listOf(it to it.crossSection, it to it.baseboardSection) }
        sections.forEach { (profile, section) ->
            assertEquals(0.0, section.first().across, "$profile")
            assertEquals(1.0, section.last().across, "$profile")
            assertTrue(section.zipWithNext().all { (a, b) -> b.across > a.across }, "$profile runs edge to edge")
            assertTrue(section.all { it.depth >= 0.0 }, "$profile stands off the wall")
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

    @Test
    fun everyBaseboardIsAFlatBoardBelowItsTopThird() {
        Profile.entries.forEach { profile ->
            val face = profile.baseboardSection.filter { it.across >= 1.0 / 3 }

            assertEquals(1, face.map { it.depth }.distinct().size, "$profile")
            assertEquals(profile.baseboardSection.last().depth, face.first().depth, "$profile")
        }
    }

    @Test
    fun aColonialBaseboardHasABeadProudOfItsFaceOverAFilletAndACove() {
        val section = Profile.COLONIAL.baseboardSection
        val face = section.last().depth
        val head = section.filter { it.across < 1.0 / 3 }

        assertTrue(head.filter { it.across < 0.13 }.maxOf { it.depth } > face, "bead")
        assertTrue(head.zipWithNext().any { (a, b) -> a.depth == b.depth && a.depth < face }, "fillet")
        assertTrue(head.filter { it.across > 0.16 }.minOf { it.depth } < face, "cove")
    }

    @Test
    fun baseboardsUseTheirOwnSectionsAndTheRailsTheirs() {
        Profile.entries.forEach { profile ->
            assertEquals(profile.baseboardSection, Baseboard(Length.inches(5), profile).section)
            assertEquals(profile.crossSection, ChairRail(Length.inches(32), Length.inches(3), profile).section)
            assertEquals(profile.crossSection, Crown(Length.inches(4), profile).section)
        }
    }

    @Test
    fun runsAreColonialUnlessToldOtherwise() {
        val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))

        assertEquals(Profile.COLONIAL, Baseboard(Length.inches(5)).profile)
        assertEquals(Profile.COLONIAL, ChairRail.forWall(wall).profile)
        assertEquals(Profile.COLONIAL, Crown.forWall(wall).profile)
        assertEquals(Profile.FLAT, PictureFrame.forWall(wall).profile)
    }
}
