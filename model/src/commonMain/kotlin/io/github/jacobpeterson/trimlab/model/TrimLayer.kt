package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import kotlin.jvm.JvmInline

@JvmInline
value class LayerId(
    val value: String,
)

data class TrimLayer(
    val id: LayerId,
    val spec: TrimSpec,
    val color: Rgb,
    val sheen: Sheen = Sheen.SEMI_GLOSS,
    val overPhoto: Boolean = true,
) {
    companion object {
        val DefaultColor = Rgb(0xFAF8F4)
    }
}
