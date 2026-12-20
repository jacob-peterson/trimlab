package io.github.jacobpeterson.trimlab.ui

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
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.lowerWall
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun WallSection(
    state: EditorState,
    open: Boolean,
    onToggle: () -> Unit,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val design = state.design
    val format = remember(design.units) { MeasurementFormat(system = design.units.toTapeline()) }
    val inset = contentPadding.plusHorizontal(WallInset)
    Column(modifier.fillMaxWidth().testTag(WALL_SECTION)) {
        LayerRow(
            swatch = listOfNotNull(design.wallColor, design.lowerWall()?.color).map { it.toColor() },
            name = "Wall",
            summary = "${design.wall.width.format(format)} × ${design.wall.height.format(format)}",
            selected = open,
            inset = inset,
            onClick = onToggle,
        )
        AnimatedVisibility(visible = open) {
            WallColorPicker(state, onAction, Modifier.padding(bottom = 12.dp), inset)
        }
    }
}

internal const val WALL_SECTION = "wall-section"

private val WallInset = 12.dp

@Preview(widthDp = 400)
@Composable
private fun OpenWallSectionPreview() = TrimLabPreview {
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
private fun ClosedWallSectionPreview() = TrimLabPreview {
    WallSection(SampleDesigns.state(), open = false, onToggle = {}, onAction = {}, contentPadding = PaddingValues(horizontal = 16.dp))
}
