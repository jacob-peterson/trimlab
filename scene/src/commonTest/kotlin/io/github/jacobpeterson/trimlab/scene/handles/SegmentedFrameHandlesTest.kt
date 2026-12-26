package io.github.jacobpeterson.trimlab.scene.handles

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import kotlin.test.Test
import kotlin.test.assertEquals

class SegmentedFrameHandlesTest {
    private val frames = LayerId("frames")
    private val stacked =
        PictureFrame(
            boxCount = 4,
            sideMargin = Length.inches(4),
            gap = Length.inches(4),
            topMargin = Length.inches(8),
            bottomMargin = Length.inches(4),
            moldingWidth = Length.inches(1),
            region = Region.FULL_HEIGHT,
            upperRowHeights = listOf(Length.inches(20)),
        )

    private val scene = sceneWith(Opening(OpeningId("door"), OpeningKind.DOOR, Length.inches(48)))

    private fun sceneWith(opening: Opening) =
        SceneBuilder().build(
            WallDesign(
                Wall(Length.feetAndInches(12), Length.feetAndInches(8)),
                listOf(TrimLayer(frames, stacked, Rgb(0xFFFFFF))),
                UnitSystem.IMPERIAL,
                openings = listOf(opening),
            ),
        )

    private fun handle(id: HandleId) = scene.handles.single { it.id == id }

    @Test
    fun rowHandlesFollowTheRowsAcrossEverySegment() {
        val split = handle(HandleId.RowSplit(frames, 0))

        assertEquals(Length.inches(68), split.at.y)
        assertEquals(Length.inches(4)..Length.inches(140), split.span)
        assertEquals(Length.inches(88), handle(HandleId.TopMargin(frames)).at.y)
        assertEquals(Length.inches(4), handle(HandleId.Of(frames, Measurement.BOTTOM_MARGIN)).at.y)
    }

    @Test
    fun boxesOverAndUnderAWindowLeaveTheHandlesOnTheWholeRows() {
        val handles =
            sceneWith(Opening(OpeningId("window"), OpeningKind.WINDOW, Length.inches(48)))
                .handles
                .filter { it.id.layer == frames }

        assertEquals(scene.handles.filter { it.id.layer == frames }, handles)
    }

    @Test
    fun theBoxHandlesSitOnTheFirstRow() {
        assertEquals(Length.inches(44), handle(HandleId.BoxCount(frames)).at.x)
        assertEquals(Length.inches(4), handle(HandleId.Of(frames, Measurement.SIDE_MARGIN)).at.x)
        assertEquals(Length.inches(116), handle(HandleId.Of(frames, Measurement.BOX_GAP)).at.x)
    }
}
