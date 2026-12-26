package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.layout.columnsOf
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.scene.handles.snapGrid
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun FrameColumns(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layer = state.selectedLayer ?: return
    val frame = layer.spec as? PictureFrame ?: return
    val design = state.design
    val onTheWall = remember(design, layer.id) { design.layout().columnsOf(layer.id).size }

    fun set(next: PictureFrame) = onAction(EditorAction.SetSpec(layer.id, next))
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CountStepper(
            "Columns",
            frame.boxCount,
            frame.mostBoxesIn(design.wall.width),
            { set(frame.copy(boxCount = it)) },
        )
        if (onTheWall > 1 && frame.boxCount > 1) {
            Section("Wide column") {
                WideColumnPicker(
                    columns = onTheWall,
                    wide = frame.wideColumn?.index?.coerceAtMost(onTheWall - 1),
                    onPick = { column ->
                        set(
                            column?.let { frame.withWideColumn(it, design.wall.width, design.units.snapGrid) }
                                ?: frame.copy(wideColumn = null),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun WideColumnPicker(
    columns: Int,
    wide: Int?,
    onPick: (Int?) -> Unit,
) = FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    FilterChip(selected = wide == null, onClick = { onPick(null) }, label = { Text("None") })
    repeat(columns) { column ->
        FilterChip(
            selected = column == wide,
            onClick = { onPick(column) },
            label = { Text("${column + 1}") },
            modifier = Modifier.semantics { contentDescription = "Column ${column + 1}" },
        )
    }
}

@Preview(widthDp = 360)
@Composable
private fun FrameColumnsPreview() =
    TrimLabPreview {
        FrameColumns(
            SampleDesigns.state(SampleDesigns.wideColumnWall, selection = SampleDesigns.pictureFrames),
            onAction = {},
        )
    }

@Preview(widthDp = 360)
@Composable
private fun WideColumnPickerPreview() = TrimLabPreview { WideColumnPicker(columns = 5, wide = null, onPick = {}) }
