package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.layers.DeletableLayer
import io.github.jacobpeterson.trimlab.ui.layers.DeleteButton
import io.github.jacobpeterson.trimlab.ui.layers.LayerRow
import io.github.jacobpeterson.trimlab.ui.layers.RowInset
import io.github.jacobpeterson.trimlab.ui.layers.plusHorizontal
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

internal class PhotoTool(
    val label: String,
    val onClick: () -> Unit,
    val icon: AppIcon? = null,
)

@Composable
internal fun PhotoSection(
    photo: ImageBitmap,
    shown: Boolean,
    onShown: (Boolean) -> Unit,
    open: Boolean,
    onToggle: () -> Unit,
    tools: List<PhotoTool>,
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
                DeleteButton(onDelete, Modifier.align(Alignment.End).padding(inset))
            }
        }
    }
}

@Composable
private fun Tool(tool: PhotoTool) =
    AssistChip(
        onClick = tool.onClick,
        label = { Text(tool.label) },
        leadingIcon =
            tool.icon?.let { { AppIcon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
    )

internal const val PHOTO_LAYER = "Photo"
internal const val SHOW_PHOTO = "Show the photo"
internal const val WALL_CORNERS = "The wall's corners"
internal const val IN_FRONT = "What stands in front"
internal const val FIND_OPENINGS = "Find openings"
internal const val WALL_SIZE = "Wall size"
internal const val CHANGE_PHOTO = "Change the photo"
internal const val SHARE_PHOTO = "Share the photo"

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
            listOf(WALL_CORNERS, IN_FRONT, FIND_OPENINGS, WALL_SIZE, CHANGE_PHOTO).map { PhotoTool(it, {}) } +
                PhotoTool(SHARE_PHOTO, {}, AppIcon.SHARE),
        onDelete = {},
        contentPadding = PaddingValues(horizontal = 16.dp),
    )

@Preview
@Composable
private fun ToolPreview() = TrimLabPreview { Tool(PhotoTool(SHARE_PHOTO, {}, AppIcon.SHARE)) }
