package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Layout
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LowerWall
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.newOpening
import io.github.jacobpeterson.trimlab.scene.SceneElement.Cloud
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Grain
import io.github.jacobpeterson.trimlab.scene.SceneElement.Masonry
import io.github.jacobpeterson.trimlab.scene.SceneElement.Print
import io.github.jacobpeterson.trimlab.scene.view.between
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class WallCoveringTest {
    private val design =
        WallDesign(Wall(Length.feetAndInches(12), Length.feetAndInches(8)), emptyList(), UnitSystem.IMPERIAL)
    private val bounds = Rect(Length.Zero, Length.Zero, Length.feetAndInches(12), Length.feetAndInches(8))
    private val textured = WallFinish.entries - WallFinish.PAINT

    private val prints = WallFinish.entries.filter { it.wallpaperRepeat != null } - WallFinish.GRASSCLOTH

    private fun scene(finish: WallFinish) = SceneBuilder().build(design.copy(wallFinish = finish))

    private fun Scene.textures() = elements.filter { it is Cloud || it is Print || it is Grain || it is Masonry }

    @Test
    fun everyFinishButPaintTexturesTheWallAndThePhoto() {
        assertEquals(emptyList(), scene(WallFinish.PAINT).textures())
        textured.forEach {
            assertTrue(scene(it).textures().isNotEmpty(), "$it")
            assertTrue(scene(it).overPhoto().textures().isNotEmpty(), "$it in a photo")
            assertEquals(Fill(bounds, it.colorOver(design.wallColor)), scene(it).elements.first(), "$it")
        }
    }

    @Test
    fun onlyPaintedBrickTakesTheColorOfTheWall() {
        fun tint(finish: WallFinish) =
            scene(finish)
                .elements
                .filterIsInstance<Masonry>()
                .single()
                .tint

        assertEquals(design.wallColor, tint(WallFinish.PAINTED_BRICK))
        WallFinish.entries.filter { it.ownColor != null }.forEach { assertEquals(Rgb(0xFFFFFF), tint(it), "$it") }
    }

    @Test
    fun aFireplaceBorderMatchesAWallOfTheSameStoneOnAPhoto() {
        val fireplace = design.newOpening(OpeningKind.FIREPLACE).copy(borderFinish = WallFinish.STACKED_STONE)
        val scene =
            SceneBuilder().build(design.copy(wallFinish = WallFinish.STACKED_STONE, openings = listOf(fireplace)))

        listOf(scene, scene.overPhoto()).forEach {
            val (wall, border) = it.elements.filterIsInstance<Masonry>()
            assertEquals(wall.copy(within = fireplace.rect), border)
        }
    }

    @Test
    fun aWallLeftOffThePhotoHasNoTextureThere() {
        textured.forEach {
            val hidden = SceneBuilder().build(design.copy(wallFinish = it, wallOverPhoto = false))

            assertEquals(emptyList(), hidden.overPhoto().textures(), "$it")
        }
    }

    @Test
    fun wallpaperShowsOnLightAndDarkWalls() {
        listOf(Rgb(0xFFFFFF), Rgb(0x000000)).forEach { color ->
            val print =
                WallFinish.LEAVES
                    .covering(bounds, color)
                    .filterIsInstance<Print>()
                    .single()

            assertTrue(print.ink != color)
        }
    }

    @Test
    fun aPrintReachesEveryEdgeOfTheWall() {
        prints.forEach { pattern ->
            val points = pattern.printOn(bounds).flatten()

            assertTrue(points.minOf { it.y } <= bounds.bottom + Length.inches(3), "$pattern")
            assertTrue(points.maxOf { it.x } >= bounds.right - Length.inches(6), "$pattern")
        }
    }

    @Test
    fun theWallBelowTheRailHasItsOwnFinish() {
        val top = Length.inches(30)
        val scene =
            SceneBuilder().build(
                Layout(design.wall, emptyList()),
                wallFinish = WallFinish.STRIPES,
                lowerWall = LowerWall(top, Rgb(0x2C3A4F), WallFinish.LIMEWASH),
            )

        assertEquals(listOf(Cloud(bounds.copy(top = top))), scene.elements.filterIsInstance<Cloud>())
        assertEquals(
            bounds,
            scene.elements
                .filterIsInstance<Print>()
                .single()
                .within,
        )
    }

    @Test
    fun aTexturedWallSlidesToANewSize() {
        listOf(WallFinish.LIMEWASH, WallFinish.LEAVES, WallFinish.RED_BRICK).forEach { finish ->
            val wider = design.copy(wall = design.wall.copy(width = Length.feetAndInches(14)), wallFinish = finish)

            assertNotNull(scene(finish).between(SceneBuilder().build(wider), 0.5f), "$finish")
        }
    }
}
