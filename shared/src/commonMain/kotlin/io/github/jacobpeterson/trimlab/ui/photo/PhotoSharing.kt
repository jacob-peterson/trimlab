package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.ui.canvas.WallPadding
import io.github.jacobpeterson.trimlab.ui.canvas.drawScene
import io.github.jacobpeterson.trimlab.ui.canvas.wallViewport
import kotlin.math.roundToInt

@Composable
internal expect fun rememberPhotoSharing(): (jpeg: ByteArray) -> Unit

internal expect fun ImageBitmap.toJpeg(): ByteArray

internal expect fun ImageBitmap.toPng(): ByteArray

internal fun photoWithTrim(
    scene: Scene,
    photo: ImageBitmap,
    corners: PhotoCorners,
    foreground: ImageBitmap? = null,
): ImageBitmap {
    val picture = ImageBitmap(photo.width, photo.height)
    val density = Density(maxOf(photo.width, photo.height) / SCREEN_LONG_SIDE)
    val size = Size(photo.width.toFloat(), photo.height.toFloat())
    val shade = photo.thumbnail().shadeWithin(corners, foreground?.thumbnail())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(picture), size) {
        drawPhotoWall(scene, photo, corners, shade, foreground)
    }
    return picture
}

internal fun wallPicture(scene: Scene): ImageBitmap {
    val density = Density(DRAWN_LONG_SIDE / SCREEN_LONG_SIDE)
    val margins = with(density) { WallPadding.toPx() } * 2
    val wall = scene.bounds
    val scale = (DRAWN_LONG_SIDE - margins) / maxOf(wall.width, wall.height).ticks
    val size = Size(wall.width.ticks * scale + margins, wall.height.ticks * scale + margins)
    val picture = ImageBitmap(size.width.roundToInt(), size.height.roundToInt())
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(picture), size) {
        drawRect(Color.White)
        wallViewport(wall, size.width, size.height)?.let { drawScene(scene, it) }
    }
    return picture
}

internal const val SHARED_PHOTO = "trimlab-wall.jpg"
internal const val SHARED_QUALITY = 95
private const val SCREEN_LONG_SIDE = 800f
private const val DRAWN_LONG_SIDE = 2400f
