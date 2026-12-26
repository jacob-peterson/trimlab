package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.components.bottomControlsLift
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WallAndPanel(
    sheet: AnchoredDraggableState<SheetStop>,
    typing: Boolean,
    wallHeight: (width: Dp) -> Dp,
    wall: @Composable (Modifier) -> Unit,
    panel: @Composable (modifier: Modifier, shape: Shape, beside: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) = BoxWithConstraints(modifier) {
    val tops = SheetTops(maxHeight, wallHeight(maxWidth), ClearOfTheControls + bottomControlsLift)
    val settled = sheet.topWithin(tops)
    val keypadTop = with(LocalDensity.current) { (maxHeight - KeypadSheetHeight).roundToPx() }
    val fullTop = with(LocalDensity.current) { tops.full.roundToPx() }
    val top = { if (typing) maxOf(keypadTop, fullTop) else settled() }
    if (maxWidth > maxHeight) {
        Row(Modifier.fillMaxSize()) {
            wall(Modifier.weight(1f).fillMaxHeight())
            panel(
                Modifier
                    .width(minOf(SidePanelWidth, this@BoxWithConstraints.maxWidth / 2))
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End)),
                SidePanelShape,
                true,
            )
        }
    } else {
        Box(Modifier.fillMaxSize()) {
            wall(Modifier.fillMaxWidth().between({ 0 }) { top() })
            panel(Modifier.fillMaxWidth().between(top) { it }, BottomSheetDefaults.ExpandedShape, false)
        }
    }
}

private fun Modifier.between(
    top: () -> Int,
    bottom: (height: Int) -> Int,
): Modifier =
    layout { measurable, constraints ->
        val start = top()
        val height = (bottom(constraints.maxHeight) - start).coerceAtLeast(0)
        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
        layout(placeable.width, constraints.maxHeight) { placeable.place(0, start) }
    }

private val KeypadSheetHeight = 440.dp
private val SidePanelWidth = 380.dp
private val SidePanelShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)

@Preview(widthDp = 400, heightDp = 640)
@Composable
private fun WallAbovePanelPreview() = TrimLabPreview { WallAndPanelPreview() }

@Preview(widthDp = 860, heightDp = 400)
@Composable
private fun WallBesidePanelPreview() = TrimLabPreview { WallAndPanelPreview() }

@Composable
private fun WallAndPanelPreview() =
    WallAndPanel(
        sheet = rememberSheet(),
        typing = false,
        wallHeight = { it / 2 },
        wall = { Box(it.background(MaterialTheme.colorScheme.surface)) },
        panel = { placed, shape, _ ->
            Surface(placed, shape, MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 6.dp) {}
        },
        modifier = Modifier.fillMaxSize(),
    )
