package io.github.jacobpeterson.trimlab.cutlist

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EveryTrimAroundOpeningsTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(12))
    private val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(84))
    private val outlet = Opening(OpeningId("outlet"), OpeningKind.OUTLET, Length.inches(60))
    private val trim = LayerId("trim")

    private fun cuts(
        kind: TrimKind,
        openings: List<Opening>,
    ): List<Cut> {
        val casing =
            TrimLayer(LayerId("casing"), Casing(Length.inches(2)), TrimLayer.DefaultColor)
                .takeUnless { kind == TrimKind.CASING }
        val layers = listOf(TrimLayer(trim, kind.forWall(wall), TrimLayer.DefaultColor)) + listOfNotNull(casing)
        return WallDesign(wall, layers, UnitSystem.IMPERIAL, openings = openings)
            .cutList()
            .cuts
            .filter { it.material.layer == trim }
    }

    private fun List<Cut>.of(part: Part) = filter { it.material.part == part }

    private val List<Cut>.count: Int get() = sumOf { it.quantity }

    private val List<Cut>.total: Length get() = fold(Length.Zero) { sum, cut -> sum + cut.length * cut.quantity }

    @Test
    fun outletsNeverChangeTheCutList() {
        for (kind in TrimKind.entries) {
            assertEquals(cuts(kind, listOf(door, window)), cuts(kind, listOf(door, window, outlet)), "$kind")
        }
    }

    @Test
    fun everyTrimTypeIsCutAroundADoorAndAWindow() {
        for (kind in TrimKind.entries) {
            val cuts = cuts(kind, listOf(door, window, outlet))
            when (kind) {
                TrimKind.BASEBOARD, TrimKind.CHAIR_RAIL -> {
                    assertEquals(listOf(Length.inches(10), Length.inches(94)), cuts.map { it.length })
                }

                TrimKind.CROWN -> {
                    assertEquals(listOf(wall.width), cuts.map { it.length })
                }

                TrimKind.PICTURE_FRAME -> {
                    assertEquals(5 * 4, cuts.of(Part.BOX).count)
                    assertTrue(cuts.all { it.ends == EndCut.MITER })
                }

                TrimKind.BOARD_AND_BATTEN -> {
                    assertEquals(2 * 3, cuts.of(Part.RAIL).count)
                    assertEquals((wall.width - Length.inches(40) * 2) * 2, cuts.of(Part.RAIL).total)
                }

                TrimKind.SHIPLAP -> {
                    assertTrue(cuts.any { it.notches.isNotEmpty() })
                    assertTrue(cuts.all { it.notches.all { notch -> notch.width == Length.inches(40) } })
                }

                TrimKind.BEAD_BOARD -> {
                    assertEquals(3, cuts.of(Part.CAP).count)
                    assertEquals(wall.width - Length.inches(40) * 2, cuts.of(Part.CAP).total)
                }

                TrimKind.SLATS -> {
                    val shorterThanTheWall = cuts.of(Part.SLAT).filter { it.length < wall.height }
                    assertEquals(3, shorterThanTheWall.size)
                }

                TrimKind.GRID_PANEL -> {
                    assertEquals(wall.width, cuts.of(Part.RAIL).maxOf { it.length })
                    assertEquals(Length.inches(10), cuts.of(Part.RAIL).minOf { it.length })
                    assertTrue(cuts.of(Part.BATTEN).all { it.length < Length.inches(24) })
                }

                TrimKind.MANTEL, TrimKind.TELEVISION, TrimKind.SPEAKERS,
                TrimKind.WALL_ART, TrimKind.MIRROR, TrimKind.SCONCES, TrimKind.VASE,
                -> {
                    assertEquals(emptyList(), cuts)
                }

                TrimKind.SHELVES -> {
                    assertEquals(listOf(Length.inches(36)), cuts.map { it.length }.distinct())
                    assertEquals(2, cuts.of(Part.SHELF).count)
                }

                TrimKind.BUILT_IN -> {
                    assertEquals(2 * 2, cuts.of(Part.DOOR_PANEL).count)
                    assertEquals(listOf(Length.inches(17)), cuts.of(Part.COUNTERTOP).map { it.material.face })
                    assertEquals(
                        setOf(Length.inches(16), Length.inches(11, 1, 4)),
                        cuts.of(Part.CABINET_SIDE).mapTo(mutableSetOf()) { it.material.face },
                    )
                }

                TrimKind.CASING -> {
                    assertEquals(
                        listOf(EndCut.MITER_AND_SQUARE to 2, EndCut.MITER to 5),
                        cuts.groupBy { it.ends }.map { (ends, same) -> ends to same.count },
                    )
                }
            }
        }
    }
}
