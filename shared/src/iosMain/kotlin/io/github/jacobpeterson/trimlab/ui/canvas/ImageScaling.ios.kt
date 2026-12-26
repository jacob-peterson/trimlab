package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap

internal actual fun ImageBitmap.readyToDraw(): ImageBitmap = also { asSkiaBitmap().setImmutable() }
