package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Wall

enum class VaseStyle(
    internal val usualHeight: Length,
    internal val slimness: Double,
) {
    ROUND(Length.inches(9), slimness = 0.98),
    URN(Length.inches(12), slimness = 0.7),
    BOTTLE(Length.inches(13), slimness = 0.52),
    CYLINDER(Length.inches(11), slimness = 0.46),
}

enum class VaseStems(
    internal val rise: Double,
    internal val spread: Double,
) {
    NONE(rise = 0.0, spread = 0.0),
    BRANCHES(rise = 1.9, spread = 1.9),
    OLIVE(rise = 1.15, spread = 1.5),
    PAMPAS(rise = 1.6, spread = 1.35),
}

data class Vase(
    val style: VaseStyle,
    val stems: VaseStems,
    override val left: Length,
    override val bottom: Length,
    val vaseHeight: Length,
) : FurnishingSpec {
    override val kind: TrimKind get() = TrimKind.VASE

    override val standards: List<Standard> get() = emptyList()

    val vaseWidth: Length get() = vaseHeight.scaledBy(style.slimness)

    val vaseTop: Length get() = bottom + vaseHeight

    override val width: Length get() = maxOf(vaseWidth, vaseHeight.scaledBy(stems.spread))

    override val height: Length get() = vaseHeight + vaseHeight.scaledBy(stems.rise)

    override val leastWidth: Length get() = copy(vaseHeight = LeastHeight).width

    override val standsOnFloor: Boolean get() = false

    override val sizeMeasurement: Measurement get() = Measurement.FURNISHING_HEIGHT

    override val measurements: Map<Measurement, Length>
        get() =
            mapOf(
                Measurement.FURNISHING_HEIGHT to vaseHeight,
                Measurement.FURNISHING_FROM_LEFT to left,
                Measurement.FURNISHING_FROM_FLOOR to bottom,
            )

    override fun withMeasurement(
        measurement: Measurement,
        value: Length,
    ): Vase? =
        when (measurement) {
            Measurement.FURNISHING_HEIGHT -> copy(vaseHeight = value).centredOn(centre)
            Measurement.FURNISHING_FROM_LEFT -> copy(left = value)
            Measurement.FURNISHING_FROM_FLOOR -> copy(bottom = value)
            else -> null
        }

    fun withStyle(style: VaseStyle): Vase =
        copy(style = style, vaseHeight = style.usualHeight.scaledBy(vaseHeight.ratioTo(this.style.usualHeight)))

    override fun movedTo(
        left: Length,
        bottom: Length,
    ): Vase = copy(left = left, bottom = bottom)

    override fun widenedTo(width: Length): Vase =
        copy(vaseHeight = vaseHeight.scaledBy(maxOf(width, leastWidth).ratioTo(this.width))).centredOn(centre)

    override fun mostWidth(headroom: Length): Length =
        copy(vaseHeight = vaseHeight.scaledBy(headroom.ratioTo(height))).width

    internal fun centredOn(place: Length): Vase = copy(left = place - width / 2)

    internal fun under(headroom: Length): Vase =
        copy(vaseHeight = vaseHeight.scaledBy(minOf(1.0, headroom.ratioTo(height))))

    companion object {
        val LeastHeight = Length.inches(4)

        fun of(
            style: VaseStyle,
            stems: VaseStems = VaseStems.NONE,
        ): Vase = Vase(style, stems, left = Length.Zero, bottom = Length.Zero, vaseHeight = style.usualHeight)

        fun forWall(wall: Wall): Vase =
            of(VaseStyle.URN, VaseStems.BRANCHES).under(wall.height).centredOn(wall.width / 2)
    }
}
