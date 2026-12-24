package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberPhotoSharing(): (jpeg: ByteArray) -> Unit {
    val host = LocalPhotoHost.current
    return remember(host) {
        { jpeg ->
            val file = NSURL.fileURLWithPath(NSTemporaryDirectory() + SHARED_PHOTO)
            if (jpeg.toNSData().writeToURL(file, atomically = true)) {
                val sheet = UIActivityViewController(activityItems = listOf(file), applicationActivities = null)
                sheet.popoverPresentationController?.sourceView = host?.view
                host?.presentViewController(sheet, animated = true, completion = null)
            }
        }
    }
}

internal actual fun ImageBitmap.toJpeg(): ByteArray =
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.JPEG, SHARED_QUALITY)).bytes

internal actual fun ImageBitmap.toPng(): ByteArray =
    checkNotNull(Image.makeFromBitmap(asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)).bytes

internal actual fun ImageBitmap.readyToDraw(): ImageBitmap = also { asSkiaBitmap().setImmutable() }

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun ByteArray.toNSData(): NSData =
    usePinned {
        NSData.create(bytes = it.addressOf(0), length = size.toULong())
    }
