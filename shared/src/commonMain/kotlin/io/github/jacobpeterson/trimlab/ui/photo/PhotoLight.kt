package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.IntSize
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.scene.LightDirection
import io.github.jacobpeterson.trimlab.scene.view.LightColor
import io.github.jacobpeterson.trimlab.scene.view.PhotoPixels
import io.github.jacobpeterson.trimlab.scene.view.ScreenPoint
import io.github.jacobpeterson.trimlab.scene.view.WallLight
import io.github.jacobpeterson.trimlab.scene.view.ceilingAbove
import io.github.jacobpeterson.trimlab.scene.view.edgeWidth
import io.github.jacobpeterson.trimlab.scene.view.grainOf
import io.github.jacobpeterson.trimlab.ui.canvas.LocalPictureDispatcher
import io.github.jacobpeterson.trimlab.ui.canvas.readyToDraw
import io.github.jacobpeterson.trimlab.ui.canvas.resizedTo
import io.github.jacobpeterson.trimlab.ui.canvas.scaledTo
import kotlinx.coroutines.withContext

internal class PhotoLook(
    val grain: ImageBitmap,
    val softness: Float,
)

internal class RoomLight(
    val shade: ImageBitmap?,
    val direction: LightDirection,
    val look: PhotoLook,
)

internal class PhotoReading(
    photo: ImageBitmap,
) {
    private val pixels = photo.thumbnail()
    private val look = photo.look()

    fun lightOn(
        corners: PhotoCorners,
        foreground: ImageBitmap?,
    ): RoomLight = roomLight(pixels, look, corners, foreground?.thumbnail())
}

@Composable
internal fun rememberRoomLight(
    photo: ImageBitmap,
    corners: PhotoCorners,
    foreground: ImageBitmap?,
): RoomLight? {
    val dispatcher = LocalPictureDispatcher.current
    val wall by rememberUpdatedState(corners to foreground)
    var light by remember(photo) { mutableStateOf<RoomLight?>(null) }
    LaunchedEffect(photo, dispatcher) {
        val reading = withContext(dispatcher) { PhotoReading(photo) }
        snapshotFlow { wall }.collect { (corners, foreground) ->
            light = withContext(dispatcher) { reading.lightOn(corners, foreground) }
        }
    }
    return light
}

internal fun ImageBitmap.roomLight(
    corners: PhotoCorners,
    foreground: ImageBitmap?,
): RoomLight = PhotoReading(this).lightOn(corners, foreground)

private fun roomLight(
    photo: PixelMap,
    look: PhotoLook,
    corners: PhotoCorners,
    foreground: PixelMap?,
): RoomLight {
    val wall = corners.on(left = 0f, top = 0f, width = 1f, height = 1f)
    val ceiling =
        ceilingAbove(wall) { point -> photo.at(point).toLight().takeIf { point.x in 0f..1f && point.y in 0f..1f } }
    val light =
        WallLight.on(wall, ceiling) { point ->
            photo.at(point).toLight().takeUnless { foreground != null && foreground.at(point).alpha > HALF }
        }
    return RoomLight(light?.toShade(), light?.direction ?: LightDirection.Above, look)
}

private fun Color.toLight() = LightColor(red, green, blue)

private fun ImageBitmap.look(): PhotoLook {
    val copy = if (maxOf(width, height) > GRAIN_SIDE) scaledTo(GRAIN_SIDE) else this
    val size = IntSize(copy.width, copy.height)
    val evened = copy.resizedTo(copy.sizeOverPatches()).resizedTo(size)
    return PhotoLook(coverImage(grainOf(copy.toPixels(), evened.toPixels())).readyToDraw(), softness())
}

private fun ImageBitmap.sizeOverPatches() = IntSize((width / PATCH).coerceAtLeast(1), (height / PATCH).coerceAtLeast(1))

private fun ImageBitmap.softness(): Float {
    val rows =
        List(minOf(EDGE_ROWS, height)) { index ->
            val row = IntArray(width)
            readPixels(row, startY = index * height / minOf(EDGE_ROWS, height), height = 1)
            FloatArray(width) { x -> Color(row[x]).toLight().brightness }
        }
    return ((edgeWidth(rows) - SHARP_EDGE) / 2).coerceIn(0f, MOST_SOFTNESS)
}

internal fun ImageBitmap.toPixels() = PhotoPixels(width, height, IntArray(width * height).also { readPixels(it) })

internal fun ImageBitmap.thumbnail(): PixelMap = scaledTo(THUMBNAIL_SIDE).toPixelMap()

private fun PixelMap.at(point: ScreenPoint): Color =
    this[(point.x * width).toInt().coerceIn(0, width - 1), (point.y * height).toInt().coerceIn(0, height - 1)]

private fun WallLight.toShade(): ImageBitmap {
    val shade = ImageBitmap(columns, rows)
    val canvas = Canvas(shade)
    for (row in 0 until rows) {
        for (column in 0 until columns) {
            val light = colorAt(column, row)
            val paint = Paint().apply { color = Color(light.red, light.green, light.blue) }
            canvas.drawRect(column.toFloat(), row.toFloat(), column + 1f, row + 1f, paint)
        }
    }
    return shade.readyToDraw()
}

private const val HALF = 0.5f
private const val THUMBNAIL_SIDE = 256f
private const val GRAIN_SIDE = 1024f
private const val PATCH = 16
private const val EDGE_ROWS = 48
private const val SHARP_EDGE = 1.5f
private const val MOST_SOFTNESS = 3f
