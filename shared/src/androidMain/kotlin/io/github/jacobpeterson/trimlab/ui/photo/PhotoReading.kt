package io.github.jacobpeterson.trimlab.ui.photo

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

internal fun ContentResolver.readPhoto(photo: Uri): ByteArray? =
    try {
        uprightJpeg { openInputStream(photo) }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

internal fun uprightJpeg(open: () -> InputStream?): ByteArray? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val longSide = maxOf(bounds.outWidth, bounds.outHeight)
    if (longSide <= 0) return null
    val sample = generateSequence(1) { it * 2 }.first { longSide / it <= MAX_SIDE }
    val stored =
        open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: return null
    val turn = Matrix().apply { postRotate(QUARTER_TURN * (open()?.use { clockwiseTurns(it) } ?: 0)) }
    val upright = Bitmap.createBitmap(stored, 0, 0, stored.width, stored.height, turn, true)
    return ByteArrayOutputStream()
        .also { upright.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        .toByteArray()
}

private fun clockwiseTurns(photo: InputStream): Int =
    when (ExifInterface(photo).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 1
        ExifInterface.ORIENTATION_ROTATE_180 -> 2
        ExifInterface.ORIENTATION_ROTATE_270 -> 3
        else -> 0
    }

private const val MAX_SIDE = 4096
private const val JPEG_QUALITY = 95
private const val QUARTER_TURN = 90f
