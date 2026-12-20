package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShiplapLayoutTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val face = Length.inches(6)
    private val gap = Length.inches(0, 1, 2)
    private val shiplap = Shiplap(face, gap, Balance.TOP)

    private fun design(
        vararg specs: TrimSpec,
        wall: Wall = this.wall,
    ) = WallDesign(
        wall,
        specs.mapIndexed { i, spec -> TrimLayer(LayerId("layer-$i"), spec, TrimLayer.DefaultColor) },
        UnitSystem.IMPERIAL,
    )

    private fun rows(
        spec: Shiplap,
        height: Length,
    ) = design(
        spec,
        wall = wall.copy(height = height),
    ).layout().pieces.filter { it.part == Part.BOARD }.map { it.bounds }

    private fun faces(
        spec: Shiplap,
        height: Length,
    ) = rows(spec, height).map { it.height }

    private fun inches(
        whole: Long,
        numerator: Long = 0,
        denominator: Long = 1,
    ) = Length.inches(whole, numerator, denominator)

    @Test
    fun rowsRunUpFromTheBaseboardAcrossTheWholeWall() {
        val rows =
            design(
                Baseboard(inches(4)),
                shiplap,
            ).layout().pieces.filter { it.part == Part.BOARD }.map { it.bounds }

        assertEquals(inches(4), rows.first().bottom)
        assertTrue(rows.all { it.left == Length.Zero && it.right == wall.width })
    }

    @Test
    fun anExactFitNeedsNoRip() {
        assertEquals(List(4) { face }, faces(shiplap, inches(25, 1, 2)))
    }

    @Test
    fun withTopBalanceTheRippedBoardGoesAtTheTop() {
        assertEquals(List(4) { face } + inches(4), faces(shiplap, inches(30)))
    }

    @Test
    fun withBottomBalanceTheRippedBoardGoesAtTheBottom() {
        assertEquals(listOf(inches(4)) + List(4) { face }, faces(shiplap.copy(balance = Balance.BOTTOM), inches(30)))
    }

    @Test
    fun aSplitBalanceRipsTheTopAndBottomBoardsAlike() {
        assertEquals(
            listOf(inches(5)) + List(3) { face } + inches(5),
            faces(shiplap.copy(balance = Balance.SPLIT), inches(30)),
        )
    }

    @Test
    fun aRipUnderHalfABoardIsSharedWithTheNextBoard() {
        assertEquals(List(3) { face } + inches(3, 3, 4) + inches(3, 3, 4), faces(shiplap, inches(27, 1, 2)))
        assertEquals(
            listOf(inches(3, 3, 4), inches(3, 3, 4)) +
                List(3) {
                    face
                },
            faces(shiplap.copy(balance = Balance.BOTTOM), inches(27, 1, 2)),
        )
    }

    @Test
    fun leftoverNoWiderThanTheGapIsAWiderRevealAtTheBalancedEdge() {
        val height = inches(25, 3, 4)

        assertEquals(Length.Zero, rows(shiplap, height).first().bottom)
        assertEquals(inches(0, 1, 4), rows(shiplap.copy(balance = Balance.BOTTOM), height).first().bottom)
        assertEquals(inches(0, 1, 8), rows(shiplap.copy(balance = Balance.SPLIT), height).first().bottom)
        assertEquals(List(4) { face }, faces(shiplap.copy(balance = Balance.SPLIT), height))
    }

    @Test
    fun aRegionShorterThanABoardIsOneRippedBoard() {
        assertEquals(listOf(inches(2)), faces(shiplap, inches(2)))
    }

    @Test
    fun noBoardIsEverUnderHalfAFaceAndTheRowsFillTheRegion() {
        val sixteenth = Length.inches(0, 1, 16)
        for (balance in Balance.entries) {
            val spec = shiplap.copy(balance = balance)
            var height = face / 2
            while (height <= Length.feetAndInches(9)) {
                val rows = rows(spec, height)
                val gaps = rows.zipWithNext { below, above -> above.bottom - below.top }
                val edges = rows.first().bottom + (height - rows.last().top)

                assertTrue(
                    rows.all { it.height * 2 >= face && it.height <= face },
                    "$balance at $height: ${rows.map { it.height }}",
                )
                assertTrue(gaps.all { it == gap }, "$balance at $height")
                assertTrue(edges >= Length.Zero && edges <= gap, "$balance at $height leaves $edges")
                height += sixteenth
            }
        }
    }
}
