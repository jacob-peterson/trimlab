package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.ui.layers.AddButton
import io.github.jacobpeterson.trimlab.ui.layers.RowInset
import io.github.jacobpeterson.trimlab.ui.layers.plusHorizontal
import io.github.jacobpeterson.trimlab.ui.layers.selectedLayer
import io.github.jacobpeterson.trimlab.ui.nameOf
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal enum class SheetStop { LOW, HALF, FULL }

internal class SheetTops(
    room: Dp,
    picture: Dp,
    header: Dp,
) {
    val full: Dp = minOf(SmallestPicture, room / 2)
    val half: Dp = minOf(room / 2, picture).coerceAtLeast(full)
    val low: Dp = (room - header).coerceAtLeast(half)
}

@Composable
internal fun rememberSheet(): AnchoredDraggableState<SheetStop> =
    rememberSaveable(saver = AnchoredDraggableState.Saver()) { AnchoredDraggableState(SheetStop.HALF) }

@Composable
internal fun AnchoredDraggableState<SheetStop>.topWithin(tops: SheetTops): () -> Int {
    val density = LocalDensity.current
    val stops =
        remember(tops.low, tops.half, tops.full, density) {
            with(density) {
                DraggableAnchors {
                    SheetStop.LOW at tops.low.toPx()
                    SheetStop.HALF at tops.half.toPx()
                    SheetStop.FULL at tops.full.toPx()
                }
            }
        }
    SideEffect { if (anchors != stops) updateAnchors(stops, targetValue) }
    return { (if (offset.isNaN()) stops.positionOf(currentValue) else offset).roundToInt() }
}

@Composable
internal fun SheetHeader(
    title: String,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    sheet: AnchoredDraggableState<SheetStop>? = null,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scope = rememberCoroutineScope()
    val dragged =
        if (sheet == null) {
            Modifier
        } else {
            val next = if (sheet.targetValue == SheetStop.HALF) SheetStop.FULL else SheetStop.HALF
            Modifier
                .anchoredDraggable(
                    sheet,
                    Orientation.Vertical,
                    flingBehavior = AnchoredDraggableDefaults.flingBehavior(sheet),
                ).clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = if (sheet.targetValue == SheetStop.FULL) "Show less" else "Show more",
                ) {
                    scope.launch { sheet.animateTo(next) }
                }
        }
    Box(
        modifier
            .fillMaxWidth()
            .height(SheetHeaderHeight)
            .then(dragged)
            .testTag(SHEET_HEADER),
    ) {
        if (sheet != null) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .size(32.dp, 4.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
            )
        }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(contentPadding.plusHorizontal(RowInset))
                .padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            AddButton(onAdd)
        }
    }
}

internal val EditorState.selectedName: String?
    get() = selectedLayer?.let { design.layers.nameOf(it) } ?: selectedOpening?.let { design.nameOf(it) }

internal const val SHEET_HEADER = "sheet-header"

internal val SheetHeaderHeight = 68.dp
private val SmallestPicture = 120.dp

@Preview(widthDp = 360)
@Composable
private fun SheetHeaderPreview() = TrimLabPreview { SheetHeader("Layers", onAdd = {}, sheet = rememberSheet()) }

@Preview(widthDp = 360)
@Composable
private fun SidePanelHeaderPreview() = TrimLabPreview { SheetHeader("Layers", onAdd = {}) }
