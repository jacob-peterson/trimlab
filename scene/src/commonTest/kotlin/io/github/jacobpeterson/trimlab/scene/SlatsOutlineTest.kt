package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Slats
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SlatsOutlineTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val slats = TrimLayer(LayerId("slats"), Slats.forWall(wall), TrimLayer.DefaultColor)
    private val design = WallDesign(wall, listOf(slats), UnitSystem.IMPERIAL)

    private fun outlined(design: WallDesign) =
        SceneBuilder()
            .build(design)
            .pieces
            .flatMap { it.outlined }
            .distinct()

    @Test
    fun slatsAreOutlinedTogether() {
        assertEquals(listOf(SceneBuilder().build(design).bounds), outlined(design))
    }

    @Test
    fun theOutlineGoesAroundAWindow() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(54))
        val scene = SceneBuilder().build(design.copy(openings = listOf(window)))
        val hole = scene.openings.single().rect
        val areas = outlined(design.copy(openings = listOf(window)))

        assertEquals(4, areas.size)
        assertTrue(areas.none { it.intersect(hole) != null })
    }
}
