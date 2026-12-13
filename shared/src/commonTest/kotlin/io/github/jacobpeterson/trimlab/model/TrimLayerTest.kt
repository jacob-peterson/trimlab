package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class TrimLayerTest {
    private val white = Rgb(255, 255, 255)
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))

    @Test
    fun chairRailDefaultsToAThirdOfTheWallHeight() {
        val rail = ChairRail.forWall(wall, railHeight = Length.inches(3))

        assertEquals(Length.feetAndInches(2, 8), rail.centerHeight)
        assertEquals(Profile.FLAT, rail.profile)
    }

    @Test
    fun chairRailDefaultDropsRemainderTicksInsteadOfRounding() {
        val shortWall = Wall(width = Length.inches(10), height = Length(10))

        assertEquals(Length(3), ChairRail.forWall(shortWall, Length(2)).centerHeight)
    }

    @Test
    fun chairRailEdgesSitEitherSideOfTheCentre() {
        val rail = ChairRail(centerHeight = Length.inches(36), railHeight = Length.inches(3))

        assertEquals(Length.inches(34, 1, 2), rail.bottom)
        assertEquals(Length.inches(37, 1, 2), rail.top)
    }

    @Test
    fun chairRailWithAnOddTickHeightKeepsItsFullHeight() {
        val rail = ChairRail(centerHeight = Length(1_001), railHeight = Length(5))

        assertEquals(Length(5), rail.top - rail.bottom)
    }

    @Test
    fun layersCarryTheirSpecIdAndColour() {
        val spec = Baseboard(height = Length.inches(5, 1, 4), profile = Profile.COLONIAL)
        val layer = TrimLayer(LayerId("base"), spec, white)

        assertIs<Baseboard>(layer.spec)
        assertEquals(Profile.COLONIAL, layer.spec.profile)
        assertEquals(LayerId("base"), layer.id)
        assertEquals(white, layer.color)
    }

    @Test
    fun specsAreMatchedExhaustively() {
        val specs: List<TrimSpec> = listOf(
            Baseboard(Length.inches(5)),
            ChairRail.forWall(wall, Length.inches(3)),
        )

        val names = specs.map {
            when (it) {
                is Baseboard -> "baseboard"
                is ChairRail -> "chair rail"
            }
        }

        assertEquals(listOf("baseboard", "chair rail"), names)
    }

    @Test
    fun designKeepsLayersInOrder() {
        val base = TrimLayer(LayerId("base"), Baseboard(Length.inches(5)), white)
        val rail = TrimLayer(LayerId("rail"), ChairRail.forWall(wall, Length.inches(3)), white)

        val design = WallDesign(wall, listOf(base, rail), UnitSystem.IMPERIAL)

        assertEquals(listOf(LayerId("base"), LayerId("rail")), design.layers.map { it.id })
    }

    @Test
    fun colourChannelsMustBeInRange() {
        assertFailsWith<IllegalArgumentException> { Rgb(256, 0, 0) }
        assertFailsWith<IllegalArgumentException> { Rgb(0, -1, 0) }
    }
}
