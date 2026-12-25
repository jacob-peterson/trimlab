package io.github.jacobpeterson.trimlab.layout

import io.github.jacobpeterson.trimlab.model.trim.Shelves

internal fun Shelves.boards(): List<Rect> = undersides.map { Rect(left, it, right, it + thickness) }
