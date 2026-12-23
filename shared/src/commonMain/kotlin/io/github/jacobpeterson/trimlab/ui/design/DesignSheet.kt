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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal enum class SheetStop { LOW, HALF, FULL }

internal class SheetTops(
    room: Dp,
    picture: Dp,
    lowest: Dp,
) {
    val full: Dp = minOf(SmallestPicture, room / 2)
    val half: Dp = minOf(room / 2, picture).coerceAtLeast(full)
    val low: Dp = (room - lowest).coerceAtLeast(half)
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

internal fun Modifier.tuckedBelow(
    sheet: AnchoredDraggableState<SheetStop>,
    distance: Dp,
): Modifier =
    offset {
        val raised = sheet.anchors.positionOf(SheetStop.LOW) - sheet.offset
        IntOffset(0, if (raised.isNaN()) 0 else (distance.toPx() - raised).roundToInt().coerceAtLeast(0))
    }

@Composable
internal fun SheetHandle(
    sheet: AnchoredDraggableState<SheetStop>,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val next = if (sheet.targetValue == SheetStop.HALF) SheetStop.FULL else SheetStop.HALF
    Box(
        modifier
            .fillMaxWidth()
            .height(SheetHandleHeight)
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
            }.semantics { contentDescription = "Layers" }
            .testTag(SHEET_HANDLE),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape))
    }
}

internal const val SHEET_HANDLE = "sheet-handle"

private val SheetHandleHeight = 24.dp
private val SmallestPicture = 120.dp

@Preview(widthDp = 360)
@Composable
private fun SheetHandlePreview() = TrimLabPreview { SheetHandle(rememberSheet()) }
