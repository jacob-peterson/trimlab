package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.scene.view.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.view.WallLight

internal fun ImageBitmap.thumbnail(): PixelMap = scaledTo(THUMBNAIL_SIDE).toPixelMap()

internal fun ImageBitmap.scaledTo(longSide: Float): ImageBitmap {
    val scale = longSide / maxOf(width, height)
    val small = IntSize((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
    val copy = ImageBitmap(small.width, small.height)
    Canvas(copy).drawImageRect(
        this,
        dstOffset = IntOffset.Zero,
        dstSize = small,
        paint = Paint().apply { filterQuality = FilterQuality.Medium },
    )
    return copy
}

internal fun PixelMap.shadeWithin(
    corners: PhotoCorners,
    foreground: PixelMap? = null,
): ImageBitmap? =
    WallLight
        .on(corners.on(left = 0f, top = 0f, width = 1f, height = 1f)) { point ->
            at(point).brightness.takeUnless { foreground != null && foreground.at(point).alpha > HALF }
        }?.toShade()

private fun PixelMap.at(point: ScreenPoint): Color =
    this[(point.x * width).toInt().coerceIn(0, width - 1), (point.y * height).toInt().coerceIn(0, height - 1)]

private val Color.brightness: Float get() = RED_SHARE * red + GREEN_SHARE * green + BLUE_SHARE * blue

private fun WallLight.toShade(): ImageBitmap {
    val shade = ImageBitmap(columns, rows)
    val canvas = Canvas(shade)
    for (row in 0 until rows) {
        for (column in 0 until columns) {
            val dark = Paint().apply { color = Color.Black.copy(alpha = 1 - at(column, row)) }
            canvas.drawRect(column.toFloat(), row.toFloat(), column + 1f, row + 1f, dark)
        }
    }
    return shade
}

private const val HALF = 0.5f
private const val THUMBNAIL_SIDE = 256f
private const val RED_SHARE = 0.299f
private const val GREEN_SHARE = 0.587f
private const val BLUE_SHARE = 0.114f
