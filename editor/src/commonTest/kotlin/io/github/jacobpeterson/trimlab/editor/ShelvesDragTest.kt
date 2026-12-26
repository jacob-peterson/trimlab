package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ShelvesDragTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))
    private val editor =
        WallEditor(WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)).apply { addLayer(Shelves.forWall(wall)) }
    private val layer =
        editor.state.value.design.layers
            .single()
    private val before = layer.spec as Shelves
    private val shelves get() =
        editor.state.value.design
            .layer(layer.id)!!
            .spec as Shelves

    private fun drag(
        handle: HandleId,
        to: Length,
    ) {
        editor.beginDrag(handle)
        editor.dragTo(handle, to, Length.Zero)
        editor.endDrag()
    }

    @Test
    fun newShelvesAreOak() {
        assertEquals(Wood.NATURAL_OAK, layer.finish)
    }

    @Test
    fun theStackMovesBothWaysInOneUndoableDrag() {
        val grip = HandleId.ShelvesPosition(layer.id)

        editor.beginDrag(grip)
        editor.dragTo(grip, Length.inches(71), Length.inches(2), across = Length.inches(40))
        assertEquals(Guide.FromGeometry(Geometry.CENTRED, Length.inches(72)), editor.state.value.activeGuide)

        editor.dragTo(grip, Length.inches(30), Length.Zero, across = Length.inches(40))
        editor.endDrag()

        assertEquals(before.copy(left = Length.inches(12), bottom = Length.inches(40)), shelves)
        editor.undo()
        assertEquals(before, shelves)
    }

    @Test
    fun theStackStaysOnTheWall() {
        val grip = HandleId.ShelvesPosition(layer.id)

        editor.beginDrag(grip)
        editor.dragTo(grip, Length.inches(500), Length.Zero, across = Length.inches(500))
        editor.endDrag()

        assertEquals(wall.width, shelves.right)
        assertEquals(wall.height, shelves.top)
    }

    @Test
    fun draggingTheEndChangesOnlyTheWidth() {
        drag(HandleId.ShelfWidth(layer.id), before.left + Length.inches(48))

        assertEquals(before.copy(width = Length.inches(48)), shelves)
    }

    @Test
    fun draggingTheLowestShelfSpreadsThemUnderTheTopOne() {
        editor.setSpec(layer.id, shelves.withCount(3, wall))
        val top = shelves.top

        drag(HandleId.ShelfGap(layer.id), shelves.bottom - Length.inches(6))

        assertEquals(top, shelves.top)
        assertEquals(Length.inches(15), shelves.gap)
    }

    @Test
    fun aSingleShelfHasNoSpacingToDrag() {
        editor.setSpec(layer.id, shelves.withCount(1, wall))

        val handles =
            editor.state.value.scene.handles
                .map { it.id }
        assertFalse(HandleId.ShelfGap(layer.id) in handles)
    }

    @Test
    fun stretchingTheWallKeepsShelvesInPlaceAtTheirOwnSize() {
        editor.setWall(Length.feetAndInches(24), wall.height, openingsStretch = true)

        assertEquals(Length.feetAndInches(24), shelves.left + shelves.right)
        assertEquals(before.width, shelves.width)
    }
}
