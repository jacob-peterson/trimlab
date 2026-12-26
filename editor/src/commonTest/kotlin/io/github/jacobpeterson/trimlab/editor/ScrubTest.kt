package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScrubTest {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val base = LayerId("base")
    private val rail = LayerId("rail")
    private val design =
        WallDesign(
            wall,
            listOf(
                TrimLayer(base, Baseboard(Length.inches(4, 1, 4)), TrimLayer.DefaultColor),
                TrimLayer(rail, ChairRail(Length.inches(32), Length.inches(3)), TrimLayer.DefaultColor),
            ),
            UnitSystem.IMPERIAL,
        )

    private val WallEditor.railSize: Length get() =
        (
            state.value.design
                .layer(rail)
                ?.spec as ChairRail
        ).railHeight

    @Test
    fun aScrubChangesTheValueLiveAndEndsAsOneUndoEntry() {
        val editor = WallEditor(design)

        editor.beginScrub(rail, Measurement.RAIL_HEIGHT)
        editor.scrubTo(Length.inches(3, 1, 8))
        assertEquals(Measurement.RAIL_HEIGHT, editor.state.value.scrubbing)
        assertFalse(editor.state.value.canUndo)
        editor.scrubTo(Length.inches(3, 1, 4))
        assertEquals(Length.inches(3, 1, 4), editor.railSize)
        editor.endScrub()

        assertNull(editor.state.value.scrubbing)
        editor.undo()
        assertEquals(Length.inches(3), editor.railSize)
        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun aCancelledScrubPutsTheValueBack() {
        val editor = WallEditor(design)

        editor.beginScrub(rail, Measurement.RAIL_HEIGHT)
        editor.scrubTo(Length.inches(4))
        editor.cancelScrub()

        assertEquals(Length.inches(3), editor.railSize)
        assertFalse(editor.state.value.canUndo)
    }

    @Test
    fun aValueTheLayerCannotTakeIsSkipped() {
        val editor = WallEditor(design)

        editor.beginScrub(base, Measurement.BASEBOARD_HEIGHT)
        editor.scrubTo(Length.inches(5))
        editor.scrubTo(Length.inches(40))
        editor.endScrub()

        assertEquals(
            Baseboard(Length.inches(5)),
            editor.state.value.design
                .layer(base)
                ?.spec,
        )
    }

    @Test
    fun withoutBeginningAScrubNothingMoves() {
        val editor = WallEditor(design)

        editor.scrubTo(Length.inches(4))
        editor.beginScrub(base, Measurement.RAIL_HEIGHT)
        editor.scrubTo(Length.inches(4))

        assertEquals(design, editor.state.value.design)
        assertNull(editor.state.value.scrubbing)
    }

    @Test
    fun endingOrCancellingAScrubLeavesAHandleDragAlone() {
        val editor = WallEditor(design)
        val handle = HandleId.Of(rail, Measurement.RAIL_CENTER_HEIGHT)

        editor.beginDrag(handle)
        editor.dragTo(handle, Length.inches(40), Length.Zero)
        editor.cancelScrub()
        editor.endScrub()

        assertEquals(handle, editor.state.value.dragging)
        editor.endDrag()
        assertTrue(editor.state.value.canUndo)
    }
}
