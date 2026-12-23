package io.github.jacobpeterson.trimlab.ui.photo

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtException
import ai.onnxruntime.OrtSession
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.scale
import io.github.jacobpeterson.trimlab.scene.view.DepthMap
import java.nio.FloatBuffer

internal class DepthModel(
    private val assets: AssetManager,
) {
    fun depthOf(image: ByteArray): DepthMap? {
        val photo = image.decodedDownTo(WIDTH)?.scale(WIDTH, HEIGHT) ?: return null
        return try {
            nearnessIn(photo.toModelInput())?.let { DepthMap(WIDTH, HEIGHT, it).withoutSpecks() }
        } catch (_: OrtException) {
            null
        }
    }

    private fun nearnessIn(input: FloatBuffer): FloatArray? {
        val environment = OrtEnvironment.getEnvironment()
        val model = assets.open(MODEL).use { it.readBytes() }
        val shape = longArrayOf(1, CHANNELS, HEIGHT.toLong(), WIDTH.toLong())
        return environment.createSession(model).use { session ->
            OnnxTensor.createTensor(environment, input, shape).use { session.nearnessOf(it) }
        }
    }

    private fun OrtSession.nearnessOf(photo: OnnxTensor): FloatArray? =
        run(mapOf(inputNames.first() to photo)).use { result ->
            val nearness = (result.get(0) as? OnnxTensor)?.floatBuffer ?: return null
            FloatArray(nearness.remaining()).also { nearness.get(it) }
        }

    private companion object {
        const val MODEL = "depth_anything_v2_small.onnx"
        const val WIDTH = 518
        const val HEIGHT = 392
        const val CHANNELS = 3L
    }
}

private fun ByteArray.decodedDownTo(side: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(this, 0, size, bounds)
    val shortSide = minOf(bounds.outWidth, bounds.outHeight)
    if (shortSide <= 0) return null
    val sample = generateSequence(1) { it * 2 }.first { shortSide / (it * 2) < side }
    return BitmapFactory.decodeByteArray(this, 0, size, BitmapFactory.Options().apply { inSampleSize = sample })
}

internal fun Bitmap.toModelInput(): FloatBuffer {
    val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
    val input = FloatBuffer.allocate(pixels.size * TrainedOn.size)
    for (channel in TrainedOn) {
        for (pixel in pixels) {
            input.put(
                ((pixel shr channel.shift and 0xFF) / BRIGHTEST - channel.mean) / channel.spread,
            )
        }
    }
    return input.rewind() as FloatBuffer
}

private const val BRIGHTEST = 255f

private class Channel(
    val shift: Int,
    val mean: Float,
    val spread: Float,
)

private val TrainedOn =
    listOf(
        Channel(shift = 16, mean = 0.485f, spread = 0.229f),
        Channel(shift = 8, mean = 0.456f, spread = 0.224f),
        Channel(shift = 0, mean = 0.406f, spread = 0.225f),
    )
