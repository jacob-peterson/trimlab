package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame

data class WideColumnPlace(
    private val columns: List<Rect>,
    private val index: Int,
) {
    private val growsRight = index * 2 <= columns.lastIndex
    private val columnsPushed = if (growsRight) columns.lastIndex - index else index
    private val totalWidth = columns.fold(Length.Zero) { total, column -> total + column.width }

    val width: Length get() = columns[index].width

    val edge: Length get() = if (growsRight) columns[index].right else columns[index].left

    val evenWidth: Length get() = totalWidth / columns.size

    fun widthWithEdgeMoved(by: Length): Length {
        val outwards = if (growsRight) by else -by
        return width + outwards * columns.lastIndex / columnsPushed
    }

    fun edgeAt(width: Length): Length {
        val outwards = (width - this.width) * columnsPushed / columns.lastIndex
        return if (growsRight) edge + outwards else edge - outwards
    }

    fun widestWith(smallest: Length): Length = maxOf(smallest, totalWidth - smallest * columns.lastIndex)
}

fun Layout.columnsOf(layer: LayerId): List<Rect> {
    val boxes = pieces.filter { it.layer.id == layer && it.part == Part.BOX && !it.cutShort }.map { it.bounds }
    val lowest = boxes.minOfOrNull { it.bottom }
    return boxes.filter { it.bottom == lowest }
}

fun Layout.wideColumnOf(
    layer: LayerId,
    frame: PictureFrame,
): WideColumnPlace? {
    val columns = columnsOf(layer)
    val index =
        frame.wideColumn
            ?.index
            ?.coerceAtMost(columns.lastIndex)
            ?.takeIf { it >= 0 } ?: return null

    fun apart(right: Int) = columns[right].left - columns[right - 1].right != frame.gap
    val first = (index downTo 1).firstOrNull(::apart) ?: 0
    val end = (index + 1..columns.lastIndex).firstOrNull(::apart) ?: columns.size
    return WideColumnPlace(columns.subList(first, end), index - first).takeIf { end - first > 1 }
}
