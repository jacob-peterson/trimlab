package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.ui.canvas.WallPadding
import io.github.jacobpeterson.trimlab.ui.canvas.drawScene
import io.github.jacobpeterson.trimlab.ui.canvas.loadTextures
import io.github.jacobpeterson.trimlab.ui.canvas.readyToDraw
import io.github.jacobpeterson.trimlab.ui.canvas.wallViewport
import kotlin.math.roundToInt

@Composable
internal expect fun rememberPhotoSharing(): suspend (jpeg: ByteArray) -> Unit

internal expect fun ImageBitmap.toJpeg(): ByteArray

internal expect fun ImageBitmap.toPng(): ByteArray

internal fun photoWithTrim(
    scene: Scene,
    photo: ImageBitmap,
    corners: PhotoCorners,
    foreground: ImageBitmap? = null,
): ImageBitmap {
    val room = RoomPhoto(photo, corners, foreground, photo.roomLight(corners, foreground))
    val density = Density(maxOf(photo.width, photo.height) / SCREEN_LONG_SIDE)
    return scene.onPhoto(room, IntSize(photo.width, photo.height), density)
}

internal fun Scene.onPhoto(
    room: RoomPhoto,
    size: IntSize,
    density: Density,
): ImageBitmap {
    loadTextures()
    return pictureOf(size, density) { drawPhotoWall(this@onPhoto, room) }
}

internal fun wallPicture(scene: Scene): ImageBitmap {
    scene.loadTextures()
    val density = Density(DRAWN_LONG_SIDE / SCREEN_LONG_SIDE)
    val margins = with(density) { WallPadding.toPx() } * 2
    val wall = scene.bounds
    val scale = (DRAWN_LONG_SIDE - margins) / maxOf(wall.width, wall.height).ticks
    val size = Size(wall.width.ticks * scale + margins, wall.height.ticks * scale + margins)
    return pictureOf(IntSize(size.width.roundToInt(), size.height.roundToInt()), density) {
        drawRect(Color.White)
        wallViewport(wall, this.size.width, this.size.height)?.let { drawScene(scene, it) }
    }
}

private fun pictureOf(
    size: IntSize,
    density: Density,
    draw: DrawScope.() -> Unit,
): ImageBitmap {
    val picture = ImageBitmap(size.width, size.height)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(picture), size.toSize(), draw)
    return picture.readyToDraw()
}

internal const val SHARED_PHOTO = "trimlab-wall.jpg"
internal const val SHARED_QUALITY = 95
private const val SCREEN_LONG_SIDE = 800f
private const val DRAWN_LONG_SIDE = 2400f
