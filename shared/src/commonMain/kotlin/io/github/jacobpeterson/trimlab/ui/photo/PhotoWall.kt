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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.jacobpeterson.tapeline.MeasurementFormat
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
import io.github.jacobpeterson.trimlab.ui.canvas.spokenSize
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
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
    shade: ImageBitmap? = rememberShade(photo, corners, foreground),
) {
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    val description = remember(scene, format) { "${scene.spokenSize(format)}, in your photo" }

    Canvas(modifier.clipToBounds(), contentDescription = description) {
        drawPhotoWall(scene, photo, corners, shade, foreground, opacity)
    }
}

@Composable
internal fun rememberShade(
    photo: ImageBitmap,
    corners: PhotoCorners,
    foreground: ImageBitmap?,
): ImageBitmap? {
    val pixels = remember(photo) { photo.thumbnail() }
    return remember(pixels, corners, foreground) { pixels.shadeWithin(corners, foreground?.thumbnail()) }
}

internal fun DrawScope.drawPhotoWall(
    scene: Scene,
    photo: ImageBitmap,
    corners: PhotoCorners,
    shade: ImageBitmap?,
    foreground: ImageBitmap? = null,
    opacity: Float = 1f,
) {
    val shown = photo.fittedIn(size)
    drawFilling(shown, photo)
    fadedTo(opacity) {
        drawWarped(scene, corners.on(shown.left, shown.top, shown.width, shown.height), shade)
        if (foreground != null) drawFilling(shown, foreground, BlendMode.DstOut)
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

private fun DrawScope.drawWarped(
    scene: Scene,
    corners: ScreenQuad,
    shade: ImageBitmap?,
) {
    val viewport = Viewport.fitting(scene.bounds, size.width, size.height) ?: return
    val wall = viewport.toScreen(scene.bounds)
    val warp = Homography.between(wall, corners) ?: return
    withTransform({ transform(warp.toMatrix()) }) {
        clipRect(wall.left, wall.top, wall.right, wall.bottom) {
            drawScene(scene.overPhoto(), viewport)
            if (shade != null) drawShade(shade, wall)
        }
    }
}

private fun DrawScope.drawShade(
    shade: ImageBitmap,
    wall: ScreenRect,
) = drawImage(
    shade,
    dstOffset = IntOffset(floor(wall.left).toInt(), floor(wall.top).toInt()),
    dstSize = IntSize(ceil(wall.width).toInt() + 1, ceil(wall.height).toInt() + 1),
    filterQuality = FilterQuality.Low,
    blendMode = BlendMode.SrcAtop,
)

private fun DrawScope.fadedTo(
    opacity: Float,
    draw: DrawScope.() -> Unit,
) {
    val canvas = drawContext.canvas
    canvas.saveLayer(size.toRect(), Paint().apply { alpha = opacity })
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
internal fun grayPhoto(): ImageBitmap =
    remember {
        ImageBitmap(PREVIEW_WIDTH, PREVIEW_HEIGHT).also {
            val gray = Paint().apply { color = Color.Gray }
            Canvas(it).drawRect(0f, 0f, PREVIEW_WIDTH.toFloat(), PREVIEW_HEIGHT.toFloat(), gray)
        }
    }

private const val PREVIEW_WIDTH = 800
private const val PREVIEW_HEIGHT = 600
