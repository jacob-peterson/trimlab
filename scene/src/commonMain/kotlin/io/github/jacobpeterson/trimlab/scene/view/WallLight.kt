package io.github.jacobpeterson.trimlab.scene.view

import io.github.jacobpeterson.trimlab.scene.LightDirection
import kotlin.math.abs
import kotlin.math.ln

data class LightColor(
    val red: Float,
    val green: Float,
    val blue: Float,
) {
    val brightness: Float get() = RED_SHARE * red + GREEN_SHARE * green + BLUE_SHARE * blue

    private companion object {
        const val RED_SHARE = 0.299f
        const val GREEN_SHARE = 0.587f
        const val BLUE_SHARE = 0.114f
    }
}

class WallLight private constructor(
    private val levels: LightGrid,
    private val red: LightGrid,
    private val green: LightGrid,
    private val blue: LightGrid,
) {
    val columns: Int get() = levels.columns
    val rows: Int get() = levels.rows

    fun at(
        column: Int,
        row: Int,
    ): Float = levels.at(column, row)

    fun colorAt(
        column: Int,
        row: Int,
    ): LightColor {
        val level = at(column, row)
        return LightColor(
            (level * red.at(column, row)).coerceAtMost(1f),
            (level * green.at(column, row)).coerceAtMost(1f),
            (level * blue.at(column, row)).coerceAtMost(1f),
        )
    }

    val direction: LightDirection
        get() {
            fun brightnessOf(side: IntRange) =
                side.flatMap { column -> (0 until rows).map { at(column, it) } }.average()

            val third = columns / 3
            val lean = LEAN_GAIN * ln(brightnessOf(columns - third until columns) / brightnessOf(0 until third))
            val clear =
                if (abs(lean) >= LEAST_LEAN) {
                    lean
                } else if (lean > EVEN) {
                    LEAST_LEAN
                } else {
                    -LEAST_LEAN
                }
            return LightDirection.leaning(clear)
        }

    companion object {
        private const val PALE_WALL_IN_FULL_LIGHT = 0.8f
        private const val TOO_DARK_FOR_COLOR = 0.1f
        private const val CEILING_CAST_KEPT = 0.5f
        private const val WALL_CAST_KEPT = 0.3f
        private const val LEAN_GAIN = 4.0
        private const val LEAST_LEAN = 0.4
        private const val EVEN = 0.01
        private val Overall = 0.55f..1f
        private val AcrossTheWall = 0.6f..1.25f
        private val CeilingCast = 0.88f..1.1f
        private val WallCast = 0.94f..1.06f
        private val CastAcrossTheWall = 0.96f..1.04f

        fun on(
            corners: ScreenQuad,
            ceiling: LightColor? = null,
            colorAt: (ScreenPoint) -> LightColor?,
        ): WallLight? {
            val brightness = LightGrid.on(corners) { colorAt(it)?.brightness } ?: return null
            val usual = brightness.usual.coerceAtLeast(1f / 0xFF)
            val overall = (usual / PALE_WALL_IN_FULL_LIGHT).coerceIn(Overall)

            fun castOf(channel: (LightColor) -> Float): LightGrid? {
                val cast =
                    LightGrid.on(corners) { point ->
                        colorAt(point)?.let {
                            if (it.brightness < TOO_DARK_FOR_COLOR) 1f else channel(it) / it.brightness
                        }
                    } ?: return null
                val usualCast = cast.usual.coerceAtLeast(1f / 0xFF)
                val overallCast =
                    if (ceiling != null && ceiling.brightness >= TOO_DARK_FOR_COLOR) {
                        (1 + (channel(ceiling) / ceiling.brightness - 1) * CEILING_CAST_KEPT).coerceIn(CeilingCast)
                    } else {
                        (1 + (usualCast - 1) * WALL_CAST_KEPT).coerceIn(WallCast)
                    }
                return cast
                    .map { overallCast * (it / usualCast).coerceIn(CastAcrossTheWall) }
                    .smoothed()
                    .smoothed()
            }

            return WallLight(
                brightness.map { (overall * (it / usual).coerceIn(AcrossTheWall)).coerceAtMost(1f) }.smoothed(),
                castOf(LightColor::red) ?: return null,
                castOf(LightColor::green) ?: return null,
                castOf(LightColor::blue) ?: return null,
            )
        }
    }
}

fun ceilingAbove(
    corners: ScreenQuad,
    colorAt: (ScreenPoint) -> LightColor?,
): LightColor? {
    val warp = Homography.between(ScreenRect(0f, 0f, 1f, 1f), corners) ?: return null
    val seen =
        CeilingRows
            .flatMap { up -> List(CEILING_SAMPLES) { ScreenPoint((it + 0.5f) / CEILING_SAMPLES, -up) } }
            .mapNotNull { colorAt(warp.map(it)) }
            .sortedBy { it.brightness }
    val usual = seen.takeIf { it.size >= CEILING_SAMPLES }?.get(seen.size / 2) ?: return null
    val strongest = maxOf(usual.red, usual.green, usual.blue)
    val weakest = minOf(usual.red, usual.green, usual.blue)
    return usual.takeIf { strongest - weakest <= MOST_CEILING_COLOR * strongest }
}

private val CeilingRows = listOf(0.04f, 0.07f, 0.1f)
private const val CEILING_SAMPLES = 24
private const val MOST_CEILING_COLOR = 0.4f
