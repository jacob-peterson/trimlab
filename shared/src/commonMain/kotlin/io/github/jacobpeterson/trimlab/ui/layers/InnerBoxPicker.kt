package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun InnerBoxPicker(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
) {
    val layer = state.selectedLayer ?: return
    val frame = layer.spec as? PictureFrame ?: return
    val span = state.design.spanOf(frame.region) ?: return
    val gaps = frame.innerBoxGapRangeIn(state.design.wall.width, span.endInclusive - span.start)
    if (gaps == null && frame.innerBoxGap == null) return
    Section("Frame") {
        Segmented(
            options = listOf(false, true),
            selected = frame.innerBoxGap != null,
            label = { double -> if (double) "Double" else "Single" },
        ) { double ->
            val gap = gaps?.takeIf { double }?.let(PictureFrame.DefaultInnerBoxGap::coerceIn)
            onAction(EditorAction.SetSpec(layer.id, frame.copy(innerBoxGap = gap)))
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun InnerBoxPickerPreview() =
    TrimLabPreview {
        InnerBoxPicker(
            SampleDesigns.state(SampleDesigns.doubleFrameWall, selection = SampleDesigns.pictureFrames),
            onAction = {},
        )
    }
