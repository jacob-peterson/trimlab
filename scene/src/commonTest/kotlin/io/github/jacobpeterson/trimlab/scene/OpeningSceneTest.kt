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
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OpeningSceneTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12))
    private val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(84))
    private val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(60))

    private fun Opening.rect() = Rect(left, bottom, right, top)

    private fun fills(vararg layers: TrimLayer) =
        SceneBuilder()
            .build(WallDesign(wall, layers.toList(), UnitSystem.IMPERIAL, openings = listOf(door, window, outlet)))
            .elements
            .filterIsInstance<Fill>()

    @Test
    fun aDoorIsAPaintedSlabTheSizeOfItsOpening() {
        assertTrue(Fill(door.rect(), OpeningKind.DOOR.defaultColor) in fills())
    }

    @Test
    fun aPointInsideAnOpeningFindsIt() {
        val scene =
            SceneBuilder().build(WallDesign(wall, emptyList(), UnitSystem.IMPERIAL, openings = listOf(door, window)))

        assertEquals(door.id, scene.openingAt(Point(Length.inches(30), Length.inches(40))))
        assertEquals(window.id, scene.openingAt(Point(Length.inches(100), Length.inches(60))))
        assertEquals(null, scene.openingAt(Point(Length.inches(70), Length.inches(40))))
    }

    @Test
    fun trimAndOpeningsAreCutOffAtTheEdgeOfTheWall() {
        val wallBounds = Rect(Length.Zero, Length.Zero, wall.width, wall.height)
        val cutOff = listOf(door.copy(left = -Length.inches(20)), window.copy(left = Length.inches(130)))
        TrimKind.entries.forEach { kind ->
            val layers =
                listOf(kind.forWall(wall), Casing.forWall(wall)).mapIndexed { index, spec ->
                    TrimLayer(LayerId("$index"), spec, TrimLayer.DefaultColor)
                }
            val scene = SceneBuilder().build(WallDesign(wall, layers, UnitSystem.IMPERIAL, openings = cutOff))

            (scene.pieces.map { it.rect } + scene.openings.map { it.rect }).forEach {
                assertEquals(it, it.intersect(wallBounds), "$kind")
            }
            assertEquals(listOf(wallBounds), scene.elements.filterIsInstance<Around>().map { it.within }, "$kind")
        }
    }

    @Test
    fun eachOpeningIsDrawnInItsOwnColor() {
        val green = Rgb(0x2E5E4E)
        val painted =
            SceneBuilder()
                .build(WallDesign(wall, emptyList(), UnitSystem.IMPERIAL, openings = listOf(door.copy(color = green))))
                .elements

        assertTrue(Fill(door.rect(), green) in painted)
    }

    @Test
    fun aWindowIsTwoPanesOfGlassInsideItsSash() {
        val glass = fills().filter { it.color == GlassColor }

        assertTrue(Fill(window.rect(), OpeningKind.WINDOW.defaultColor) in fills())
        assertEquals(2, glass.size)
        assertTrue(glass.all { window.rect().intersect(it.rect) == it.rect })
    }

    @Test
    fun anOutletIsDrawnOverTheTrimItSitsOn() {
        val shiplap = TrimLayer(LayerId("shiplap"), Shiplap(Length.inches(6), Length.Zero), Rgb(0xFFFFFF))
        val drawn = fills(shiplap)
        val plate = drawn.indexOf(Fill(outlet.rect(), OpeningKind.OUTLET.defaultColor))

        assertTrue(plate >= 0)
        assertTrue(
            drawn.take(plate).any {
                it.rect.intersect(outlet.rect()) != null &&
                    it.color != WallDesign.DefaultWallColor
            },
        )
    }
}
