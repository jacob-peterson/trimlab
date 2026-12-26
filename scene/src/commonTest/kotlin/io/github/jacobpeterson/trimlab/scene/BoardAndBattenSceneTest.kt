package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.SnapRules
import kotlin.test.Test
import kotlin.test.assertEquals

class BoardAndBattenSceneTest {
    private val wall = Wall(width = Length.inches(26), height = Length.inches(30))
    private val trim = Rgb(0x808080)
    private val shade = trim.toward(Black, SceneBuilder.DARK_PERCENT)
    private val battens =
        BoardAndBatten(
            battenWidth = Length.inches(2),
            targetSpacing = Length.inches(10),
            topRailHeight = Length.inches(4),
            capHeight = Length.inches(1),
        )

    private fun scene(spec: BoardAndBatten = battens) =
        SceneBuilder().build(WallDesign(wall, listOf(TrimLayer(LayerId("battens"), spec, trim)), UnitSystem.IMPERIAL))

    private fun rect(
        left: Long,
        bottom: Long,
        right: Long,
        top: Long,
    ) = Rect(Length.inches(left), Length.inches(bottom), Length.inches(right), Length.inches(top))

    @Test
    fun theBoardIsPlainAndEveryBattenAndRailHasRevealsAroundIt() {
        val fills = scene().overTheWall.filterIsInstance<Fill>()
        val lines = scene().overTheWall.filterIsInstance<Line>()

        assertEquals(
            listOf(
                rect(0, 0, 26, 25),
                rect(0, 0, 2, 25),
                rect(12, 0, 14, 25),
                rect(24, 0, 26, 25),
                rect(0, 25, 26, 29),
                rect(0, 29, 26, 30),
            ),
            fills.map { it.rect },
        )
        assertEquals(5 * 4, lines.size)
        assertEquals(setOf(shade), lines.map { it.color }.toSet())
    }

    @Test
    fun everyPieceCanBeTappedToSelectTheLayer() {
        assertEquals(LayerId("battens"), scene().layerAt(Point(Length.inches(7), Length.inches(10))))
    }

    @Test
    fun theSpacingHandleSitsOnTheSecondBattenAndSetsTheTarget() {
        assertEquals(
            listOf(
                Handle(
                    id = HandleId.Of(LayerId("battens"), Measurement.BATTEN_SPACING),
                    axis = Axis.HORIZONTAL,
                    at = Point(Length.inches(12), Length.inches(12, 1, 2)),
                    value = Length.inches(10),
                    range = Length.inches(0, 1, 16)..Length.inches(22),
                    rules =
                        SnapRules(
                            Precision.Sixteenth,
                            listOf(Guide.FromGeometry(Geometry.STUD_SPACING, Length.inches(14))),
                        ),
                    span = Length.Zero..Length.inches(25),
                ),
            ),
            scene().layerHandles.filter { it.id.measurement == Measurement.BATTEN_SPACING },
        )
    }

    @Test
    fun battensTooWideForStudSpacingGetNoStudMagnet() {
        val handle =
            scene(battens.copy(battenWidth = Length.inches(16))).layerHandles.singleOrNull {
                it.id.measurement == Measurement.BATTEN_SPACING
            }

        assertEquals(emptyList(), handle?.rules?.magnets.orEmpty())
    }

    @Test
    fun withNoBattensThereIsNoSpacingHandle() {
        val handles = scene(battens.copy(topRailHeight = Length.inches(40))).layerHandles

        assertEquals(emptyList(), handles.filter { it.id.measurement == Measurement.BATTEN_SPACING })
    }
}
