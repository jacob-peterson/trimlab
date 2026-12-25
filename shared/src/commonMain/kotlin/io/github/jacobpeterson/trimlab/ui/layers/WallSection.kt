package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.lowerWall
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.color.WallColorPicker
import io.github.jacobpeterson.trimlab.ui.color.toColor
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.dimension
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun WallSection(
    state: EditorState,
    open: Boolean,
    onToggle: () -> Unit,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onDimension: (Dimension) -> Unit = {},
    onTouchSetting: (Dimension?) -> Unit = {},
    inRoom: Boolean = false,
) {
    val design = state.design
    val format = remember(design.units) { MeasurementFormat(system = design.units.toTapeline()) }
    val inset = contentPadding.plusHorizontal(WallInset)
    Column(modifier.fillMaxWidth().testTag(WALL_SECTION)) {
        LayerRow(
            swatch =
                listOfNotNull(
                    design.wallFinish.colorOver(design.wallColor),
                    design.lowerWall()?.let { it.finish.colorOver(it.color) },
                ).map { it.toColor() },
            name = "Wall",
            summary = "${design.wall.width.format(format)} × ${design.wall.height.format(format)}",
            selected = open,
            inset = inset,
            onClick = onToggle,
            overPhoto = design.wallOverPhoto.takeIf { inRoom },
            onOverPhoto = { onAction(EditorAction.SetOverPhoto(Surface.Wall, it)) },
        )
        AnimatedVisibility(visible = open) {
            Column {
                Column(Modifier.padding(inset).padding(top = 4.dp, bottom = 8.dp)) {
                    WallSizeRow(state, HandleId.WallWidth, Dimension.WallWidth, onAction, onDimension, onTouchSetting)
                    WallSizeRow(state, HandleId.WallHeight, Dimension.WallHeight, onAction, onDimension, onTouchSetting)
                }
                WallColorPicker(state, onAction, Modifier.padding(bottom = 12.dp), inset)
            }
        }
    }
}

@Composable
private fun WallSizeRow(
    state: EditorState,
    id: HandleId,
    dimension: Dimension,
    onAction: (EditorAction) -> Unit,
    onDimension: (Dimension) -> Unit,
    onTouchSetting: (Dimension?) -> Unit,
) {
    val handle = state.scene.handles.firstOrNull { it.id == id } ?: return
    val wall = state.design.wall
    val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
    ValueRow(
        name = id.displayName,
        value = handle.value,
        format = format,
        units = state.design.units,
        range = handle.range,
        onEdit = { onDimension(dimension) },
        onChange = {
            onAction(
                if (id ==
                    HandleId.WallWidth
                ) {
                    EditorAction.SetWall(it, wall.height)
                } else {
                    EditorAction.SetWall(wall.width, it)
                },
            )
        },
        onScrubStart = { onAction(EditorAction.BeginDrag(id)) },
        onScrub = { onAction(EditorAction.DragTo(id, it, Length.Zero)) },
        onScrubEnd = { onAction(EditorAction.EndDrag) },
        modifier = Modifier.touching(dimension, onTouchSetting),
    )
}

internal const val WALL_SECTION = "wall-section"

private val WallInset = 12.dp

@Preview(widthDp = 400)
@Composable
private fun OpenWallSectionPreview() =
    TrimLabPreview {
        WallSection(
            SampleDesigns.state(SampleDesigns.chairRailWall.copy(lowerWallColor = Rgb(0x2C3A4F))),
            open = true,
            onToggle = {},
            onAction = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 400)
@Composable
private fun ClosedWallSectionPreview() =
    TrimLabPreview {
        WallSection(SampleDesigns.state(), open = false, onToggle = {
        }, onAction = {}, contentPadding = PaddingValues(horizontal = 16.dp))
    }
