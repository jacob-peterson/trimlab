package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardAndBattenLayoutTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val battens =
        BoardAndBatten(
            battenWidth = Length.inches(3),
            targetSpacing = Length.inches(20),
            topRailHeight = Length.inches(4),
            capHeight = Length.inches(1),
        )
    private val base = Baseboard(Length.inches(4))
    private val rail = ChairRail(centerHeight = Length.inches(40), railHeight = Length.inches(2))

    private fun design(
        vararg specs: TrimSpec,
        wall: Wall = this.wall,
    ) = WallDesign(
        wall,
        specs.mapIndexed { i, spec -> TrimLayer(LayerId("layer-$i"), spec, TrimLayer.DefaultColor) },
        UnitSystem.IMPERIAL,
    )

    private fun parts(
        design: WallDesign,
        part: Part,
    ) = design
        .layout()
        .pieces
        .filter { it.part == part }
        .map { it.bounds }

    private fun rect(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ) = Rect(Length.inches(left), Length.inches(bottom), Length.inches(right), Length.inches(top))

    @Test
    fun withoutARailItsOwnHeightSetsTheTop() {
        val low = battens.copy(top = Length.inches(60))

        assertEquals(rect(0, 59, 144, 60), parts(design(base, low), Part.RAIL).last())
        assertEquals(rect(0, 95, 144, 96), parts(design(base, battens), Part.RAIL).last())
        assertEquals(rect(0, 38, 144, 39), parts(design(base, rail, low), Part.RAIL).last())
    }

    @Test
    fun itsHeightStaysBetweenTheBaseboardAndTheCeiling() {
        fun top(height: Long) = parts(design(base, battens.copy(top = Length.inches(height))), Part.RAIL).last().top

        assertEquals(Length.inches(4 + 3 + 4 + 1), top(2))
        assertEquals(wall.height, top(200))
    }

    @Test
    fun battensStandOnTheBaseboardUnderATopRailAndCap() {
        val design = design(base, rail, battens)

        assertEquals(listOf(rect(0, 4, 144, 34)), parts(design, Part.BACKING))
        assertEquals(listOf(rect(0, 34, 144, 38), rect(0, 38, 144, 39)), parts(design, Part.RAIL))
        assertEquals(
            List(7) { Length(Length.TICKS_PER_INCH * 47 * it / 2) }.map { left ->
                Rect(left, Length.inches(4), left + Length.inches(3), Length.inches(34))
            },
            parts(design, Part.BATTEN),
        )
    }

    @Test
    fun theBoardSitsBehindTheBattensAndTheRailsInFront() {
        assertEquals(
            listOf(Part.BACKING) + List(7) { Part.BATTEN } + Part.RAIL + Part.RAIL + Part.RUN + Part.RUN,
            design(base, rail, battens).layout().pieces.map { it.part },
        )
    }

    @Test
    fun battensAndSpacingsAddUpToTheWallExactly() {
        for (width in listOf(1_000_003L, 1_170_431L, 1_219_200L, 777_777L)) {
            for (target in listOf(Length.inches(12), Length.inches(16), Length.inches(23, 7, 64))) {
                val oddWall = wall.copy(width = Length(width))
                val spec = battens.copy(battenWidth = Length(20_321), targetSpacing = target)
                val placed = parts(design(spec, wall = oddWall), Part.BATTEN)
                val spacings = placed.zipWithNext { left, right -> right.left - left.right }

                assertEquals(spec.battenCountIn(oddWall.width), placed.size)
                assertEquals(Length.Zero, placed.first().left)
                assertEquals(oddWall.width, placed.last().right)
                assertEquals(oddWall.width, (placed.map { it.width } + spacings).reduce(Length::plus))
                assertTrue(spacings.maxOf { it.ticks } - spacings.minOf { it.ticks } <= 1)
            }
        }
    }

    @Test
    fun leftoverTicksWidenTheMiddleSpacingsFirst() {
        val spec = battens.copy(battenWidth = Length(10), targetSpacing = Length(30))

        assertEquals(
            listOf(Length(30), Length(31), Length(30)),
            parts(design(spec, wall = wall.copy(width = Length(131))), Part.BATTEN).zipWithNext { left, right ->
                right.left -
                    left.right
            },
        )
    }

    @Test
    fun aRailAndCapTallerThanTheRegionLeaveNoRoomForBattens() {
        val design = design(base, rail, battens.copy(topRailHeight = Length.inches(40)))

        assertEquals(emptyList(), parts(design, Part.BATTEN))
        assertEquals(emptyList(), parts(design, Part.BACKING))
        assertEquals(listOf(rect(0, 4, 144, 38), rect(0, 38, 144, 39)), parts(design, Part.RAIL))
    }

    @Test
    fun aWallTooNarrowForTwoBattensGetsTheBoardButNoBattens() {
        val narrow = wall.copy(width = Length.inches(5))

        assertEquals(emptyList(), parts(design(battens, wall = narrow), Part.BATTEN))
        assertEquals(1, parts(design(battens, wall = narrow), Part.BACKING).size)
    }
}
