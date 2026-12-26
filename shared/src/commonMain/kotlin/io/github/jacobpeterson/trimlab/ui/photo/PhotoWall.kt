package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.PhotoPoint
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.view.Homography
import io.github.jacobpeterson.trimlab.scene.view.ScreenQuad
import io.github.jacobpeterson.trimlab.scene.view.ScreenRect
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.drawScene
import io.github.jacobpeterson.trimlab.ui.canvas.rememberDrawableScene
import io.github.jacobpeterson.trimlab.ui.canvas.spokenSize
import io.github.jacobpeterson.trimlab.ui.format.rememberFormat
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun PhotoWall(
    scene: Scene,
    units: UnitSystem,
    photo: ImageBitmap,
    corners: PhotoCorners,
    modifier: Modifier = Modifier,
    foreground: ImageBitmap? = null,
    opacity: Float = 1f,
    still: Boolean = true,
    room: RoomPhoto? = rememberRoomPhoto(photo, corners, foreground),
) {
    val description = rememberPhotoDescription(scene, units)
    val drawable = rememberDrawableScene(scene)

    Canvas(modifier.clipToBounds(), contentDescription = description) {
        if (drawable != null && room != null) {
            drawPhotoWall(drawable, room, opacity, soft = still)
        } else {
            drawFilling(photo.fittedIn(size), photo)
        }
    }
}

@Composable
internal fun rememberPhotoDescription(
    scene: Scene,
    units: UnitSystem,
): String {
    val format = rememberFormat(units)
    return remember(scene, format) { "${scene.spokenSize(format)}, in your photo" }
}

internal fun DrawScope.drawPhotoWall(
    scene: Scene,
    room: RoomPhoto,
    opacity: Float = 1f,
    zoom: Float = 1f,
    soft: Boolean = true,
) {
    val photo = room.image
    val light = room.light
    val shown = photo.fittedIn(size)
    drawFilling(shown, photo)
    fadedTo(opacity) {
        val placed = room.corners.on(shown.left, shown.top, shown.width, shown.height)
        softened(if (soft) light.look.softness * shown.width / photo.width else 0f) {
            onWall(scene, placed) { viewport, wall ->
                clipRect(wall.left, wall.top, wall.right, wall.bottom) {
                    drawScene(
                        scene.overPhoto(),
                        viewport,
                        light = light.direction.chosen(scene.photoLight),
                        shrunk =
                            ScaleFactor(
                                zoom * (placed.averageWidth / wall.width).toFloat(),
                                zoom * (placed.averageHeight / wall.height).toFloat(),
                            ),
                    )
                }
            }
        }
        if (light.shade != null) onWall(scene, placed) { _, wall -> drawShade(light.shade, wall) }
        drawFilling(shown, light.look.grain, BlendMode.SrcAtop)
        if (room.foreground != null) drawFilling(shown, room.foreground, BlendMode.DstOut)
    }
}

internal fun DrawScope.drawFilling(
    space: Rect,
    image: ImageBitmap,
    blendMode: BlendMode = BlendMode.SrcOver,
    alpha: Float = 1f,
    colorFilter: ColorFilter? = null,
) = drawImage(
    image,
    dstOffset = IntOffset(space.left.roundToInt(), space.top.roundToInt()),
    dstSize = IntSize(space.width.roundToInt(), space.height.roundToInt()),
    alpha = alpha,
    colorFilter = colorFilter,
    blendMode = blendMode,
)

internal fun ImageBitmap.fittedIn(space: Size): Rect {
    val scale = min(space.width / width, space.height / height)
    val shown = Size(width * scale, height * scale)
    return Rect(Offset((space.width - shown.width) / 2, (space.height - shown.height) / 2), shown)
}

private fun DrawScope.onWall(
    scene: Scene,
    corners: ScreenQuad,
    draw: DrawScope.(Viewport, ScreenRect) -> Unit,
) {
    val viewport = Viewport.fitting(scene.bounds, size.width, size.height) ?: return
    val wall = viewport.toScreen(scene.bounds)
    val warp = Homography.between(wall, corners) ?: return
    withTransform({ transform(warp.toMatrix()) }) { draw(viewport, wall) }
}

private fun DrawScope.drawShade(
    shade: ImageBitmap,
    wall: ScreenRect,
) = drawImage(
    shade,
    dstOffset = IntOffset(floor(wall.left).toInt() - SHADE_MARGIN, floor(wall.top).toInt() - SHADE_MARGIN),
    dstSize = IntSize(ceil(wall.width).toInt() + 2 * SHADE_MARGIN, ceil(wall.height).toInt() + 2 * SHADE_MARGIN),
    filterQuality = FilterQuality.Low,
    blendMode = BlendMode.Modulate,
)

private fun DrawScope.softened(
    radius: Float,
    draw: DrawScope.() -> Unit,
) {
    if (radius < LEAST_SOFTNESS) return draw()
    for (nudge in SoftNudges) {
        fadedTo(1f / SoftNudges.size, BlendMode.Plus) {
            translate(nudge.x * radius, nudge.y * radius) { draw() }
        }
    }
}

private fun DrawScope.fadedTo(
    opacity: Float,
    blend: BlendMode = BlendMode.SrcOver,
    draw: DrawScope.() -> Unit,
) {
    val canvas = drawContext.canvas
    val paint =
        Paint().apply {
            alpha = opacity
            blendMode = blend
        }
    canvas.saveLayer(size.toRect(), paint)
    draw()
    canvas.restore()
}

internal fun Homography.toMatrix(): Matrix =
    Matrix().also {
        it[0, 0] = this[0, 0].toFloat()
        it[1, 0] = this[0, 1].toFloat()
        it[3, 0] = this[0, 2].toFloat()
        it[0, 1] = this[1, 0].toFloat()
        it[1, 1] = this[1, 1].toFloat()
        it[3, 1] = this[1, 2].toFloat()
        it[0, 3] = this[2, 0].toFloat()
        it[1, 3] = this[2, 1].toFloat()
        it[3, 3] = this[2, 2].toFloat()
    }

@Preview(widthDp = 400, heightDp = 300)
@Composable
private fun PhotoWallPreview() =
    TrimLabPreview {
        PhotoWall(
            SampleDesigns.state(SampleDesigns.pictureFrameWall).scene,
            UnitSystem.IMPERIAL,
            grayPhoto(),
            PhotoCorners(
                PhotoPoint(0.1, 0.07),
                PhotoPoint(0.9, 0.22),
                PhotoPoint(0.9, 0.78),
                PhotoPoint(0.1, 0.93),
            ),
            Modifier.fillMaxSize(),
        )
    }

@Composable
internal fun grayPhoto(
    width: Int = PREVIEW_WIDTH,
    height: Int = PREVIEW_HEIGHT,
): ImageBitmap =
    remember(width, height) {
        ImageBitmap(width, height).also {
            val gray = Paint().apply { color = Color.Gray }
            Canvas(it).drawRect(0f, 0f, width.toFloat(), height.toFloat(), gray)
        }
    }

@Composable
internal fun rememberGrayRoom(): DecodedPhoto {
    val photo = grayPhoto()
    return remember(photo) { DecodedPhoto(photo, StartingCorners, foreground = null) }
}

private const val SHADE_MARGIN = 8
private const val LEAST_SOFTNESS = 0.3f
private val SoftNudges = listOf(Offset(-0.4f, -0.9f), Offset(0.9f, -0.4f), Offset(0.4f, 0.9f), Offset(-0.9f, 0.4f))
private const val PREVIEW_WIDTH = 800
private const val PREVIEW_HEIGHT = 600
