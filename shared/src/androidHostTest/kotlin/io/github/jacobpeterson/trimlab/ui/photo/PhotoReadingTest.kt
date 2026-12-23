package io.github.jacobpeterson.trimlab.ui.photo

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import io.github.jacobpeterson.trimlab.ui.ComposeUiTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PhotoReadingTest : ComposeUiTest() {
    private fun photo(
        width: Int,
        height: Int,
        orientation: Int,
    ): File {
        val file = File.createTempFile("photo", ".jpg").apply { deleteOnExit() }
        val pixels = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        file.outputStream().use { pixels.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        ExifInterface(file.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        return file
    }

    private fun sizeOf(photo: File): Pair<Int, Int> {
        val jpeg = assertNotNull(uprightJpeg { photo.inputStream() })
        return BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size).let { it.width to it.height }
    }

    @Test
    fun aPhotoStoredOnItsSideIsTurnedUpright() {
        assertEquals(40 to 80, sizeOf(photo(80, 40, ExifInterface.ORIENTATION_ROTATE_90)))
        assertEquals(80 to 40, sizeOf(photo(80, 40, ExifInterface.ORIENTATION_NORMAL)))
    }

    @Test
    fun aHugePhotoIsHalvedUntilItCanBeDrawn() =
        assertEquals(3000 to 20, sizeOf(photo(6000, 40, ExifInterface.ORIENTATION_NORMAL)))

    @Test
    fun aFileThatIsNotAPhotoIsNoPhoto() = assertNull(uprightJpeg { "trim".byteInputStream() })
}
