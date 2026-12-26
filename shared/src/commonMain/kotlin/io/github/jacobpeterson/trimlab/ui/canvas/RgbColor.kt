package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.ui.graphics.Color
import io.github.jacobpeterson.trimlab.model.Rgb

fun Rgb.toColor(): Color = Color(OPAQUE or (hex and RGB_MASK))

private const val OPAQUE = 0xFF000000.toInt()
private const val RGB_MASK = 0xFFFFFF
