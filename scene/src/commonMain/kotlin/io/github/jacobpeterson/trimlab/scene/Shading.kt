package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.model.Rgb

internal fun Rgb.toward(target: Rgb, percent: Int): Rgb {
    fun channel(shift: Int): Int {
        val from = (hex shr shift) and 0xFF
        val to = (target.hex shr shift) and 0xFF
        return from + (to - from) * percent / 100
    }
    return Rgb((channel(16) shl 16) or (channel(8) shl 8) or channel(0))
}

internal val White = Rgb(0xFFFFFF)
internal val Black = Rgb(0x000000)
