package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.model.withTrim
import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.Grain
import io.github.jacobpeterson.trimlab.scene.SceneElement.Inside
import io.github.jacobpeterson.trimlab.scene.view.between
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GrainSceneTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))

    private fun scene(
        kind: TrimKind,
        finish: Finish,
        on: Wall = wall,
    ) = SceneBuilder().build(
        WallDesign(
            on,
            emptyList(),
            UnitSystem.IMPERIAL,
        ).withTrim(TrimLayer(LayerId("trim"), kind.forWall(wall), finish)),
    )

    private fun List<SceneElement>.grain(): List<Grain> =
        flatMap {
            when (it) {
                is Around -> it.paint.grain()
                is Inside -> it.paint.grain()
                else -> listOfNotNull(it as? Grain)
            }
        }

    @Test
    fun woodShowsItsGrainOnTheWallAndInAPhotoButPaintDoesNot() {
        (TrimKind.entries - TrimKind.CASING - TrimKind.SCONCES).forEach { kind ->
            val wooden = scene(kind, Wood.WALNUT)
            val painted = scene(kind, Finish.Painted(Wood.WALNUT.color))

            assertTrue(wooden.elements.grain().isNotEmpty(), "$kind")
            assertTrue(
                wooden
                    .overPhoto()
                    .elements
                    .grain()
                    .isNotEmpty(),
                "$kind in a photo",
            )
            assertEquals(emptyList(), painted.elements.grain(), "$kind")
            assertEquals(emptyList(), painted.overPhoto().elements.grain(), "$kind in a photo")
        }
    }

    @Test
    fun grainRunsTheLongWayDownEachPiece() {
        fun directions(kind: TrimKind) =
            scene(kind, Wood.NATURAL_OAK)
                .elements
                .grain()
                .map { it.along }
                .toSet()

        assertEquals(setOf(Axis.VERTICAL), directions(TrimKind.SLATS))
        assertEquals(setOf(Axis.HORIZONTAL), directions(TrimKind.SHIPLAP))
        assertEquals(setOf(Axis.HORIZONTAL), directions(TrimKind.BASEBOARD))
        assertEquals(setOf(Axis.HORIZONTAL, Axis.VERTICAL), directions(TrimKind.PICTURE_FRAME))
    }

    @Test
    fun noTwoNeighbouringSlatsLookTheSame() {
        val slats = scene(TrimKind.SLATS, Wood.NATURAL_OAK).elements.grain()

        assertTrue(slats.zipWithNext().all { (a, b) -> a.tone != b.tone })
    }

    @Test
    fun streaksRunWithinTheLengthOfTheBoard() {
        val board = Rect(Length.inches(10), Length.inches(5), Length.inches(12), Length.inches(90))
        val streaks = Growth(seed = 3).streaks(board, Axis.VERTICAL)

        assertTrue(streaks.isNotEmpty())
        assertTrue(streaks.flatMap { it.points }.all { it.y in board.bottom..board.top })
        assertTrue(streaks.all { it.points.zipWithNext().all { (above, below) -> above.y > below.y } })
    }

    @Test
    fun wideningABoardKeepsTheGrainItHad() {
        val narrow = Rect(Length.Zero, Length.Zero, Length.inches(2), Length.inches(60))
        val wide = narrow.copy(right = Length.inches(4))

        val before = Growth(seed = 1).streaks(narrow, Axis.VERTICAL)

        assertEquals(before, Growth(seed = 1).streaks(wide, Axis.VERTICAL).take(before.size))
    }

    @Test
    fun woodenTrimSlidesBetweenTwoLayouts() {
        val taller = wall.copy(height = Length.feetAndInches(9))

        assertNotNull(
            scene(TrimKind.SLATS, Wood.NATURAL_OAK)
                .let { it.between(scene(TrimKind.SLATS, Wood.NATURAL_OAK, on = taller), 0.5f) },
        )
    }
}
