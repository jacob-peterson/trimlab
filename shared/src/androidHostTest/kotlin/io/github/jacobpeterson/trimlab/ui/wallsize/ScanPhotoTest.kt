package io.github.jacobpeterson.trimlab.ui.wallsize

import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class ScanPhotoTest {
    private fun plane(
        rowStride: Int,
        pixelStride: Int,
        vararg bytes: Int,
    ) = ImagePlane(ByteBuffer.wrap(ByteArray(bytes.size) { bytes[it].toByte() }), rowStride, pixelStride)

    @Test
    fun paddingAndInterleavedColorsAreLeftOutOfThePixels() {
        val pixels =
            nv21(
                width = 4,
                height = 2,
                y = plane(6, 1, 1, 2, 3, 4, 0, 0, 5, 6, 7, 8),
                u = plane(6, 2, 20, 0, 21),
                v = plane(6, 2, 30, 0, 31),
            )

        assertEquals(listOf<Byte>(1, 2, 3, 4, 5, 6, 7, 8, 30, 20, 31, 21), pixels.toList())
    }
}
