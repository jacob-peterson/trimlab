package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.awt.FileDialog
import java.awt.Frame

@Composable
internal actual fun rememberPhotoSharing(): suspend (jpeg: ByteArray) -> Unit =
    { jpeg ->
        val dialog = FileDialog(null as Frame?, "Save the photo", FileDialog.SAVE)
        dialog.file = SHARED_PHOTO
        dialog.isVisible = true
        withContext(Dispatchers.IO) { dialog.files.firstOrNull()?.writeBytes(jpeg) }
    }

internal actual fun ImageBitmap.toJpeg(): ByteArray =
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.JPEG, SHARED_QUALITY)).bytes

internal actual fun ImageBitmap.toPng(): ByteArray =
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes
