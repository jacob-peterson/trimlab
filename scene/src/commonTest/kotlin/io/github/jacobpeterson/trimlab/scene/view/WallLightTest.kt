package io.github.jacobpeterson.trimlab.scene.view

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WallLightTest {
    private val corners =
        ScreenQuad(ScreenPoint(100f, 50f), ScreenPoint(700f, 180f), ScreenPoint(690f, 520f), ScreenPoint(110f, 640f))

    private fun light(brightnessAt: (ScreenPoint) -> Float?) = assertNotNull(WallLight.on(corners, brightnessAt))

    private fun WallLight.levels() = List(columns * rows) { at(it % columns, it / columns) }

    private fun assertAllNear(
        expected: Float,
        light: WallLight,
    ) = light.levels().forEach { assertEquals(expected, it, 0.001f) }

    @Test
    fun aBrightPaleWallLeavesTheDrawingAsItIs() {
        assertAllNear(1f, light { 0.9f })
        assertAllNear(1f, light { 1f })
    }

    @Test
    fun aDimRoomDimsTheDrawingEvenly() = assertAllNear(0.8f, light { 0.72f })

    @Test
    fun aDarkPaintedWallIsNotTakenForADarkRoom() = assertAllNear(0.55f, light { 0.05f })

    @Test
    fun lightFromOneSideFallsOffAcrossTheDrawing() {
        val fading = light { 0.9f - 0.4f * (it.x - 100) / 600 }

        (0 until fading.rows).forEach { row ->
            val across = (0 until fading.columns).map { fading.at(it, row) }
            assertEquals(across.sortedDescending(), across)
            assertTrue(across.first() - across.last() > 0.25f, "$across")
        }
    }

    @Test
    fun aPictureOnTheWallBarelyShadesTheDrawing() {
        val plain = light { 0.8f }
        val hung = light { if (it.x in 380f..420f && it.y in 300f..340f) 0.1f else 0.8f }

        plain.levels().zip(hung.levels()).forEach { (before, after) -> assertEquals(before, after, 0.05f) }
    }

    @Test
    fun aHiddenPartOfTheWallTakesItsLightFromTheWallBesideIt() {
        val fading = { point: ScreenPoint -> 0.9f - 0.4f * (point.x - 100) / 600 }
        val couch = light { if (it.y > 350f && it.x < 400f) null else fading(it) }

        light(fading).levels().zip(couch.levels()).forEach { (open, hidden) -> assertEquals(open, hidden, 0.12f) }
    }

    @Test
    fun aWallHiddenCompletelyHasNoLight() = assertNull(WallLight.on(corners) { null })

    @Test
    fun onlyLightInsideTheCornersCounts() =
        assertEquals(light { 0.72f }, light { if (it.x in 99f..701f && it.y in 49f..641f) 0.72f else 0f })

    @Test
    fun crossedCornersHaveNoLight() =
        assertNull(WallLight.on(corners.copy(topLeft = corners.topRight, topRight = corners.topLeft)) { 0.9f })
}
