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
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MantelLayoutTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val fireplace = Opening(OpeningId("fireplace"), OpeningKind.FIREPLACE, Length.inches(48))
    private val surround =
        Mantel(
            MantelStyle.SURROUND,
            legWidth = Length.inches(5),
            rise = Length.inches(8),
            shelfThickness = Length.inches(2),
            shelfOverhang = Length.inches(3),
            shelfDepth = Length.inches(7),
        )

    private fun layout(vararg specs: TrimSpec) =
        WallDesign(
            wall,
            specs.mapIndexed { index, spec -> TrimLayer(LayerId("$index"), spec, TrimLayer.DefaultColor) },
            UnitSystem.IMPERIAL,
            openings = listOf(fireplace),
        ).layout()

    private fun rect(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ) = Rect(Length.inches(left), Length.inches(bottom), Length.inches(right), Length.inches(top))

    private fun Layout.bounds(part: Part) = pieces.filter { it.part == part }.map { it.bounds }

    @Test
    fun aSurroundStandsOnTheFloorAroundTheTileUnderItsShelf() {
        val layout = layout(surround)

        assertEquals(listOf(rect(43, 0, 48, 36), rect(96, 0, 101, 36)), layout.bounds(Part.MANTEL_LEG))
        assertEquals(listOf(rect(43, 36, 101, 44)), layout.bounds(Part.MANTEL_HEADER))
        assertEquals(listOf(rect(40, 44, 104, 46)), layout.bounds(Part.MANTEL_SHELF))
    }

    @Test
    fun aBeamIsOnlyAShelfPastTheTile() {
        val layout = layout(surround.copy(style = MantelStyle.BEAM))

        assertEquals(listOf(rect(45, 44, 99, 46)), layout.pieces.map { it.bounds })
    }

    @Test
    fun theBaseboardRunsToTheLegsAndNotJustToTheShelfEnds() {
        assertEquals(
            listOf(rect(0, 0, 43, 5), rect(101, 0, 144, 5)),
            layout(Baseboard(Length.inches(5)), surround).bounds(Part.RUN),
        )
        assertEquals(
            listOf(rect(0, 0, 48, 5), rect(96, 0, 144, 5)),
            layout(Baseboard(Length.inches(5))).bounds(Part.RUN),
        )
    }

    @Test
    fun pictureFramesKeepClearOfTheWholeMantel() {
        val mantel = rect(40, 0, 104, 46)
        val boxes = layout(PictureFrame.forWall(wall), surround).bounds(Part.BOX)

        assertTrue(boxes.isNotEmpty())
        assertTrue(boxes.none { it.intersect(mantel) != null }, "$boxes")
    }

    @Test
    fun aBoardIsNotchedOnceForTheMantelAndOnceForItsShelf() {
        val boards =
            layout(Shiplap(Length.inches(10), Length.inches(0, 1, 8), Balance.TOP, Region.FULL_HEIGHT), surround)
                .pieces
                .filter { it.part == Part.BOARD }

        val notched = boards.filter { it.notches.isNotEmpty() }.flatMap { it.notches }.map { it.width }
        assertEquals(setOf(Length.inches(58), Length.inches(64)), notched.toSet())
        assertTrue(boards.all { it.notches.size <= 2 })
    }
}
