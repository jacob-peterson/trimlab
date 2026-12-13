package io.github.jacobpeterson.trimlab.model

import kotlin.jvm.JvmInline

@JvmInline
value class LayerId(val value: String)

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

data class TrimLayer(val id: LayerId, val spec: TrimSpec, val color: Rgb)
