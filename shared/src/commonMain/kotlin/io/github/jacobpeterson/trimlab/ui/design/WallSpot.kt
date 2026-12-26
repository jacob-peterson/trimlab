package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.components.WALL
import io.github.jacobpeterson.trimlab.ui.photo.DecodedPhoto
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun WallSpot(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onDimension: (Dimension) -> Unit,
    onAdd: () -> Unit,
    inRoom: Boolean,
    photo: DecodedPhoto?,
    wallHandles: Boolean,
    highlight: Dimension?,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onDismissHint: (() -> Unit)? = null,
) = Box(modifier) {
    if (photo != null) {
        EditablePhoto(
            state = state,
            onAction = onAction,
            photo = photo.image,
            corners = photo.corners,
            modifier = Modifier.fillMaxSize().testTag(WALL),
            foreground = photo.foreground,
            highlight = highlight,
            onDimension = onDimension,
        )
    }
    if (!inRoom) {
        EditableWall(
            state = state,
            onAction = onAction,
            modifier = Modifier.fillMaxSize().testTag(WALL),
            wallHandles = wallHandles,
            highlight = highlight,
            onDimension = onDimension,
        )
        if (state.design.isBlank) {
            EmptyWallInvite(onAdd = onAdd, modifier = Modifier.align(Alignment.Center).padding(contentPadding))
        }
    }
    if (onDismissHint != null) {
        DragHint(
            onDismiss = onDismissHint,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).padding(contentPadding),
        )
    }
}

@Preview(widthDp = 400, heightDp = 400)
@Composable
private fun WallSpotPreview() =
    TrimLabPreview {
        WallSpot(
            state = SampleDesigns.state(selection = SampleDesigns.baseboard),
            onAction = {},
            onDimension = {},
            onAdd = {},
            inRoom = false,
            photo = null,
            wallHandles = false,
            highlight = null,
            modifier = Modifier.fillMaxSize(),
            onDismissHint = {},
        )
    }
