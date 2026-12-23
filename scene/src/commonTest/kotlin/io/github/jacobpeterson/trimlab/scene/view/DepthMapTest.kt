package io.github.jacobpeterson.trimlab.scene.view

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DepthMapTest {
    private val wall =
        ScreenQuad(ScreenPoint(0.1f, 0.1f), ScreenPoint(0.9f, 0.2f), ScreenPoint(0.9f, 0.7f), ScreenPoint(0.1f, 0.8f))

    private fun slantedWall(
        across: Double,
        down: Double,
    ) = 0.3 - 0.15 * across - 0.05 * down

    private fun coverOf(near: (across: Double, down: Double) -> Double): (Double, Double) -> Float {
        val depths = FloatArray(200 * 100) { near((it % 200 + 0.5) / 200, (it / 200 + 0.5) / 100).toFloat() }
        val cover = assertNotNull(DepthMap(200, 100, depths).coverInFrontOf(wall))
        return { across, down -> cover.at((across * 200).toInt(), (down * 100).toInt()) }
    }

    @Test
    fun whatIsNearerThanASlantedWallIsInFrontOfIt() {
        val cover =
            coverOf { across, down ->
                when {
                    down > 0.85 -> down
                    across in 0.3..0.6 && down > 0.5 -> slantedWall(across, down) + 0.05
                    else -> slantedWall(across, down)
                }
            }

        assertEquals(1f, cover(0.45, 0.6))
        assertEquals(0f, cover(0.45, 0.4))
        assertEquals(0f, cover(0.8, 0.6))
        assertEquals(0f, cover(0.15, 0.6))
    }

    @Test
    fun theWallIsTheFarthestPlaneEvenWhenFurnitureHidesMostOfIt() {
        val cover =
            coverOf { across, down ->
                if (down > 0.85) down else slantedWall(across, down) + if (down > 0.38) 0.1 else 0.0
            }

        assertEquals(0f, cover(0.5, 0.3))
        assertEquals(1f, cover(0.5, 0.6))
    }

    @Test
    fun specksAreNotFurniture() {
        val depths =
            FloatArray(200 * 100) {
                val down = (it / 200 + 0.5) / 100
                val speck = if (it % 37 == 0) 0.05 else 0.0
                (if (down > 0.85) down else slantedWall((it % 200 + 0.5) / 200, down) + speck).toFloat()
            }

        val cover = assertNotNull(DepthMap(200, 100, depths).withoutSpecks().coverInFrontOf(wall))

        for (y in 25..65) for (x in 25..175) assertEquals(0f, cover.at(x, y), "at $x, $y")
    }

    @Test
    fun aBareWallHasNothingInFront() {
        val cover = coverOf { across, down -> if (down > 0.85) down else slantedWall(across, down) }

        listOf(0.2, 0.5, 0.8).forEach { assertEquals(0f, cover(it, 0.4)) }
    }

    @Test
    fun aWallTooSmallToMeasureHasNoCover() =
        assertNull(
            DepthMap(20, 20, FloatArray(400) { it.toFloat() }).coverInFrontOf(wall.map { ScreenPoint(0.5f, 0.5f) }),
        )

    @Test
    fun aDepthThatIsTheSameEverywhereSaysNothing() =
        assertNull(DepthMap(200, 100, FloatArray(200 * 100)).coverInFrontOf(wall))
}
