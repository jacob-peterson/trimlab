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
    val finish: Finish,
    val overPhoto: Boolean = true,
) {
    constructor(
        id: LayerId,
        spec: TrimSpec,
        color: Rgb,
        sheen: Sheen = Sheen.SEMI_GLOSS,
        overPhoto: Boolean = true,
    ) : this(id, spec, Finish.Painted(color, sheen), overPhoto)

    val color: Rgb get() = finish.color
    val sheen: Sheen get() = finish.sheen

    companion object {
        val DefaultColor = Rgb(0xFAF8F4)
    }
}

fun WallDesign.freshLayerId(spec: TrimSpec): LayerId {
    val base = spec.kind.slug
    val taken = layers.mapTo(mutableSetOf()) { it.id.value }
    val name =
        generateSequence(1) { it + 1 }
            .map { n -> if (n == 1) base else "$base-$n" }
            .first { it !in taken }
    return LayerId(name)
}
