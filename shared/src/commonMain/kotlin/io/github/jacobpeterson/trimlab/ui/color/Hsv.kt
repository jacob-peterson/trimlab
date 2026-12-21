package io.github.jacobpeterson.trimlab.ui.color

import io.github.jacobpeterson.trimlab.model.Rgb
import kotlin.math.roundToInt

data class Hsv(
    val hue: Float,
    val saturation: Float,
    val value: Float,
) {
    fun toRgb(): Rgb = Rgb((channel(RED_PHASE) shl 16) or (channel(GREEN_PHASE) shl 8) or channel(BLUE_PHASE))

    private fun channel(phase: Float): Int {
        val position = (phase + hue.mod(FULL_TURN) / SECTOR).mod(SECTORS)
        val fraction = value - value * saturation * minOf(position, PEAK - position, 1f).coerceAtLeast(0f)
        return (fraction * MAX_CHANNEL).roundToInt().coerceIn(0, MAX_CHANNEL)
    }
}

fun Rgb.toHsv(): Hsv {
    val red = (hex shr 16 and MAX_CHANNEL) / MAX_CHANNEL.toFloat()
    val green = (hex shr 8 and MAX_CHANNEL) / MAX_CHANNEL.toFloat()
    val blue = (hex and MAX_CHANNEL) / MAX_CHANNEL.toFloat()
    val max = maxOf(red, green, blue)
    val chroma = max - minOf(red, green, blue)
    val sector =
        when {
            chroma == 0f -> 0f
            max == red -> ((green - blue) / chroma).mod(SECTORS)
            max == green -> (blue - red) / chroma + GREEN_SECTOR
            else -> (red - green) / chroma + BLUE_SECTOR
        }
    return Hsv(sector * SECTOR, if (max == 0f) 0f else chroma / max, max)
}

val Rgb.hexText: String get() = "#" + (hex and RGB_MASK).toString(16).uppercase().padStart(HEX_DIGITS, '0')

fun parseHex(text: String): Rgb? =
    text
        .trim()
        .removePrefix("#")
        .takeIf { it.length == HEX_DIGITS && it.all { char -> char.isDigit() || char.lowercaseChar() in 'a'..'f' } }
        ?.let { Rgb(it.toInt(16)) }

private const val MAX_CHANNEL = 0xFF
private const val RGB_MASK = 0xFFFFFF
private const val FULL_TURN = 360f
private const val SECTOR = 60f
private const val SECTORS = 6f
private const val PEAK = 4f
private const val RED_PHASE = 5f
private const val GREEN_PHASE = 3f
private const val BLUE_PHASE = 1f
private const val GREEN_SECTOR = 2f
private const val BLUE_SECTOR = 4f
private const val HEX_DIGITS = 6
