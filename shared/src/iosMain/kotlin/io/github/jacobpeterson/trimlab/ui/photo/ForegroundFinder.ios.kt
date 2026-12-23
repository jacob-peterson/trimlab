package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ImageInfo
import kotlin.math.roundToInt

@Composable
internal actual fun rememberForegroundFinder(): ForegroundFinder? = PhotoDepthFinder

private val PhotoDepthFinder = DepthForegroundFinder(::depthOf)

internal actual fun coverImage(
    width: Int,
    height: Int,
    cover: FloatArray,
): ImageBitmap {
    val info = ImageInfo.makeN32(width, height, ColorAlphaType.PREMUL)
    val pixels = ByteArray(cover.size * info.bytesPerPixel)
    cover.forEachIndexed { index, solid ->
        pixels[index * info.bytesPerPixel + ALPHA_BYTE] = (solid * 0xFF).roundToInt().toByte()
    }
    return Bitmap().apply { installPixels(info, pixels, width * info.bytesPerPixel) }.asComposeImageBitmap()
}

private const val ALPHA_BYTE = 3
