package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.test.Test
import kotlin.test.assertEquals

class ChairRailTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun defaultsToAThirdOfTheWallHeight() {
        val rail = ChairRail.forWall(wall, railHeight = Length.inches(3))

        assertEquals(Length.feetAndInches(2, 8), rail.centerHeight)
        assertEquals(Profile.COLONIAL, rail.profile)
    }

    @Test
    fun defaultDropsRemainderTicksInsteadOfRounding() {
        val shortWall = Wall(width = Length.inches(10), height = Length(10))

        assertEquals(Length(3), ChairRail.forWall(shortWall, Length(2)).centerHeight)
    }

    @Test
    fun edgesSitEitherSideOfTheCentre() {
        val rail = ChairRail(centerHeight = Length.inches(36), railHeight = Length.inches(3))

        assertEquals(Length.inches(34, 1, 2), rail.bottom)
        assertEquals(Length.inches(37, 1, 2), rail.top)
    }

    @Test
    fun oddTickHeightKeepsItsFullHeight() {
        val rail = ChairRail(centerHeight = Length(1_001), railHeight = Length(5))

        assertEquals(Length(5), rail.top - rail.bottom)
    }
}
