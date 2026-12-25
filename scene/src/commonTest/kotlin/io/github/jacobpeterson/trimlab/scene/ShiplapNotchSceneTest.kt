package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShiplapNotchSceneTest {
    private val trim = Rgb(0x808080)
    private val shade = trim.toward(Black, SceneBuilder.DARK_PERCENT)
    private val notch = Rect(Length.inches(48), Length.inches(36), Length.inches(84), Length.inches(40))
    private val board = Rect(Length.Zero, Length.inches(32), Length.feetAndInches(12), Length.inches(40))

    private val scene =
        SceneBuilder().build(
            WallDesign(
                Wall(Length.feetAndInches(12), Length.feetAndInches(8)),
                listOf(TrimLayer(LayerId("shiplap"), Shiplap(Length.inches(8), Length.Zero), trim)),
                UnitSystem.IMPERIAL,
                openings = listOf(Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(48))),
            ),
        )

    @Test
    fun aNotchedBoardIsNotPaintedInsideTheNotch() {
        val fills = scene.elements.filterIsInstance<Fill>().filter { board.intersect(it.rect) == it.rect }

        assertTrue(fills.isNotEmpty())
        assertTrue(fills.none { it.rect.intersect(notch) != null })
    }

    @Test
    fun aNotchedBoardIsVisibleOnlyOutsideTheNotch() {
        val visible = scene.pieces.single { it.rect == board }.outlined

        assertTrue(visible.isNotEmpty())
        assertTrue(visible.none { it.intersect(notch) != null })
    }

    @Test
    fun aNotchedBoardsTopEdgeStopsAtTheNotch() {
        val top = Length.inches(40)
        val edges = scene.elements.filterIsInstance<Line>().filter { it.start.y == top && it.end.y == top }

        assertEquals(
            listOf(
                Line(Point(Length.inches(48), top), Point(Length.Zero, top), shade),
                Line(Point(Length.feetAndInches(12), top), Point(Length.inches(84), top), shade),
            ),
            edges.filter { it.start.x > it.end.x },
        )
    }
}
