package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame

data class FrameCornerPlace(
    val x: Length,
    val y: Length,
    val isBesideOpening: Boolean,
    val width: Length,
    val roomInwards: Length,
    val roomToWallEnd: Length,
)

fun Layout.frameCornerOf(
    layer: LayerId,
    frame: PictureFrame,
    onLeft: Boolean,
    onTop: Boolean,
): FrameCornerPlace? {
    val boxes = pieces.filter { it.layer.id == layer && it.part == Part.BOX }
    val y = (if (onTop) boxes.maxOfOrNull { it.bounds.top } else boxes.minOfOrNull { it.bounds.bottom }) ?: return null
    val row = boxes.filter { (if (onTop) it.bounds.top else it.bounds.bottom) == y }.sortedBy { it.bounds.left }
    val outermost = if (onLeft) row.first() else row.last()
    val run =
        row
            .filter { it.cutShort == outermost.cutShort }
            .map { it.bounds }
            .runsApartBy(frame.gap)
            .first { outermost.bounds in it }
    val x = if (onLeft) run.first().left else run.last().right
    val wallEnd = if (onLeft) bounds.left + frame.leftMargin else bounds.right - frame.rightMargin
    val isBesideOpening = x != wallEnd && !outermost.cutShort
    return FrameCornerPlace(
        x = x,
        y = y,
        isBesideOpening = isBesideOpening,
        width = if (isBesideOpening) run.width else frame.framesWidthIn(bounds.width),
        roomInwards = if (isBesideOpening) roomBesideOpenings(layer, frame) else frame.spareIn(run),
        roomToWallEnd = if (onLeft) x - bounds.left else bounds.right - x,
    )
}

fun Layout.framesReachAnOpening(
    layer: LayerId,
    frame: PictureFrame,
): Boolean = columnsOf(layer).runsApartBy(frame.gap).any { endsAtOpenings(it, frame) > 0 }

private fun Layout.roomBesideOpenings(
    layer: LayerId,
    frame: PictureFrame,
): Length =
    columnsOf(layer)
        .runsApartBy(frame.gap)
        .mapNotNull { run -> endsAtOpenings(run, frame).takeIf { it > 0 }?.let { frame.spareIn(run) / it } }
        .minOrNull() ?: Length.Zero

private fun Layout.endsAtOpenings(
    run: List<Rect>,
    frame: PictureFrame,
): Int =
    listOf(
        run.first().left != bounds.left + frame.leftMargin,
        run.last().right != bounds.right - frame.rightMargin,
    ).count { it }

private fun PictureFrame.spareIn(run: List<Rect>): Length =
    maxOf(Length.Zero, run.width - gap * run.lastIndex - smallestBox * run.size)

private val List<Rect>.width: Length get() = last().right - first().left

internal fun List<Rect>.runsApartBy(gap: Length): List<List<Rect>> =
    fold(emptyList()) { runs, box ->
        val run = runs.lastOrNull()
        if (run != null && box.left - run.last().right == gap) {
            runs.dropLast(1) + listOf(run + box)
        } else {
            runs + listOf(listOf(box))
        }
    }
