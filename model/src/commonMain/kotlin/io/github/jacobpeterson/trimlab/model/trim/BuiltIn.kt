package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall
import kotlin.math.roundToInt

enum class BuiltInStyle {
    SHELVES_OVER_CABINETS,
    CABINETS,
    BOOKCASE,
}

enum class ShelfContents {
    EMPTY,
    BOOKS,
    STYLED,
}

data class BuiltIn(
    val style: BuiltInStyle,
    val left: Length,
    val width: Length,
    val height: Length,
    val cabinetHeight: Length,
    val bays: Int,
    val shelves: Int,
    val cabinetDepth: Length,
    val shelfDepth: Length,
    val contents: ShelfContents = ShelfContents.EMPTY,
) : TrimSpec {
    init {
        require(bays >= 1) { "a built-in needs at least one bay, was $bays" }
        require(shelves >= 0) { "a built-in cannot have $shelves shelves" }
    }

    override val kind: TrimKind get() = TrimKind.BUILT_IN

    override val profile: Profile get() = Profile.FLAT

    override val standards: List<Standard> get() = emptyList()

    val hasCabinets: Boolean get() = style != BuiltInStyle.BOOKCASE

    val hasShelves: Boolean get() = style != BuiltInStyle.CABINETS

    val right: Length get() = left + width

    val top: Length get() = if (hasShelves) height else cabinetHeight

    val shelvesBottom: Length get() = if (hasCabinets) cabinetHeight else Length.Zero

    val lowestTop: Length get() = shelvesBottom + LeastHeight

    val mostBays: Int get() = maxOf(bays, (width.ticks / NarrowestBay.ticks).toInt(), 1)

    val mostShelves: Int get() = maxOf(shelves, shelvesAt(TightestShelves), 1)

    override val measurements: Map<Measurement, Length>
        get() =
            buildMap {
                put(Measurement.BUILT_IN_WIDTH, width)
                if (hasShelves) put(Measurement.BUILT_IN_HEIGHT, height)
                if (hasCabinets) {
                    put(Measurement.CABINET_HEIGHT, cabinetHeight)
                    put(Measurement.CABINET_DEPTH, cabinetDepth)
                }
                if (hasShelves) put(Measurement.SHELF_DEPTH, shelfDepth)
                put(Measurement.BUILT_IN_FROM_LEFT, left)
            }

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): BuiltIn? =
        when (measurement) {
            Measurement.BUILT_IN_WIDTH -> withWidth(value)
            Measurement.BUILT_IN_HEIGHT -> copy(height = value)
            Measurement.CABINET_HEIGHT -> copy(cabinetHeight = value)
            Measurement.CABINET_DEPTH -> copy(cabinetDepth = value)
            Measurement.SHELF_DEPTH -> copy(shelfDepth = value)
            Measurement.BUILT_IN_FROM_LEFT -> copy(left = value)
            else -> null
        }

    fun withWidth(width: Length): BuiltIn {
        if (this.width <= Length.Zero) return copy(width = width)
        val sameSizedBays = (bays * width.ticks.toDouble() / this.width.ticks).roundToInt()
        return copy(width = width, bays = maxOf(1, sameSizedBays))
    }

    internal fun filling(width: Length): BuiltIn =
        copy(width = width, bays = maxOf(1, ((width.ticks + WidestBay.ticks - 1) / WidestBay.ticks).toInt()))

    fun withBays(bays: Int): BuiltIn = copy(bays = bays.coerceIn(1, mostBays))

    fun withShelves(shelves: Int): BuiltIn = copy(shelves = shelves.coerceIn(1, mostShelves))

    fun withStyle(style: BuiltInStyle): BuiltIn = copy(style = style).run { copy(shelves = usualShelves) }

    fun under(ceiling: Length): BuiltIn =
        copy(height = minOf(height, ceiling), cabinetHeight = minOf(cabinetHeight, ceiling))

    private val usualShelves: Int get() = maxOf(1, shelvesAt(UsualSpacing))

    private fun shelvesAt(spacing: Length): Int = ((height - shelvesBottom).ticks / spacing.ticks).toInt() - 1

    companion object {
        val LeastHeight = Length.inches(12)
        val LeastWidth = Length.inches(12)
        private val UsualWidth = Length.inches(72)
        private val WidestBay = Length.inches(36)
        private val NarrowestBay = Length.inches(12)
        private val UsualCabinetHeight = Length.inches(32)
        private val UsualCabinetDepth = Length.inches(16)
        private val UsualShelfDepth = Length.inches(11, 1, 4)
        private val UsualSpacing = Length.inches(13)
        private val TightestShelves = Length.inches(7)

        fun forWall(wall: Wall): BuiltIn {
            val width = minOf(UsualWidth, wall.width)
            return BuiltIn(
                style = BuiltInStyle.SHELVES_OVER_CABINETS,
                left = (wall.width - width) / 2,
                width = width,
                height = wall.height,
                cabinetHeight = minOf(UsualCabinetHeight, wall.height / 2),
                bays = 1,
                shelves = 1,
                cabinetDepth = UsualCabinetDepth,
                shelfDepth = UsualShelfDepth,
            ).filling(width).run { copy(shelves = usualShelves) }
        }
    }
}
