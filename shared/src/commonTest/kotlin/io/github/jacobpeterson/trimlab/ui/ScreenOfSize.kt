package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun ScreenOfSize(
    screen: DpSize,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints {
        val shrink = minOf(1f, maxWidth / screen.width, maxHeight / screen.height)
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density * shrink, density.fontScale)) {
            Box(Modifier.requiredSize(screen)) { content() }
        }
    }
}

@Preview(widthDp = 430, heightDp = 200)
@Composable
private fun ScreenOfSizePreview() =
    TrimLabPreview {
        ScreenOfSize(DpSize(860.dp, 400.dp)) { WallCanvas(SampleDesigns.chairRailWall, Modifier.fillMaxSize()) }
    }
