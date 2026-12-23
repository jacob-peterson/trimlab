package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.scene.Scene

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

internal const val SHARED_PHOTO = "trimlab-wall.jpg"
internal const val SHARED_QUALITY = 95
private const val SCREEN_LONG_SIDE = 800f
