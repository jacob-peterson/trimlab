package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun EmptyWallPreview() = WallCanvasPreview(SampleDesigns.emptyWall)

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun ChairRailWallPreview() = WallCanvasPreview(SampleDesigns.chairRailWall)

@Composable
private fun WallCanvasPreview(design: WallDesign) {
    TrimLabTheme {
        Surface {
            WallCanvas(design, Modifier.fillMaxSize())
        }
    }
}
