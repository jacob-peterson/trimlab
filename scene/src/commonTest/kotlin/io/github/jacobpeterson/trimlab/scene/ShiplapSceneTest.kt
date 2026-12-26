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
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.scene.SceneElement.Fill
import io.github.jacobpeterson.trimlab.scene.SceneElement.Line
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.SnapRules
import kotlin.test.Test
import kotlin.test.assertEquals

class ShiplapSceneTest {
    private val wall = Wall(width = Length.inches(40), height = Length.inches(13))
    private val trim = Rgb(0x808080)
    private val shade = trim.toward(Black, SceneBuilder.DARK_PERCENT)
    private val shiplap = Shiplap(Length.inches(6), Length.inches(1), Balance.TOP)

    private fun scene(spec: Shiplap = shiplap) =
        SceneBuilder().build(WallDesign(wall, listOf(TrimLayer(LayerId("shiplap"), spec, trim)), UnitSystem.IMPERIAL))

    private fun at(
        x: Long,
        y: Long,
    ) = Point(Length.inches(x), Length.inches(y))

    @Test
    fun eachBoardIsAFillWithARevealAlongItsTopAndBottom() {
        assertEquals(
            listOf(
                Fill(Rect(Length.Zero, Length.Zero, wall.width, Length.inches(6)), trim),
                Line(at(0, 0), at(40, 0), shade),
                Line(at(40, 6), at(0, 6), shade),
                Fill(Rect(Length.Zero, Length.inches(7), wall.width, Length.inches(13)), trim),
                Line(at(0, 7), at(40, 7), shade),
                Line(at(40, 13), at(0, 13), shade),
            ),
            scene().overTheWall,
        )
    }

    @Test
    fun theBoardFaceHandleSitsOnTopOfTheLowestFullBoard() {
        assertEquals(
            listOf(
                Handle(
                    id = HandleId.Of(LayerId("shiplap"), Measurement.BOARD_FACE),
                    axis = Axis.VERTICAL,
                    at = Point(Length.inches(20), Length.inches(6)),
                    value = Length.inches(6),
                    range = Length.inches(0, 1, 16)..Length.inches(13),
                    rules = SnapRules(Precision.Sixteenth),
                ),
            ),
            scene().layerHandles,
        )
        assertEquals(
            Length.inches(13),
            scene(shiplap.copy(boardFace = Length.inches(5), balance = Balance.BOTTOM))
                .layerHandles
                .single()
                .at.y,
        )
    }

    @Test
    fun withNoFullBoardThereIsNoFaceHandle() {
        assertEquals(emptyList(), scene(shiplap.copy(boardFace = Length.inches(20))).layerHandles)
    }
}
