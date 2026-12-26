package io.github.jacobpeterson.trimlab.ui.photo

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
internal actual fun rememberPhotoSharing(): suspend (jpeg: ByteArray) -> Unit {
    val context = LocalContext.current
    return remember<suspend (ByteArray) -> Unit>(context) {
        { jpeg ->
            val photo =
                withContext(Dispatchers.IO) {
                    context.uriOf(context.photoFile(SHARED_PHOTO).apply { writeBytes(jpeg) })
                }
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType("image/jpeg")
                    .putExtra(Intent.EXTRA_STREAM, photo)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    .apply { clipData = ClipData.newRawUri(null, photo) }
            context.startActivity(Intent.createChooser(send, null))
        }
    }
}

internal actual fun ImageBitmap.toJpeg(): ByteArray = compressed(Bitmap.CompressFormat.JPEG, SHARED_QUALITY)

internal actual fun ImageBitmap.toPng(): ByteArray = compressed(Bitmap.CompressFormat.PNG, LOSSLESS)

private fun ImageBitmap.compressed(
    format: Bitmap.CompressFormat,
    quality: Int,
): ByteArray =
    ByteArrayOutputStream()
        .also { asAndroidBitmap().compress(format, quality, it) }
        .toByteArray()

private const val LOSSLESS = 100
