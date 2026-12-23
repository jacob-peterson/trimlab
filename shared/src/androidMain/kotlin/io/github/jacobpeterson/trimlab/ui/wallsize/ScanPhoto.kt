package io.github.jacobpeterson.trimlab.ui.wallsize

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.media.Image
import com.google.ar.core.Camera
import com.google.ar.core.Frame
import com.google.ar.core.exceptions.DeadlineExceededException
import com.google.ar.core.exceptions.NotYetAvailableException
import com.google.ar.core.exceptions.ResourceExhaustedException
import io.github.jacobpeterson.trimlab.measure.Lens
import io.github.jacobpeterson.trimlab.measure.PhotoCamera
import io.github.jacobpeterson.trimlab.measure.WallCorners
import io.github.jacobpeterson.trimlab.measure.WallPhoto
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

internal fun Frame.holds(wall: WallCorners): Boolean = camera.toPhotoCamera().onPhoto(wall)?.areInView == true

internal fun Frame.photograph(wall: WallCorners): WallPhoto? {
    val camera = camera.toPhotoCamera()
    val turns = camera.turnsToUpright
    val corners = camera.turnedClockwise(turns).onPhoto(wall)?.takeIf { it.areInView } ?: return null
    return cameraImage()?.use { WallPhoto(it.toJpeg(turns), corners) }
}

private fun Frame.cameraImage(): Image? =
    try {
        acquireCameraImage()
    } catch (_: NotYetAvailableException) {
        null
    } catch (_: DeadlineExceededException) {
        null
    } catch (_: ResourceExhaustedException) {
        null
    }

private fun Camera.toPhotoCamera(): PhotoCamera {
    val lens = imageIntrinsics
    val (focalX, focalY) = lens.focalLength
    val (centerX, centerY) = lens.principalPoint
    val (width, height) = lens.imageDimensions
    return PhotoCamera(
        place = pose.position,
        right = pose.xAxis.toVec3(),
        up = pose.yAxis.toVec3(),
        lens =
            Lens(
                focalX = focalX.toDouble(),
                focalY = focalY.toDouble(),
                centerX = centerX.toDouble(),
                centerY = centerY.toDouble(),
                width = width.toDouble(),
                height = height.toDouble(),
            ),
    )
}

private fun Image.toJpeg(clockwiseTurns: Int): ByteArray {
    val (y, u, v) = planes.map { ImagePlane(it.buffer, it.rowStride, it.pixelStride) }
    val sideways = ByteArrayOutputStream()
    YuvImage(nv21(width, height, y, u, v), ImageFormat.NV21, width, height, null)
        .compressToJpeg(Rect(0, 0, width, height), JPEG_QUALITY, sideways)
    if (clockwiseTurns == 0) return sideways.toByteArray()
    val bitmap = BitmapFactory.decodeByteArray(sideways.toByteArray(), 0, sideways.size())
    val turn = Matrix().apply { postRotate(clockwiseTurns * QUARTER_TURN) }
    val upright = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
    return ByteArrayOutputStream()
        .also { upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        .toByteArray()
}

internal class ImagePlane(
    private val bytes: ByteBuffer,
    private val rowStride: Int,
    private val pixelStride: Int,
) {
    fun at(
        column: Int,
        row: Int,
    ): Byte = bytes.get(row * rowStride + column * pixelStride)
}

internal fun nv21(
    width: Int,
    height: Int,
    y: ImagePlane,
    u: ImagePlane,
    v: ImagePlane,
): ByteArray {
    val brightness = width * height
    val pixels = ByteArray(brightness + brightness / 2)
    for (row in 0 until height) {
        for (column in 0 until width) pixels[row * width + column] = y.at(column, row)
    }
    for (row in 0 until height / 2) {
        for (column in 0 until width / 2) {
            val pair = brightness + row * width + column * 2
            pixels[pair] = v.at(column, row)
            pixels[pair + 1] = u.at(column, row)
        }
    }
    return pixels
}

private const val JPEG_QUALITY = 95
private const val QUARTER_TURN = 90f
