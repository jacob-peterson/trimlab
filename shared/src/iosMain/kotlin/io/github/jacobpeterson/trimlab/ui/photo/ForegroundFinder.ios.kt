package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.get
import kotlinx.cinterop.plus
import kotlinx.cinterop.reinterpret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import platform.CoreVideo.CVPixelBufferGetBaseAddress
import platform.CoreVideo.CVPixelBufferGetBytesPerRow
import platform.CoreVideo.CVPixelBufferGetHeight
import platform.CoreVideo.CVPixelBufferGetWidth
import platform.CoreVideo.CVPixelBufferLockBaseAddress
import platform.CoreVideo.CVPixelBufferRef
import platform.CoreVideo.CVPixelBufferRelease
import platform.CoreVideo.CVPixelBufferUnlockBaseAddress
import platform.CoreVideo.kCVPixelBufferLock_ReadOnly
import platform.UIKit.UIImage
import platform.Vision.VNGenerateForegroundInstanceMaskRequest
import platform.Vision.VNImageRequestHandler
import platform.Vision.VNInstanceMaskObservation
import kotlin.math.roundToInt

@Composable
internal actual fun rememberForegroundFinder(): ForegroundFinder? = VisionForegroundFinder

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal object VisionForegroundFinder : ForegroundFinder {
    override suspend fun find(photo: ByteArray): ByteArray? =
        withContext(Dispatchers.Default) { autoreleasepool { foregroundOf(photo) } }

    private fun foregroundOf(photo: ByteArray): ByteArray? {
        val image = UIImage(data = photo.toNSData()).shrunkTo(FOREGROUND_SIDE.toDouble()).CGImage ?: return null
        val handler = VNImageRequestHandler(cGImage = image, options = emptyMap<Any?, Any?>())
        val request = VNGenerateForegroundInstanceMaskRequest()
        if (!handler.performRequests(listOf(request), error = null)) return null
        val found = request.results?.firstOrNull() as? VNInstanceMaskObservation ?: return NothingInFront
        val mask =
            found.generateScaledMaskForImageForInstances(found.allInstances, fromRequestHandler = handler, error = null)
                ?: return null
        return try {
            mask.toForeground()
        } finally {
            CVPixelBufferRelease(mask)
        }
    }

    private val NothingInFront by lazy { foregroundPng(width = 1, height = 1) { _, _ -> 0f } }
}

@OptIn(ExperimentalForeignApi::class)
internal fun CVPixelBufferRef.toForeground(): ByteArray? {
    CVPixelBufferLockBaseAddress(this, kCVPixelBufferLock_ReadOnly)
    try {
        val start: CPointer<FloatVar> = CVPixelBufferGetBaseAddress(this)?.reinterpret() ?: return null
        val rowLength = (CVPixelBufferGetBytesPerRow(this) / Float.SIZE_BYTES.toULong()).toLong()
        return foregroundPng(
            width = CVPixelBufferGetWidth(this).toInt(),
            height = CVPixelBufferGetHeight(this).toInt(),
        ) { x, y -> start[y * rowLength + x] }
    } finally {
        CVPixelBufferUnlockBaseAddress(this, kCVPixelBufferLock_ReadOnly)
    }
}

private fun foregroundPng(
    width: Int,
    height: Int,
    coverAt: (x: Int, y: Int) -> Float,
): ByteArray {
    val info = ImageInfo.makeN32(width, height, ColorAlphaType.PREMUL)
    val pixels = ByteArray(width * height * info.bytesPerPixel)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val alpha = (coverAt(x, y).coerceIn(0f, 1f) * 0xFF).roundToInt().toByte()
            pixels[(y * width + x) * info.bytesPerPixel + ALPHA_BYTE] = alpha
        }
    }
    val bitmap = Bitmap().apply { installPixels(info, pixels, width * info.bytesPerPixel) }
    return checkNotNull(Image.makeFromBitmap(bitmap).encodeToData(EncodedImageFormat.PNG)).bytes
}

private const val ALPHA_BYTE = 3
