package io.github.jacobpeterson.trimlab.ui.photo

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.set
import kotlinx.cinterop.value
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import platform.CoreVideo.CVPixelBufferCreate
import platform.CoreVideo.CVPixelBufferGetBaseAddress
import platform.CoreVideo.CVPixelBufferGetBytesPerRow
import platform.CoreVideo.CVPixelBufferLockBaseAddress
import platform.CoreVideo.CVPixelBufferRefVar
import platform.CoreVideo.CVPixelBufferRelease
import platform.CoreVideo.CVPixelBufferUnlockBaseAddress
import platform.CoreVideo.kCVPixelFormatType_OneComponent32Float
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalForeignApi::class)
class VisionForegroundTest {
    @Test
    fun aMaskIsSolidWhereSomethingStandsInFront() {
        val covers = listOf(listOf(0f, 1f, 0f), listOf(1f, 0.6f, 0f))

        val foreground = Bitmap.makeFromImage(Image.makeFromEncoded(assertNotNull(foregroundFrom(covers))))

        assertEquals(3 to 2, foreground.width to foreground.height)
        covers.forEachIndexed { y, row ->
            row.forEachIndexed { x, cover -> assertEquals(cover, foreground.getAlphaf(x, y), 0.01f, "at $x, $y") }
        }
    }

    private fun foregroundFrom(covers: List<List<Float>>): ByteArray? =
        memScoped {
            val buffer = alloc<CVPixelBufferRefVar>()
            CVPixelBufferCreate(
                null,
                covers.first().size.toULong(),
                covers.size.toULong(),
                kCVPixelFormatType_OneComponent32Float,
                null,
                buffer.ptr,
            )
            val mask = assertNotNull(buffer.value)
            CVPixelBufferLockBaseAddress(mask, 0u)
            val start = assertNotNull(CVPixelBufferGetBaseAddress(mask)).reinterpret<FloatVar>()
            val rowLength = CVPixelBufferGetBytesPerRow(mask).toInt() / Float.SIZE_BYTES
            covers.forEachIndexed { y, row -> row.forEachIndexed { x, cover -> start[y * rowLength + x] = cover } }
            CVPixelBufferUnlockBaseAddress(mask, 0u)
            mask.toForeground().also { CVPixelBufferRelease(mask) }
        }
}
