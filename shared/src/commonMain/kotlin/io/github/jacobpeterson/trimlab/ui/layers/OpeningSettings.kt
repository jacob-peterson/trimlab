package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.pastLeft
import io.github.jacobpeterson.trimlab.model.pastRight
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.color.BorderFinishPicker
import io.github.jacobpeterson.trimlab.ui.color.ColorPicker
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun OpeningSettings(
    state: EditorState,
    opening: Opening,
    onAction: (EditorAction) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(modifier.fillMaxWidth().testTag(OPENING_SETTINGS), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Section("Size") {
                OpeningValueRow(state, OpeningValue.width(opening), onAction)
                OpeningValueRow(state, OpeningValue.height(opening), onAction)
                if (opening.kind == OpeningKind.FIREPLACE) {
                    OpeningValueRow(state, OpeningValue.tile(opening), onAction)
                    Text(
                        "Width and height include the border",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Section("Position") {
                OpeningValueRow(state, OpeningValue.fromLeft(opening), onAction)
                if (!opening.kind.standsOnFloor) OpeningValueRow(state, OpeningValue.sill(opening), onAction)
                PastTheWall(state.design, opening)
            }
        }
        if (opening.kind == OpeningKind.FIREPLACE) {
            BorderFinishPicker(opening.borderFinish, opening.color, {
                onAction(EditorAction.SetBorderFinish(opening.id, it))
            }, contentPadding = contentPadding)
        }
        opening.kind.colorLabel?.takeIf { opening.borderFinish?.ownColor == null }?.let { label ->
            ColorPicker(label, opening.color, {
                onAction(EditorAction.SetColor(Surface.Opening(opening.id), it))
            }, contentPadding = contentPadding)
        }
        TextButton(onClick = onDelete, modifier = Modifier.align(Alignment.End).padding(contentPadding)) {
            AppIcon(AppIcon.DELETE, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Delete")
        }
    }
}

@Composable
private fun PastTheWall(
    design: WallDesign,
    opening: Opening,
) {
    val format = remember(design.units) { MeasurementFormat(system = design.units.toTapeline()) }
    listOf("left" to opening.pastLeft, "right" to opening.pastRight(design.wall))
        .filter { (_, past) -> past > Length.Zero }
        .forEach { (side, past) ->
            Text(
                "${past.format(format)} is past the $side edge of the wall",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
}

@Composable
private fun OpeningValueRow(
    state: EditorState,
    value: OpeningValue,
    onAction: (EditorAction) -> Unit,
) {
    val handle = state.scene.handles.firstOrNull { it.id == value.handle } ?: return
    val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
    ValueRow(
        name = value.name,
        value = handle.value - value.offset,
        format = format,
        units = state.design.units,
        range = (handle.range.start - value.offset)..(handle.range.endInclusive - value.offset),
        onEdit = {},
        onChange = { onAction(EditorAction.SetHandle(value.handle, it + value.offset)) },
        onScrubStart = { onAction(EditorAction.BeginDrag(value.handle)) },
        onScrub = { onAction(EditorAction.DragTo(value.handle, it + value.offset, Length.Zero)) },
        onScrubEnd = { onAction(EditorAction.EndDrag) },
    )
}

private class OpeningValue(
    val name: String,
    val handle: HandleId,
    val offset: Length,
) {
    companion object {
        fun width(opening: Opening) = OpeningValue("Width", HandleId.OpeningWidth(opening.id), opening.left)

        fun height(opening: Opening) = OpeningValue("Height", HandleId.OpeningHeight(opening.id), opening.bottom)

        fun fromLeft(opening: Opening) =
            OpeningValue("From left", HandleId.OpeningPosition(opening.id), opening.width / 2)

        fun tile(opening: Opening) = OpeningValue("Border width", HandleId.TileWidth(opening.id), opening.left)

        fun sill(opening: Opening) = OpeningValue("Sill height", HandleId.OpeningSill(opening.id), Length.Zero)
    }
}

private val OpeningKind.colorLabel: String?
    get() =
        when (this) {
            OpeningKind.WINDOW -> "Frame color"
            OpeningKind.DOOR, OpeningKind.OUTLET -> "Color"
            OpeningKind.FIREPLACE -> "Border color"
            OpeningKind.DOORWAY -> null
        }

internal const val OPENING_SETTINGS = "opening-settings"

@Preview(widthDp = 360, heightDp = 560)
@Composable
private fun WindowSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.casingWall)
        OpeningSettings(
            state,
            state.design.openings.last(),
            {},
            {},
            Modifier.padding(vertical = 16.dp),
            PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 360, heightDp = 560)
@Composable
private fun FireplaceSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.fireplaceWall)
        OpeningSettings(
            state,
            state.design.openings.first(),
            {},
            {},
            Modifier.padding(vertical = 16.dp),
            PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 360, heightDp = 480)
@Composable
private fun DoorSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.casingWall)
        OpeningSettings(
            state,
            state.design.openings.first(),
            {},
            {},
            Modifier.padding(vertical = 16.dp),
            PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 360)
@Composable
private fun PastTheWallPreview() =
    TrimLabPreview { PastTheWall(SampleDesigns.cutOffWall, SampleDesigns.cutOffWall.openings.first()) }
