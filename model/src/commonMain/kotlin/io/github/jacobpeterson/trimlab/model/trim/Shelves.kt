package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

data class Shelves(
    val count: Int,
    val left: Length,
    val bottom: Length,
    val width: Length,
    val gap: Length,
    val thickness: Length,
    val depth: Length,
) : TrimSpec {
    init {
        require(count >= 1) { "floating shelves need at least one shelf, was $count" }
    }

    override val kind: TrimKind get() = TrimKind.SHELVES

    override val profile: Profile get() = Profile.FLAT

    override val standards: List<Standard> get() = emptyList()

    val right: Length get() = left + width

    val height: Length get() = thickness * count + gap * (count - 1)

    val top: Length get() = bottom + height

    val undersides: List<Length> get() = List(count) { bottom + (thickness + gap) * it }

    override val measurements: Map<Measurement, Length>
        get() =
            buildMap {
                put(Measurement.SHELF_WIDTH, width)
                if (count > 1) put(Measurement.SHELF_GAP, gap)
                put(Measurement.SHELF_THICKNESS, thickness)
                put(Measurement.SHELF_DEPTH, depth)
                put(Measurement.SHELVES_FROM_LEFT, left)
                put(Measurement.SHELVES_FROM_FLOOR, bottom)
            }

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Shelves? =
        when (measurement) {
            Measurement.SHELF_WIDTH -> copy(width = value)
            Measurement.SHELF_GAP -> copy(gap = value)
            Measurement.SHELF_THICKNESS -> copy(thickness = value)
            Measurement.SHELF_DEPTH -> copy(depth = value)
            Measurement.SHELVES_FROM_LEFT -> copy(left = value)
            Measurement.SHELVES_FROM_FLOOR -> copy(bottom = value)
            else -> null
        }

    fun mostOn(wall: Wall): Int {
        val pitch = (thickness + gap).ticks
        if (pitch <= 0) return count
        return maxOf(1, ((wall.height + gap).ticks / pitch).toInt())
    }

    fun withCount(
        count: Int,
        wall: Wall,
    ): Shelves {
        val restacked = copy(count = count.coerceIn(1, maxOf(this.count, mostOn(wall))))
        return restacked.copy(bottom = minOf(bottom, wall.height - restacked.height).coerceAtLeast(Length.Zero))
    }

    fun withLowestAt(underside: Length): Shelves {
        if (count == 1) return copy(bottom = underside)
        return copy(bottom = underside, gap = (undersides.last() - underside) / (count - 1) - thickness)
    }

    companion object {
        private const val USUAL_COUNT = 2
        private val UsualWidth = Length.inches(36)
        private val UsualBottom = Length.inches(54)
        private val UsualGap = Length.inches(12)
        private val TwoByTenThickness = Length.inches(1, 1, 2)
        private val TwoByTenFace = Length.inches(9, 1, 4)

        fun forWall(wall: Wall): Shelves {
            val width = minOf(UsualWidth, wall.width)
            return Shelves(
                count = 1,
                left = (wall.width - width) / 2,
                bottom = UsualBottom,
                width = width,
                gap = UsualGap,
                thickness = TwoByTenThickness,
                depth = TwoByTenFace,
            ).run { withCount(minOf(USUAL_COUNT, mostOn(wall)), wall) }
        }
    }
}
