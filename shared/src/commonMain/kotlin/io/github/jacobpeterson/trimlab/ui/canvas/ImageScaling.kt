package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

internal expect fun ImageBitmap.readyToDraw(): ImageBitmap

internal fun ImageBitmap.scaledTo(longSide: Float): ImageBitmap = resizedTo(sizeScaledTo(longSide))

internal fun ImageBitmap.sizeScaledTo(longSide: Float): IntSize {
    val scale = longSide / maxOf(width, height)
    return IntSize((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
}

internal fun ImageBitmap.resizedTo(size: IntSize): ImageBitmap {
    val copy = ImageBitmap(size.width, size.height)
    Canvas(copy).drawImageRect(
        this,
        dstOffset = IntOffset.Zero,
        dstSize = size,
        paint = Paint().apply { filterQuality = FilterQuality.Medium },
    )
    return copy.readyToDraw()
}
