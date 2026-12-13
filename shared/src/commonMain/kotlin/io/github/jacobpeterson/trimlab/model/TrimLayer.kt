package io.github.jacobpeterson.trimlab.model

import kotlin.jvm.JvmInline

/** Names a [TrimLayer] within one [WallDesign]. */
@JvmInline
value class LayerId(val value: String)

/** An opaque colour, with each channel from 0 to 255. */
data class Rgb(val red: Int, val green: Int, val blue: Int) {
    init {
        require(red in CHANNEL && green in CHANNEL && blue in CHANNEL) {
            "colour channels must be 0..255, was ($red, $green, $blue)"
        }
    }

    private companion object {
        val CHANNEL = 0..255
    }
}

/** One piece of trim on the wall: what it is ([spec]) and how it is painted ([color]). */
data class TrimLayer(val id: LayerId, val spec: TrimSpec, val color: Rgb)
