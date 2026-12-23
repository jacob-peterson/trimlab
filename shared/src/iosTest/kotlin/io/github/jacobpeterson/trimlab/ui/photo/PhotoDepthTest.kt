package io.github.jacobpeterson.trimlab.ui.photo

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UShortVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.set
import kotlinx.cinterop.value
import platform.CoreVideo.CVPixelBufferCreate
import platform.CoreVideo.CVPixelBufferGetBaseAddress
import platform.CoreVideo.CVPixelBufferGetBytesPerRow
import platform.CoreVideo.CVPixelBufferLockBaseAddress
import platform.CoreVideo.CVPixelBufferRefVar
import platform.CoreVideo.CVPixelBufferRelease
import platform.CoreVideo.CVPixelBufferUnlockBaseAddress
import platform.CoreVideo.kCVPixelFormatType_OneComponent16Half
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalForeignApi::class)
class PhotoDepthTest {
    @Test
    fun theModelsHalfFloatsBecomeDepths() {
        val zero = 0x0000
        val quarter = 0x3400
        val one = 0x3C00
        val halves =
            List(60 * 60) {
                if (it / 60 >= 40) {
                    one
                } else if (it % 60 in 20..39) {
                    quarter
                } else {
                    zero
                }
            }

        val depth = assertNotNull(depthMapFrom(60, 60, halves))
        val cover = assertNotNull(depth.coverInFrontOf(StartingCorners.on(0f, 0f, 1f, 0.8f)))

        assertEquals(60 to 60, depth.width to depth.height)
        assertEquals(0f, cover[25 * 60 + 12])
        assertEquals(1f, cover[25 * 60 + 30])
        assertEquals(1f, cover[50 * 60 + 12])
    }

    private fun depthMapFrom(
        width: Int,
        height: Int,
        halves: List<Int>,
    ) = memScoped {
        val created = alloc<CVPixelBufferRefVar>()
        CVPixelBufferCreate(
            null,
            width.toULong(),
            height.toULong(),
            kCVPixelFormatType_OneComponent16Half,
            null,
            created.ptr,
        )
        val buffer = assertNotNull(created.value)
        CVPixelBufferLockBaseAddress(buffer, 0u)
        val start = assertNotNull(CVPixelBufferGetBaseAddress(buffer)).reinterpret<UShortVar>()
        val rowLength = CVPixelBufferGetBytesPerRow(buffer).toInt() / Short.SIZE_BYTES
        halves.forEachIndexed { index, half -> start[index / width * rowLength + index % width] = half.toUShort() }
        CVPixelBufferUnlockBaseAddress(buffer, 0u)
        buffer.toDepthMap().also { CVPixelBufferRelease(buffer) }
    }
}
