package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.ui.graphics.ImageBitmap

internal actual fun ImageBitmap.readyToDraw(): ImageBitmap = also { prepareToDraw() }
