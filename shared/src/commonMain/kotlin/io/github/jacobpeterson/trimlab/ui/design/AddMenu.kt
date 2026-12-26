package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.components.ModalScreen
import io.github.jacobpeterson.trimlab.ui.layers.AddTrimSheet
import io.github.jacobpeterson.trimlab.ui.photo.RoomPhoto
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun AddMenu(
    menu: MutableTransitionState<Boolean>,
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onClose: () -> Unit,
    contentPadding: PaddingValues,
    photo: RoomPhoto?,
) {
    val open = menu.targetState
    var offered by remember { mutableStateOf(state) }
    LaunchedEffect(open, state) { if (open) offered = state }
    ModalScreen(menu) {
        AddTrimSheet(
            state = if (open) state else offered,
            onAction = onAction,
            onClose = onClose,
            contentPadding = contentPadding,
            photo = photo,
        )
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun AddMenuPreview() =
    TrimLabPreview {
        AddMenu(
            menu = MutableTransitionState(true),
            state = SampleDesigns.state(),
            onAction = {},
            onClose = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
            photo = null,
        )
    }
