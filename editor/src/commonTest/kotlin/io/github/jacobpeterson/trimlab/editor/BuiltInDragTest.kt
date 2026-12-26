package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BuiltInDragTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val editor =
        WallEditor(WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)).apply { addLayer(BuiltIn.forWall(wall)) }
    private val layer =
        editor.state.value.design.layers
            .single()
            .id
    private val builtIn get() =
        editor.state.value.design
            .layer(layer)!!
            .spec as BuiltIn
    private val before = builtIn

    private fun drag(
        handle: HandleId,
        to: Length,
    ) {
        editor.beginDrag(handle)
        editor.dragTo(handle, to, Length.Zero)
        editor.endDrag()
    }

    @Test
    fun itSlidesAlongTheWallButNotOffIt() {
        drag(HandleId.BuiltInPosition(layer), Length.inches(500))

        assertEquals(wall.width, builtIn.right)
        editor.undo()
        assertEquals(before, builtIn)
    }

    @Test
    fun draggingTheSideAddsSections() {
        drag(HandleId.BuiltInPosition(layer), Length.Zero)
        drag(HandleId.BuiltInWidth(layer), wall.width)

        assertEquals(wall.width, builtIn.width)
        assertEquals(before.bays * 2, builtIn.bays)
    }

    @Test
    fun cabinetsAndShelvesEachHaveTheirOwnHeight() {
        drag(HandleId.Of(layer, Measurement.CABINET_HEIGHT), Length.inches(36))
        drag(HandleId.Of(layer, Measurement.BUILT_IN_HEIGHT), Length.inches(84))

        assertEquals(Length.inches(36), builtIn.cabinetHeight)
        assertEquals(Length.inches(84), builtIn.height)
    }

    @Test
    fun fillingTheShelvesIsOneStepAndSurvivesAnotherStyle() {
        editor.setSpec(layer, builtIn.copy(contents = ShelfContents.STYLED))
        editor.setSpec(layer, builtIn.withStyle(BuiltInStyle.BOOKCASE))
        assertEquals(ShelfContents.STYLED, builtIn.contents)

        editor.undo()
        editor.undo()
        assertEquals(before, builtIn)
    }

    @Test
    fun cabinetsAloneHaveNoShelvesToRaise() {
        editor.setSpec(layer, builtIn.withStyle(BuiltInStyle.CABINETS))

        assertFalse(
            HandleId.Of(layer, Measurement.BUILT_IN_HEIGHT) in
                editor.state.value.scene.handles
                    .map { it.id },
        )
        assertEquals(builtIn.cabinetHeight, builtIn.top)
    }
}
