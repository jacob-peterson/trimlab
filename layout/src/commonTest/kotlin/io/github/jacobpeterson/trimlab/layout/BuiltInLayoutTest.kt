package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuiltInLayoutTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val builtIn = BuiltIn.forWall(wall)

    private fun pieces(spec: BuiltIn = builtIn) =
        WallDesign(
            wall,
            listOf(
                TrimLayer(LayerId("baseboard"), Baseboard.forWall(wall), TrimLayer.DefaultColor),
                TrimLayer(LayerId("built-in"), spec, TrimLayer.DefaultColor),
            ),
            UnitSystem.IMPERIAL,
        ).layout().pieces

    private fun List<Piece>.of(part: Part) = filter { it.part == part }.map { it.bounds }

    @Test
    fun theBaseboardStopsOnBothSides() {
        assertEquals(
            listOf(Length.Zero to builtIn.left, builtIn.right to wall.width),
            pieces().of(Part.RUN).map { it.left to it.right },
        )
    }

    @Test
    fun everyPieceStaysInsideTheBuiltIn() {
        for (style in BuiltInStyle.entries) {
            val spec = builtIn.withStyle(style)
            val area = Rect(spec.left, Length.Zero, spec.right, spec.top)
            val parts = pieces(spec).filter { it.part != Part.RUN }
            assertTrue(parts.all { it.bounds.intersect(area) == it.bounds }, "$style")
        }
    }

    @Test
    fun doorsAreAllTheSameSizeAndOnlyOnCabinets() {
        assertEquals(
            1,
            pieces()
                .of(Part.DOOR_PANEL)
                .map { it.width to it.height }
                .distinct()
                .size,
        )
        assertEquals(4, pieces().of(Part.DOOR_PANEL).size)
        assertEquals(emptyList(), pieces(builtIn.withStyle(BuiltInStyle.BOOKCASE)).of(Part.DOOR_PANEL))
    }

    @Test
    fun contentsStandOnTheShelvesInEverySection() {
        val filled = builtIn.copy(contents = ShelfContents.STYLED)
        val boards = pieces(filled).of(Part.CABINET_SHELF)
        val contents = pieces(filled).of(Part.SHELF_CONTENTS)

        assertEquals(filled.bays * (filled.shelves + 1), contents.size)
        assertTrue(contents.all { it.bottom == filled.cabinetHeight || boards.any { board -> board.top == it.bottom } })
        assertEquals(emptyList(), pieces(filled.withStyle(BuiltInStyle.CABINETS)).of(Part.SHELF_CONTENTS))
        assertEquals(emptyList(), pieces().of(Part.SHELF_CONTENTS))
    }

    @Test
    fun shelvesAreEvenlySpaced() {
        val undersides =
            pieces(builtIn.withStyle(BuiltInStyle.BOOKCASE).copy(bays = 1, shelves = 4))
                .of(Part.CABINET_SHELF)
                .map { it.bottom }
                .sorted()
        val gaps = undersides.zipWithNext { below, above -> above - below }
        assertTrue(gaps.max() - gaps.min() <= Length.inches(0, 1, 32), "$gaps")
    }
}
