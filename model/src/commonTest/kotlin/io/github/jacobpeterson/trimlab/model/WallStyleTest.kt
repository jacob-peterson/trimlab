package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.style.WallStyle
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class WallStyleTest {
    private val blank = wall(feet = 12, high = 8)
    private val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12))
    private val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(100))
    private val fireplace = Opening(OpeningId("fireplace"), OpeningKind.FIREPLACE, Length.inches(60))
    private val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(70))

    private val walls =
        listOf(4L, 6L, 8L, 10L, 12L, 16L, 19L, 24L).flatMap { feet -> listOf(7L, 8L, 9L, 12L).map { wall(feet, it) } }

    private fun wall(
        feet: Long,
        high: Long,
    ) = WallDesign(Wall(Length.feetAndInches(feet), Length.feetAndInches(high)), emptyList(), UnitSystem.IMPERIAL)

    private inline fun <reified T> WallDesign.all(): List<T> = layers.mapNotNull { it.spec as? T }

    @Test
    fun noStyleBringsAProblemToAnyWall() {
        val holes =
            listOf(emptyList(), listOf(door), listOf(window), listOf(door, window), listOf(fireplace), listOf(outlet))
        for (style in WallStyle.entries) {
            for (wall in walls) {
                for (openings in holes) {
                    val before = wall.copy(openings = openings)
                    val brought = style.on(before).validate() - before.validate().toSet()

                    assertEquals(emptyList(), brought, "$style on ${wall.wall} with $openings")
                }
            }
        }
    }

    @Test
    fun everyStyleLooksDifferentAndDressesTheWall() {
        val styled = WallStyle.entries.map { it.on(blank) }

        assertEquals(styled.size, styled.toSet().size)
        assertTrue(styled.all { it.layers.isNotEmpty() })
    }

    @Test
    fun aStyleKeepsTheWallAndItsOpenings() {
        val before = blank.copy(units = UnitSystem.METRIC, openings = listOf(door, window, outlet))
        for (style in WallStyle.entries) {
            val after = style.on(before)

            assertEquals(before.wall, after.wall)
            assertEquals(before.units, after.units)
            assertEquals(
                before.openings,
                after.openings.take(3).zip(before.openings) { a, b -> a.copy(color = b.color) },
            )
        }
    }

    @Test
    fun tryingOneStyleAfterAnotherLeavesNothingBehind() {
        for (first in WallStyle.entries) {
            for (second in WallStyle.entries) {
                assertEquals(second.on(blank), second.on(first.on(blank)), "$first then $second")
            }
        }
    }

    @Test
    fun aFireplaceAlreadyOnTheWallIsUsedAndGetsAMantel() {
        for (style in WallStyle.entries) {
            val styled = style.on(blank.copy(openings = listOf(fireplace)))

            assertEquals(listOf(fireplace), styled.openings, "$style")
            assertEquals(1, styled.all<Mantel>().size, "$style")
        }
    }

    @Test
    fun theLibraryHasMatchingBookcasesOnBothSidesOfTheFireplace() {
        val styled = WallStyle.MOODY_LIBRARY.on(blank)
        val hearth = styled.openings.single()
        val (left, right) = styled.all<BuiltIn>().sortedBy { it.left }

        assertEquals(left.width, right.width)
        assertEquals(setOf(ShelfContents.STYLED), setOf(left.contents, right.contents))
        assertTrue(left.right < hearth.left && hearth.right < right.left)
    }

    @Test
    fun theFarmhouseShelvesLineUpWithTheTopOfTheBeam() {
        val styled = WallStyle.MODERN_FARMHOUSE.on(blank)
        val beam = styled.openings.single().top + styled.all<Mantel>().single().height

        assertEquals(listOf(beam, beam), styled.all<Shelves>().map { it.bottom + it.thickness })
    }

    @Test
    fun theTelevisionHangsAboveTheCabinets() {
        val styled = WallStyle.JAPANDI.on(blank)

        assertTrue(styled.all<Television>().single().bottom > styled.all<BuiltIn>().single().top)
    }

    @Test
    fun theParisianMirrorRestsOnTheMantelBetweenItsSconces() {
        val styled = WallStyle.PARISIAN.on(blank)
        val mirror = styled.all<Mirror>().single()
        val sconces = styled.all<Sconces>().single()

        assertEquals(styled.openings.single().top + styled.all<Mantel>().single().height, mirror.bottom)
        assertEquals(mirror.centre, sconces.centre)
    }

    @Test
    fun everyVaseInAStyleStandsOnTheWall() {
        for (style in WallStyle.entries) {
            for (wall in walls) {
                val vases = style.on(wall).all<Vase>()

                assertTrue(
                    vases.all { it.left >= Length.Zero && it.right <= wall.wall.width && it.top <= wall.wall.height },
                    "$style on ${wall.wall}",
                )
            }
        }
    }

    @Test
    fun aHigherCeilingGetsATallerBaseboard() {
        fun baseboardOn(wall: WallDesign) =
            WallStyle.CLASSIC_COLONIAL
                .on(wall)
                .all<Baseboard>()
                .single()
                .height

        assertTrue(baseboardOn(wall(feet = 12, high = 10)) > baseboardOn(blank))
    }

    @Test
    fun aNewFireplaceStaysClearOfDoorsAndWindowsAllTheWayUp() {
        for (style in WallStyle.entries) {
            for (wall in walls) {
                val styled = style.on(wall.copy(openings = listOf(door, window)))
                val hearth = styled.openings.firstOrNull { it.kind == OpeningKind.FIREPLACE } ?: continue
                val reach = styled.all<Mantel>().single().reach

                assertTrue(
                    listOf(door, window).none { hearth.left - reach < it.right && it.left < hearth.right + reach },
                    "$style on ${wall.wall}",
                )
            }
        }
    }

    @Test
    fun aNewFireplaceMovesToTheWidestGapWhenAWindowIsInTheMiddle() {
        val middle = window.copy(left = Length.inches(84))
        val styled = WallStyle.WARM_MINIMAL.on(wall(feet = 16, high = 9).copy(openings = listOf(door, middle)))

        assertTrue(styled.openings.single { it.kind == OpeningKind.FIREPLACE }.left > middle.right)
    }

    @Test
    fun aNarrowWallGoesWithoutTheFireplace() {
        val styled = WallStyle.WARM_MINIMAL.on(wall(feet = 4, high = 8))

        assertEquals(emptyList(), styled.openings)
        assertNotEquals(blank.wallColor, styled.wallColor)
    }
}
