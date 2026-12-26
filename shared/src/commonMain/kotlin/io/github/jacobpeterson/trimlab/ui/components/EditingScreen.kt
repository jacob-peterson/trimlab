package io.github.jacobpeterson.trimlab.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun EditingScreen(
    title: String,
    onClose: () -> Unit,
    wallHeight: Dp,
    wall: @Composable (Modifier) -> Unit,
    modifier: Modifier,
    contentPadding: PaddingValues,
    controls: @Composable ColumnScope.() -> Unit,
) {
    val sides = Modifier.padding(contentPadding)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader(title, onClose = onClose, modifier = sides)
        wall(Modifier.fillMaxWidth().height(wallHeight).testTag(WALL))
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .bottomInsetPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = controls,
        )
    }
}

internal const val WALL = "wall"

@Preview(widthDp = 400, heightDp = 600)
@Composable
private fun EditingScreenPreview() =
    TrimLabPreview {
        EditingScreen(
            title = "Wall size",
            onClose = {},
            wallHeight = 240.dp,
            wall = { WallCanvas(SampleDesigns.chairRailWall, it) },
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Text("Controls", Modifier.padding(horizontal = 16.dp))
        }
    }
