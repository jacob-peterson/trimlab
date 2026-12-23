package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.trimlab.measure.PhotoCorners
import io.github.jacobpeterson.trimlab.measure.PhotoPoint
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.view.Homography
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.drawScene
import io.github.jacobpeterson.trimlab.ui.canvas.spokenSize
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun PhotoWall(
    scene: Scene,
    units: UnitSystem,
    photo: ImageBitmap,
    corners: PhotoCorners,
    modifier: Modifier = Modifier,
) {
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    val description = remember(scene, format) { "${scene.spokenSize(format)}, in your photo" }

    Canvas(modifier.clipToBounds(), contentDescription = description) {
        val scale = min(size.width / photo.width, size.height / photo.height)
        val shown = Size(photo.width * scale, photo.height * scale)
        val origin = Offset((size.width - shown.width) / 2, (size.height - shown.height) / 2)
        drawImage(
            photo,
            dstOffset = IntOffset(origin.x.roundToInt(), origin.y.roundToInt()),
            dstSize = IntSize(shown.width.roundToInt(), shown.height.roundToInt()),
        )

        val viewport = Viewport.fitting(scene.bounds, size.width, size.height) ?: return@Canvas
        val wall = viewport.toScreen(scene.bounds)
        val onScreen = corners.on(origin.x, origin.y, shown.width, shown.height)
        val warp = Homography.between(wall, onScreen) ?: return@Canvas
        withTransform({ transform(warp.toMatrix()) }) {
            clipRect(wall.left, wall.top, wall.right, wall.bottom) { drawScene(scene, viewport) }
        }
    }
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
        val photo =
            remember {
                ImageBitmap(PREVIEW_WIDTH, PREVIEW_HEIGHT).also {
                    val all = Size(PREVIEW_WIDTH.toFloat(), PREVIEW_HEIGHT.toFloat())
                    Canvas(it).drawRect(0f, 0f, all.width, all.height, Paint().apply { color = Color.Gray })
                }
            }
        PhotoWall(
            SampleDesigns.state(SampleDesigns.pictureFrameWall).scene,
            UnitSystem.IMPERIAL,
            photo,
            PhotoCorners(
                PhotoPoint(0.1, 0.07),
                PhotoPoint(0.9, 0.22),
                PhotoPoint(0.9, 0.78),
                PhotoPoint(0.1, 0.93),
            ),
            Modifier.fillMaxSize(),
        )
    }

private const val PREVIEW_WIDTH = 800
private const val PREVIEW_HEIGHT = 600
