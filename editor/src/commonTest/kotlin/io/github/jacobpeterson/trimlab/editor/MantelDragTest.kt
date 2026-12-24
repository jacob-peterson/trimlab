package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.DesignProblem
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals

class MantelDragTest {
    private val wall = Wall(Length.feetAndInches(12), Length.feetAndInches(8))

    private fun editing(style: MantelStyle = MantelStyle.BEAM) =
        WallEditor(WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)).apply { addLayer(Mantel.of(style)) }

    private val WallEditor.mantel get() =
        state.value.design.layers
            .single()
    private val WallEditor.fireplace get() =
        state.value.design.openings
            .single()
    private val WallEditor.rise get() = (mantel.spec as Mantel).rise

    private fun WallEditor.drag(
        handle: HandleId,
        to: Length,
        pull: Length = Length.Zero,
    ): Guide? {
        beginDrag(handle)
        dragTo(handle, to, pull)
        return state.value.activeGuide.also { endDrag() }
    }

    @Test
    fun theShelfFollowsTheFingerInBothStyles() {
        MantelStyle.entries.forEach { style ->
            val editor = editing(style)
            val before = editor.rise

            editor.drag(HandleId.MantelShelf(editor.mantel.id), Length.inches(56))

            assertEquals(Length.inches(20), editor.rise, "$style")
            editor.undo()
            assertEquals(before, editor.rise, "$style")
        }
    }

    @Test
    fun theShelfSnapsToTheClearanceAboveTheFirebox() {
        val editor = editing()

        val guide = editor.drag(HandleId.MantelShelf(editor.mantel.id), Length.inches(43), Length.inches(2))

        assertEquals(Guide.FromGeometry(Geometry.FIRE_CLEARANCE, Length.inches(42)), guide)
        assertEquals(Length.inches(6), editor.rise)
        assertEquals(emptyList(), editor.state.value.problems)
    }

    @Test
    fun theShelfStopsAtTheCeiling() {
        val editor = editing()

        editor.drag(HandleId.MantelShelf(editor.mantel.id), Length.inches(200))

        assertEquals(emptyList(), editor.state.value.problems)
        assertEquals(wall.height, editor.fireplace.top + (editor.mantel.spec as Mantel).height)
    }

    @Test
    fun widerTileShrinksTheFireboxAndNotTheFireplace() {
        val editor = editing()
        val before = editor.fireplace

        editor.drag(HandleId.TileWidth(before.id), before.left + Length.inches(9))
        assertEquals(before.copy(tileWidth = Length.inches(9)), editor.fireplace)

        editor.drag(HandleId.TileWidth(before.id), before.right)
        assertEquals(before.copy(tileWidth = Length.inches(16)), editor.fireplace)
    }

    @Test
    fun narrowTileBringsTheShelfTooCloseToTheFire() {
        val editor = editing(MantelStyle.SURROUND)

        editor.drag(HandleId.TileWidth(editor.fireplace.id), editor.fireplace.left + Length.inches(4))

        assertEquals(
            listOf(DesignProblem.ShelfTooCloseToFire(editor.mantel.id, Mantel.ShelfClearance)),
            editor.state.value.problems,
        )
    }
}
