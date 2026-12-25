package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfileTest {
    private fun Profile.sections() = listOf(crossSection, baseboardSection, crownSection, casingSection)

    @Test
    fun everySectionSpansTheWholeFaceFromEdgeToEdge() {
        val sections = Profile.entries.flatMap { profile -> profile.sections().map { profile to it } }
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
    fun aColonialRailIsABullnoseOverAnOgeeOverABottomLip() {
        val section = Profile.COLONIAL.crossSection
        val ogee = section.filter { it.across in 0.36..0.81 }

        assertTrue(section.maxBy { it.depth }.across < 0.28, "bullnose")
        assertTrue(ogee.zipWithNext().all { (above, below) -> below.depth < above.depth }, "ogee")
        assertTrue(section.last().depth > ogee.last().depth, "lip")
    }

    @Test
    fun aCraftsmanMoldingIsASquareCapOverAFlatBoard() {
        Profile.CRAFTSMAN.sections().forEach { section ->
            val (outer, _, _, inner) = section

            assertEquals(listOf(outer.depth, inner.depth), section.map { it.depth }.distinct())
            assertTrue(outer.depth > inner.depth)
        }
    }

    @Test
    fun aCoveCrownDipsInTheMiddle() {
        val section = Profile.COVE.crownSection
        val deepest = section.minBy { it.depth }

        assertEquals(0.52, deepest.across, 0.01)
    }

    @Test
    fun profilesAreOfferedMostCommonFirst() {
        val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
        val usual =
            listOf(
                Profile.COLONIAL,
                Profile.CRAFTSMAN,
                Profile.FLAT,
                Profile.ROUNDED,
                Profile.BEVELED,
                Profile.COVE,
            )

        assertEquals(usual, Baseboard.forWall(wall).mostCommonProfiles)
        assertEquals(
            listOf(Profile.COLONIAL, Profile.COVE) + usual.drop(1).dropLast(1),
            Crown.forWall(wall).mostCommonProfiles,
        )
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
    fun aColonialBaseboardHasABeadOverAGrooveOverAnOgeeOntoItsFace() {
        val section = Profile.COLONIAL.baseboardSection
        val bead = section.filter { it.across < 0.12 }.maxOf { it.depth }
        val groove = section.filter { it.across in 0.12..0.16 }.map { it.depth }
        val ogee = section.filter { it.across in 0.16..1.0 / 3 }

        assertEquals(groove.min(), groove.max(), 1e-9, "groove")
        assertTrue(groove.first() < bead, "bead")
        assertTrue(ogee.zipWithNext().all { (above, below) -> below.depth > above.depth }, "ogee")
        assertEquals(section.last().depth, section.maxOf { it.depth })
    }

    @Test
    fun everyMoldingUsesItsOwnSections() {
        Profile.entries.forEach { profile ->
            assertEquals(profile.baseboardSection, Baseboard(Length.inches(5), profile).section)
            assertEquals(profile.crossSection, ChairRail(Length.inches(32), Length.inches(3), profile).section)
            assertEquals(profile.crownSection, Crown(Length.inches(4), profile).section)
            assertEquals(profile.casingSection, Casing(Length.inches(3), profile).section)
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
