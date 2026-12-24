package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.ui.layers.DeletableLayer
import io.github.jacobpeterson.trimlab.ui.layers.DeleteButton
import io.github.jacobpeterson.trimlab.ui.layers.LayerRow
import io.github.jacobpeterson.trimlab.ui.layers.RowInset
import io.github.jacobpeterson.trimlab.ui.layers.plusHorizontal
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

internal class PhotoTool(
    val label: String,
    val onClick: () -> Unit,
)

@Composable
internal fun PhotoSection(
    photo: ImageBitmap,
    shown: Boolean,
    onShown: (Boolean) -> Unit,
    open: Boolean,
    onToggle: () -> Unit,
    tools: List<PhotoTool>,
    light: PhotoLight,
    onLight: (PhotoLight) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val inset = contentPadding.plusHorizontal(RowInset)
    DeletableLayer(PHOTO_LAYER, onDelete, contentPadding, modifier) {
        LayerRow(
            swatch = emptyList(),
            name = PHOTO_LAYER,
            summary = if (shown) "Your wall" else "Hidden, showing a drawn wall",
            selected = open,
            inset = inset,
            onClick = onToggle,
            overPhoto = shown,
            onOverPhoto = onShown,
            switchDescription = SHOW_PHOTO,
            picture = photo,
        )
        AnimatedVisibility(visible = open) {
            Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                FlowRow(Modifier.padding(inset), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tools.forEach { Tool(it) }
                }
                LightPicker(light, onLight, Modifier.padding(inset))
                DeleteButton(onDelete, Modifier.align(Alignment.End).padding(inset))
            }
        }
    }
}

@Composable
private fun Tool(tool: PhotoTool) = AssistChip(onClick = tool.onClick, label = { Text(tool.label) })

@Composable
private fun LightPicker(
    light: PhotoLight,
    onLight: (PhotoLight) -> Unit,
    modifier: Modifier = Modifier,
) = Column(modifier.padding(top = 8.dp)) {
    Text("Light comes from", style = MaterialTheme.typography.labelLarge)
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PhotoLight.entries.forEach { choice ->
            FilterChip(selected = choice == light, onClick = { onLight(choice) }, label = { Text(choice.displayName) })
        }
    }
}

internal val PhotoLight.displayName: String
    get() =
        when (this) {
            PhotoLight.AUTO -> "Auto"
            PhotoLight.LEFT -> "Left"
            PhotoLight.ABOVE -> "Above"
            PhotoLight.RIGHT -> "Right"
        }

internal const val PHOTO_LAYER = "Photo"
internal const val SHOW_PHOTO = "Show the photo"
internal const val WALL_CORNERS = "The wall's corners"
internal const val IN_FRONT = "What stands in front"
internal const val FIND_OPENINGS = "Find openings"
internal const val WALL_SIZE = "Wall size"
internal const val CHANGE_PHOTO = "Change the photo"

@Preview(widthDp = 400)
@Composable
private fun OpenPhotoSectionPreview() = TrimLabPreview { PhotoSectionPreview(open = true) }

@Preview(widthDp = 400)
@Composable
private fun ClosedPhotoSectionPreview() = TrimLabPreview { PhotoSectionPreview(open = false) }

@Composable
private fun PhotoSectionPreview(open: Boolean) =
    PhotoSection(
        grayPhoto(),
        shown = true,
        onShown = {},
        open = open,
        onToggle = {},
        tools =
            listOf(WALL_CORNERS, IN_FRONT, FIND_OPENINGS, WALL_SIZE, CHANGE_PHOTO).map { PhotoTool(it, {}) },
        light = PhotoLight.AUTO,
        onLight = {},
        onDelete = {},
        contentPadding = PaddingValues(horizontal = 16.dp),
    )

@Preview
@Composable
private fun ToolPreview() = TrimLabPreview { Tool(PhotoTool(WALL_CORNERS, {})) }

@Preview(widthDp = 400)
@Composable
private fun LightPickerPreview() = TrimLabPreview { LightPicker(PhotoLight.LEFT, onLight = {}) }
