package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import kotlin.test.Test
import kotlin.test.assertEquals

class RunEdgeHandlesTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val base = LayerId("base")
    private val rail = LayerId("rail")
    private val crown = LayerId("crown")

    private fun handles(
        vararg layers: Pair<LayerId, TrimSpec>,
        openings: List<Opening> = emptyList(),
    ) = SceneBuilder()
        .build(
            WallDesign(
                wall,
                layers.map { (id, spec) ->
                    TrimLayer(id, spec, TrimLayer.DefaultColor)
                },
                UnitSystem.IMPERIAL,
                openings = openings,
            ),
        ).handles

    @Test
    fun theBaseboardsTopEdgeSetsItsHeightUpToTheRail() {
        val handle =
            handles(
                base to Baseboard(Length.inches(4, 1, 4)),
                rail to ChairRail(Length.inches(32), Length.inches(3)),
            ).single { it.id == HandleId.Of(base, Measurement.BASEBOARD_HEIGHT) }

        assertEquals(Axis.VERTICAL, handle.axis)
        assertEquals(Point(Length.inches(72), Length.inches(4, 1, 4)), handle.at)
        assertEquals(Length.inches(4, 1, 4), handle.value)
        assertEquals(Length.inches(0, 1, 16)..Length.inches(30, 1, 2), handle.range)
    }

    @Test
    fun theCrownsBottomEdgeSetsItsDropDownToTheRail() {
        val handle =
            handles(
                crown to Crown(Length.inches(3, 5, 8)),
                rail to ChairRail(Length.inches(60), Length.inches(4)),
            ).single { it.id == HandleId.CrownDrop(crown) }

        assertEquals(Axis.VERTICAL, handle.axis)
        assertEquals(Point(Length.inches(72), Length.inches(92, 3, 8)), handle.at)
        assertEquals(Length.inches(92, 3, 8), handle.value)
        assertEquals(Length.inches(62)..Length.inches(95, 15, 16), handle.range)
    }

    @Test
    fun withNothingElseTheyReachAcrossTheWholeWall() {
        val all = handles(base to Baseboard(Length.inches(5)), crown to Crown(Length.inches(4)))

        assertEquals(
            Length.inches(92),
            all
                .single {
                    it.id == HandleId.Of(base, Measurement.BASEBOARD_HEIGHT)
                }.range.endInclusive,
        )
        assertEquals(Length.inches(5), all.single { it.id == HandleId.CrownDrop(crown) }.range.start)
    }

    @Test
    fun aBaseboardSplitByADoorKeepsOneHandleOnItsLongerPiece() {
        val door = Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(24))

        val handle =
            handles(base to Baseboard(Length.inches(4, 1, 4)), openings = listOf(door))
                .single { it.id == HandleId.Of(base, Measurement.BASEBOARD_HEIGHT) }

        assertEquals(Point(Length.inches(102), Length.inches(4, 1, 4)), handle.at)
    }

    @Test
    fun aChairRailSplitByAWindowKeepsOneHeightHandle() {
        val window = Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(24))

        val handle =
            handles(rail to ChairRail(Length.inches(36), Length.inches(3)), openings = listOf(window))
                .single { it.id == HandleId.Of(rail, Measurement.RAIL_CENTER_HEIGHT) }

        assertEquals(Point(Length.inches(102), Length.inches(36)), handle.at)
    }
}
