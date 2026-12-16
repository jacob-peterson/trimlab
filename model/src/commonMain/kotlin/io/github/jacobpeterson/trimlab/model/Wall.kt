package io.github.jacobpeterson.trimlab.model

import io.github.jacobpeterson.tapeline.Length

data class Wall(val width: Length, val height: Length)

val Wall.oneThirdHeight: Length get() = height / 3
