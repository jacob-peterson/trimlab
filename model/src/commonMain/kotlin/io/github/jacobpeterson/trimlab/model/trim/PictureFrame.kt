package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.math.abs
import kotlin.math.sign

data class PictureFrame(
    val boxCount: Int,
    val sideMargin: Length,
    val gap: Length,
    val topMargin: Length,
    val bottomMargin: Length,
    val moldingWidth: Length,
    override val region: Region = Region.BELOW_RAIL,
    override val profile: Profile = Profile.FLAT,
    val upperRowHeights: List<Length> = emptyList(),
    val offsets: FrameOffsets = FrameOffsets(),
    val wideColumn: WideColumn? = null,
    val innerBoxGap: Length? = null,
) : PanelSpec {
    init {
        require(boxCount >= 1) { "a picture frame needs at least one box, was $boxCount" }
    }

    override val kind: TrimKind get() = TrimKind.PICTURE_FRAME

    override val standards: List<Standard> get() = Standards

    override fun withRegion(region: Region): PictureFrame = copy(region = region)

    override val measurements: Map<Measurement, Length>
        get() =
            buildMap {
                if (offsets.fromLeft == Length.Zero &&
                    offsets.fromRight == Length.Zero
                ) {
                    put(Measurement.SIDE_MARGIN, sideMargin)
                }
                put(Measurement.BOX_GAP, gap)
                wideColumn?.takeIf { boxCount > 1 }?.let { put(Measurement.WIDE_COLUMN_WIDTH, it.width) }
                innerBoxGap?.let { put(Measurement.INNER_BOX_GAP, it) }
                put(Measurement.TOP_MARGIN, topMargin)
                put(Measurement.BOTTOM_MARGIN, bottomMargin)
                put(Measurement.MOLDING_WIDTH, moldingWidth)
            }

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): PictureFrame? =
        when (measurement) {
            Measurement.SIDE_MARGIN -> withSideMargin(value)
            Measurement.BOX_GAP -> copy(gap = value)
            Measurement.WIDE_COLUMN_WIDTH -> wideColumn?.let { copy(wideColumn = it.copy(width = value)) }
            Measurement.INNER_BOX_GAP -> innerBoxGap?.let { copy(innerBoxGap = value) }
            Measurement.TOP_MARGIN -> copy(topMargin = value)
            Measurement.BOTTOM_MARGIN -> copy(bottomMargin = value)
            Measurement.MOLDING_WIDTH -> copy(moldingWidth = value)
            else -> null
        }

    fun boxWidthIn(width: Length): Length = (framesWidthIn(width) - gap * (boxCount - 1)) / boxCount

    val leftMargin: Length get() = sideMargin + offsets.fromLeft

    val rightMargin: Length get() = sideMargin + offsets.fromRight

    val openingMargin: Length get() = sideMargin + offsets.opening - abs(offsets.shift.ticks).let(::Length)

    val smallestBox: Length get() = moldingWidth * SMALLEST_BOX_IN_MOLDINGS

    fun innerBoxGapRangeIn(
        width: Length,
        height: Length,
    ): ClosedRange<Length>? {
        val widest = maxOf(boxWidthIn(width), wideColumn?.width?.takeIf { boxCount > 1 } ?: Length.Zero)
        val tallest = boxHeightsIn(height).max()
        val most = (minOf(widest, tallest) - smallestBox) / 2 - moldingWidth
        return (LeastMargin..most).takeUnless { it.isEmpty() }
    }

    private fun withSideMargin(margin: Length): PictureFrame =
        copy(sideMargin = margin, offsets = offsets.keeping(LeastMargin - margin))

    fun inSegment(
        atWallLeft: Boolean,
        atWallRight: Boolean,
        boxCount: Int,
    ): PictureFrame {
        val besideOpenings = offsets.besideOpenings(LeastMargin - sideMargin)
        return copy(
            boxCount = boxCount,
            offsets =
                FrameOffsets(
                    left = if (atWallLeft) offsets.fromLeft else besideOpenings.left,
                    right = if (atWallRight) offsets.fromRight else besideOpenings.right,
                ),
        )
    }

    fun plainBoxWidthIn(width: Length): Length = (width - sideMargin * 2 - gap * (boxCount - 1)) / boxCount

    fun withMargins(
        left: Length,
        right: Length,
    ): PictureFrame =
        copy(
            offsets =
                offsets.copy(
                    left = left - sideMargin - offsets.shift,
                    right = right - sideMargin + offsets.shift,
                ),
        )

    fun shiftedTo(left: Length): PictureFrame = copy(offsets = offsets.copy(shift = offsets.shift + left - leftMargin))

    fun framesWidthIn(width: Length): Length = width - leftMargin - rightMargin

    val leastFramesWidth: Length get() = smallestBox * boxCount + gap * (boxCount - 1)

    fun wideColumnRangeIn(width: Length): ClosedRange<Length> {
        val room = framesWidthIn(width) - (gap + smallestBox) * (boxCount - 1)
        return smallestBox..maxOf(smallestBox, room)
    }

    fun withWideColumn(
        index: Int,
        wallWidth: Length,
        precision: Precision,
    ): PictureFrame {
        val width = wideColumn?.width ?: (boxWidthIn(wallWidth) * 3 / 2).roundTo(precision)
        return copy(wideColumn = WideColumn(index, width.coerceIn(wideColumnRangeIn(wallWidth))))
    }

    fun withWideColumnRefitted(
        before: PictureFrame,
        from: Length,
        to: Length,
        precision: Precision,
    ): PictureFrame {
        if (wideColumn == null || before.wideColumn != wideColumn || before.boxCount != boxCount) return this
        val evenBefore = before.boxWidthIn(from)
        val evenAfter = boxWidthIn(to)
        if (evenBefore == evenAfter || minOf(evenBefore, evenAfter) <= Length.Zero) return this
        val width = Length(wideColumn.width.ticks * evenAfter.ticks / evenBefore.ticks).roundTo(precision)
        return copy(wideColumn = wideColumn.copy(width = width))
    }

    val rows: Int get() = upperRowHeights.size + 1

    fun boxHeightIn(height: Length): Length = height - topMargin - bottomMargin

    fun boxHeightsIn(height: Length): List<Length> {
        val upper = upperRowHeights.fold(Length.Zero, Length::plus) + gap * upperRowHeights.size
        return listOf(boxHeightIn(height) - upper) + upperRowHeights
    }

    fun mostRowsIn(height: Length): Int {
        if (smallestBox <= Length.Zero) return rows
        return generateSequence(1) { it + 1 }
            .takeWhile { it == 1 || defaultRowHeightIn(height, it) >= smallestBox }
            .last()
    }

    fun withRows(
        rows: Int,
        height: Length,
    ): PictureFrame =
        when {
            rows == this.rows -> this
            rows <= 1 -> copy(upperRowHeights = emptyList())
            else -> copy(upperRowHeights = List(rows - 1) { defaultRowHeightIn(height, rows) })
        }

    fun withSplitMoved(
        split: Int,
        up: Length,
    ): PictureFrame? {
        if (split !in upperRowHeights.indices) return null
        val heights = upperRowHeights.toMutableList()
        heights[split] -= up
        if (split > 0) heights[split - 1] += up
        return copy(upperRowHeights = heights)
    }

    fun withRowsRefitted(
        from: Length,
        to: Length,
        precision: Precision,
    ): PictureFrame {
        val before = rowRoomIn(from)
        val after = rowRoomIn(to)
        if (upperRowHeights.isEmpty() || before == after || minOf(before, after) <= Length.Zero) return this
        return copy(
            upperRowHeights = upperRowHeights.map { Length(it.ticks * after.ticks / before.ticks).roundTo(precision) },
        )
    }

    private fun rowRoomIn(height: Length): Length = boxHeightIn(height) - gap * upperRowHeights.size

    private fun defaultRowHeightIn(
        height: Length,
        rows: Int,
    ): Length = (boxHeightIn(height) - gap * (rows - 1)) / (rows + 1)

    fun boxCountFor(
        width: Length,
        boxWidth: Length,
    ): Int {
        val pitch = (boxWidth + gap).ticks
        if (pitch <= 0) return 1
        val room = (width - sideMargin * 2 + gap).ticks
        return ((room + pitch / 2) / pitch).toInt().coerceAtLeast(1)
    }

    fun mostBoxesIn(width: Length): Int {
        val pitch = (smallestBox + gap).ticks
        if (pitch <= 0) return boxCount
        return ((framesWidthIn(width) + gap).ticks / pitch).toInt().coerceAtLeast(1)
    }

    fun widenedBy(
        distance: Length,
        width: Length,
    ): PictureFrame {
        val box = boxWidthIn(width).ticks
        if (box <= 0) return this
        val steps = ((abs(distance.ticks) + box / 2 - 1) / box).toInt() * distance.ticks.sign
        val count = (boxCount - steps).coerceIn(1, maxOf(boxCount, mostBoxesIn(width)))
        return copy(boxCount = count)
    }

    companion object {
        val DefaultMargin = Length.inches(4)

        val DefaultInnerBoxGap = Length.inches(2)

        val LeastMargin = Length.inches(0, 1, 16)

        val StockMoldingWidths =
            Standard.StockSizes(
                Measurement.MOLDING_WIDTH,
                sizes =
                    listOf(
                        Length.inches(0, 3, 4),
                        Length.inches(1, 1, 4),
                        Length.inches(1, 5, 8),
                        Length.inches(2, 1, 4),
                    ),
                default = Length.inches(1, 1, 4),
            )

        val DefaultMoldingWidth = StockMoldingWidths.default

        private val Standards: List<Standard> = listOf(StockMoldingWidths)

        val TargetBoxWidth = Length.inches(30)

        private const val SMALLEST_BOX_IN_MOLDINGS = 3

        fun forWall(
            wall: Wall,
            region: Region = Region.BELOW_RAIL,
            profile: Profile = Profile.FLAT,
        ): PictureFrame =
            PictureFrame(
                boxCount = countNearest(wall.width, DefaultMargin, DefaultMargin),
                sideMargin = DefaultMargin,
                gap = DefaultMargin,
                topMargin = DefaultMargin,
                bottomMargin = DefaultMargin,
                moldingWidth = DefaultMoldingWidth,
                region = region,
                profile = profile,
            )

        private fun countNearest(
            width: Length,
            sideMargin: Length,
            gap: Length,
        ): Int {
            val pitch = (TargetBoxWidth + gap).ticks
            val room = (width - sideMargin * 2 + gap).ticks
            return ((room + pitch / 2) / pitch).toInt().coerceAtLeast(1)
        }
    }
}

data class WideColumn(
    val index: Int,
    val width: Length,
) {
    init {
        require(index >= 0) { "columns are counted from 0, was $index" }
    }
}

data class FrameOffsets(
    val shift: Length = Length.Zero,
    val left: Length = Length.Zero,
    val right: Length = Length.Zero,
    val opening: Length = Length.Zero,
) {
    val fromLeft: Length get() = left + shift

    val fromRight: Length get() = right - shift

    internal fun besideOpenings(least: Length): FrameOffsets =
        FrameOffsets(left = maxOf(opening + shift, least), right = maxOf(opening - shift, least))

    internal fun keeping(least: Length): FrameOffsets =
        copy(left = maxOf(left, least - shift), right = maxOf(right, least + shift), opening = maxOf(opening, least))
}
