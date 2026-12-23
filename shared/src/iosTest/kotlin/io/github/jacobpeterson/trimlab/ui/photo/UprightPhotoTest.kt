package io.github.jacobpeterson.trimlab.ui.photo

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import org.jetbrains.skia.Image
import platform.CoreGraphics.CGSizeMake
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageOrientation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@OptIn(ExperimentalForeignApi::class)
class UprightPhotoTest {
    private fun photo(
        width: Double,
        height: Double,
    ): UIImage {
        val format = UIGraphicsImageRendererFormat().apply { scale = 1.0 }
        return UIGraphicsImageRenderer(size = CGSizeMake(width, height), format = format).imageWithActions {}
    }

    private fun sizeOf(photo: UIImage): Pair<Int, Int> =
        Image.makeFromEncoded(assertNotNull(photo.uprightJpeg())).let { it.width to it.height }

    @Test
    fun aPhotoStoredOnItsSideIsTurnedUpright() {
        val sideways = UIImage(photo(80.0, 40.0).CGImage, 1.0, UIImageOrientation.UIImageOrientationRight)
        assertEquals(40.0, sideways.size.useContents { width })

        assertEquals(40 to 80, sizeOf(sideways))
    }

    @Test
    fun aHugePhotoIsShrunkSoItCanBeDrawn() = assertEquals(4096 to 512, sizeOf(photo(8192.0, 1024.0)))
}
