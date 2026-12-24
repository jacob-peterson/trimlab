package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlatsAndGridLayoutTest {
    private val wall = Wall(width = Length.inches(98), height = Length.inches(98))
    private val slats = Slats(slatWidth = Length.inches(2), targetGap = Length.inches(1))
    private val grid = GridPanel(Length.inches(2), Length.inches(22), Length.inches(30))
    private val window =
        Opening(
            OpeningId("window"),
            OpeningKind.WINDOW,
            left = Length.inches(30),
            width = Length.inches(38),
            height = Length.inches(38),
            bottom = Length.inches(30),
        )

    private fun parts(
        spec: TrimSpec,
        part: Part,
        openings: List<Opening> = emptyList(),
    ) = WallDesign(
        wall,
        listOf(TrimLayer(LayerId("trim"), spec, TrimLayer.DefaultColor)),
        UnitSystem.IMPERIAL,
        openings = openings,
    ).layout().pieces.filter { it.part == part }.map { it.bounds }

    private fun rect(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ) = Rect(Length.inches(left), Length.inches(bottom), Length.inches(right), Length.inches(top))

    @Test
    fun slatsRunEvenlyFromOneEndOfTheWallToTheOther() {
        val placed = parts(slats, Part.SLAT)

        assertEquals(33, placed.size)
        assertEquals(rect(0, 0, 2, 98), placed.first())
        assertEquals(rect(96, 0, 98, 98), placed.last())
        assertEquals(setOf(Length.inches(1)), placed.zipWithNext { a, b -> b.left - a.right }.toSet())
    }

    @Test
    fun slatsKeepToTheirOwnHeight() {
        val placed = parts(slats.copy(top = Length.inches(40)), Part.SLAT)

        assertEquals(setOf(Length.inches(40)), placed.map { it.top }.toSet())
    }

    @Test
    fun aGridHasRailsRightAcrossAndBattensCutBetweenThem() {
        assertEquals(
            listOf(rect(0, 0, 98, 2), rect(0, 32, 98, 34), rect(0, 64, 98, 66), rect(0, 96, 98, 98)),
            parts(grid, Part.RAIL),
        )
        val battens = parts(grid, Part.BATTEN)
        assertEquals(5 * 3, battens.size)
        assertEquals(listOf(rect(0, 2, 2, 32), rect(0, 34, 2, 64), rect(0, 66, 2, 96)), battens.take(3))
        assertEquals(setOf(0L, 24, 48, 72, 96).map { Length.inches(it) }.toSet(), battens.map { it.left }.toSet())
    }

    @Test
    fun nothingCrossesAWindowOrOverlapsAnotherPiece() {
        val hole = rect(30, 30, 68, 68)
        val rails = parts(grid, Part.RAIL, listOf(window))
        val battens = parts(grid, Part.BATTEN, listOf(window))
        val slatted = parts(slats, Part.SLAT, listOf(window))

        assertTrue((rails + battens + slatted).none { it.intersect(hole) != null })
        assertTrue(battens.none { batten -> rails.any { it.intersect(batten) != null } })
        assertTrue(slatted.any { it.top == hole.bottom } && slatted.any { it.bottom == hole.top })
    }
}
