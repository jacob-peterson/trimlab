package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.components.AppIcon
import io.github.jacobpeterson.trimlab.ui.layers.AddButton
import io.github.jacobpeterson.trimlab.ui.theme.Backdrop
import io.github.jacobpeterson.trimlab.ui.theme.GlassSurface
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.jacobpeterson.trimlab.ui.theme.rememberBackdrop

@Composable
internal fun DesignControls(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onAdd: (() -> Unit)?,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    GlassSurface(backdrop, modifier.testTag(CONTROLS)) {
        Row(
            Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onAction(EditorAction.Undo) },
                enabled = state.canUndo,
            ) { AppIcon(AppIcon.UNDO, "Undo") }
            IconButton(
                onClick = { onAction(EditorAction.Redo) },
                enabled = state.canRedo,
            ) { AppIcon(AppIcon.REDO, "Redo") }
            if (onAdd != null) AddButton(onAdd)
        }
    }
}

internal const val CONTROLS = "controls"

@Preview(widthDp = 240)
@Composable
private fun DesignControlsPreview() =
    TrimLabPreview {
        DesignControls(SampleDesigns.state(), onAction = {}, onAdd = {}, backdrop = rememberBackdrop())
    }
