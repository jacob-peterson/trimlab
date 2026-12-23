package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import io.github.jacobpeterson.trimlab.scene.view.Cover
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ImageInfo
import kotlin.math.roundToInt

@Composable
internal actual fun rememberForegroundFinder(): ForegroundFinder? = PhotoDepthFinder

private val PhotoDepthFinder = DepthForegroundFinder(::depthOf)

internal actual fun coverImage(cover: Cover): ImageBitmap {
    val info = ImageInfo.makeN32(cover.width, cover.height, ColorAlphaType.PREMUL)
    val pixels = ByteArray(cover.width * cover.height * info.bytesPerPixel)
    repeat(cover.width * cover.height) { index ->
        val solid = cover.at(index % cover.width, index / cover.width)
        pixels[index * info.bytesPerPixel + ALPHA_BYTE] = (solid * 0xFF).roundToInt().toByte()
    }
    return Bitmap().apply { installPixels(info, pixels, cover.width * info.bytesPerPixel) }.asComposeImageBitmap()
}

private const val ALPHA_BYTE = 3
