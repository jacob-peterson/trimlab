package io.github.jacobpeterson.trimlab.model

import kotlin.jvm.JvmInline

@JvmInline
value class LayerId(val value: String)

@JvmInline
value class Rgb(val hex: Int)

data class TrimLayer(val id: LayerId, val spec: TrimSpec, val color: Rgb)
