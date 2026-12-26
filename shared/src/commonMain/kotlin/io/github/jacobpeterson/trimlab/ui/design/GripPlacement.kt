package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.scene.Axis
import io.github.jacobpeterson.trimlab.scene.Point
import io.github.jacobpeterson.trimlab.scene.handles.GripPlace
import io.github.jacobpeterson.trimlab.scene.handles.Handle
import io.github.jacobpeterson.trimlab.scene.view.WallView
import io.github.jacobpeterson.trimlab.ui.canvas.toOffset
import kotlin.math.sign
import io.github.jacobpeterson.trimlab.layout.Rect as WallRect

internal fun Density.gripCentre(
    view: WallView,
    handle: Handle,
    canvas: IntSize,
): Offset {
    val centre = view.toScreen(handle.at).toOffset()
    val placed =
        when (val place = handle.place) {
            GripPlace.OnHandle -> centre
            is GripPlace.Beside -> beside(view, handle.at, place.clearance, canvas)
            is GripPlace.AtCorner -> centre.spreadFrom(view.boxAround(place.outline), LeastCornerGap.toPx())
            is GripPlace.Outside -> outside(view.boxAround(place.outline), canvas)
        }
    return keptOn(canvas, handle, placed)
}

internal fun Density.pillCorner(
    handle: Handle,
    grip: Offset,
    pill: IntSize,
    canvas: IntSize,
): Offset {
    val gap = PillGap.toPx()
    val aside = FreeGripHalf.toPx() + gap
    val corner =
        when {
            handle.place is GripPlace.Outside -> {
                val fits = grip.x + aside + pill.width + EdgeGap.toPx() <= canvas.width
                Offset(if (fits) grip.x + aside else grip.x - aside - pill.width, grip.y - pill.height / 2f)
            }

            handle.axis == Axis.HORIZONTAL -> {
                Offset(grip.x - pill.width / 2f, grip.y - handle.gripHalfHeight.toPx() - gap - pill.height)
            }

            else -> {
                Offset(grip.x + GripHalf.toPx() + gap, grip.y - pill.height / 2f)
            }
        }
    return Offset(
        corner.x.keptWithin(canvas.width - pill.width, EdgeGap.toPx()),
        corner.y.keptWithin(canvas.height - pill.height, EdgeGap.toPx()),
    )
}

private fun Density.beside(
    view: WallView,
    at: Point,
    clearance: Length,
    canvas: IntSize,
): Offset {
    val centre = view.toScreen(at).toOffset()
    val half = FreeGripHalf.toPx()
    val aside = Offset(view.toScreen(at.copy(x = at.x + clearance)).x - centre.x + SideGripGap.toPx() + half, 0f)
    return if (centre.x + aside.x + half <= canvas.width) centre + aside else centre - aside
}

private fun Density.outside(
    box: Rect,
    canvas: IntSize,
): Offset {
    val spread = maxOf(0f, LeastCornerGap.toPx() - box.height) / 2
    val away = spread + GripHalf.toPx() + SideGripGap.toPx() + FreeGripHalf.toPx()
    val margin = FreeGripHalf.toPx() + EdgeGap.toPx()
    val below = box.bottom + away
    val above = box.top - away
    val y =
        when {
            below + margin <= canvas.height -> below
            above - margin >= 0f -> above
            else -> box.center.y
        }
    return Offset(box.center.x, y)
}

private fun Offset.spreadFrom(
    box: Rect,
    least: Float,
): Offset {
    val outwards = this - box.center
    return this +
        Offset(
            sign(outwards.x) * maxOf(0f, least - box.width) / 2,
            sign(outwards.y) * maxOf(0f, least - box.height) / 2,
        )
}

private fun WallView.boxAround(outline: WallRect): Rect {
    val corners =
        listOf(outline.left, outline.right).flatMap { x ->
            listOf(outline.bottom, outline.top).map { y -> toScreen(Point(x, y)).toOffset() }
        }
    return Rect(corners.minOf { it.x }, corners.minOf { it.y }, corners.maxOf { it.x }, corners.maxOf { it.y })
}

private fun Density.keptOn(
    canvas: IntSize,
    handle: Handle,
    centre: Offset,
): Offset {
    val grip = handle.gripAxes.gripSize.toSize()
    return Offset(
        centre.x.keptWithin(canvas.width, EdgeGap.toPx() + grip.width / 2),
        centre.y.keptWithin(canvas.height, EdgeGap.toPx() + grip.height / 2),
    )
}

private fun Float.keptWithin(
    end: Int,
    gap: Float,
): Float = coerceIn(gap, maxOf(gap, end - gap))

private val Handle.gripHalfHeight: Dp get() = if (crossing == null) GripHalf else FreeGripHalf

private val PillGap = 4.dp
private val EdgeGap = 5.dp
private val GripHalf = 8.dp
internal val FreeGripHalf = 14.dp
private val SideGripGap = 4.dp
private val LeastCornerGap = 28.dp
