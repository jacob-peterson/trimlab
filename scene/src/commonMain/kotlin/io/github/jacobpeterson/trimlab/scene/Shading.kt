package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.model.Rgb
import kotlin.math.roundToInt

internal fun Rgb.toward(
    target: Rgb,
    percent: Int,
): Rgb {
    fun channel(shift: Int): Int {
        val from = (hex shr shift) and 0xFF
        val to = (target.hex shr shift) and 0xFF
        return from + (to - from) * percent / 100
    }
    return Rgb((channel(16) shl 16) or (channel(8) shl 8) or channel(0))
}

internal fun Rgb.between(
    to: Rgb,
    t: Float,
): Rgb {
    fun channel(shift: Int): Int {
        val from = (hex shr shift) and 0xFF
        val target = (to.hex shr shift) and 0xFF
        return from + ((target - from) * t).roundToInt()
    }
    return Rgb((channel(16) shl 16) or (channel(8) shl 8) or channel(0))
}

internal fun Rgb.brightened(percent: Int): Rgb {
    fun channel(shift: Int): Int {
        val value = (hex shr shift) and 0xFF
        return (value + value * percent / 100).coerceAtMost(0xFF)
    }
    return Rgb((channel(16) shl 16) or (channel(8) shl 8) or channel(0))
}

internal val Rgb.brightness: Double get() = listOf(16, 8, 0).map { (hex shr it) and 0xFF }.average() / 0xFF

internal val White = Rgb(0xFFFFFF)
internal val Black = Rgb(0x000000)
