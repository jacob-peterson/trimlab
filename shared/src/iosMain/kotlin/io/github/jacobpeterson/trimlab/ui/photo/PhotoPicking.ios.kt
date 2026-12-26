package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_global_queue
import platform.darwin.dispatch_get_main_queue
import platform.posix.QOS_CLASS_USER_INITIATED
import kotlin.math.max
import kotlin.math.min

@Composable
internal actual fun rememberPhotoPicking(
    onPhoto: (ByteArray) -> Unit,
    onCameraBlocked: () -> Unit,
): PhotoPicking {
    val host = LocalPhotoHost.current
    val camera = LocalCameraAccess.current
    val picked by rememberUpdatedState(onPhoto)
    val blocked by rememberUpdatedState(onCameraBlocked)
    val library = remember { LibraryPick { picked(it) } }
    val shot = remember { CameraShot { picked(it) } }
    val openCamera: () -> Unit = {
        val picker = UIImagePickerController()
        picker.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        picker.delegate = shot
        host?.presentViewController(picker, animated = true, completion = null)
    }
    val hasCamera =
        remember {
            UIImagePickerController.isSourceTypeAvailable(
                UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera,
            )
        }
    val take = {
        when (camera.permission) {
            CameraPermission.GRANTED -> openCamera()
            CameraPermission.NOT_ASKED -> camera.ask { allowed -> if (allowed) openCamera() }
            CameraPermission.BLOCKED -> blocked()
        }
    }
    return PhotoPicking(
        take = take.takeIf { hasCamera },
        choose = {
            val picker = PHPickerViewController(PHPickerConfiguration().apply { filter = PHPickerFilter.imagesFilter })
            picker.delegate = library
            host?.presentViewController(picker, animated = true, completion = null)
        },
    )
}

private class LibraryPick(
    private val onPhoto: (ByteArray) -> Unit,
) : NSObject(),
    PHPickerViewControllerDelegateProtocol {
    override fun picker(
        picker: PHPickerViewController,
        didFinishPicking: List<*>,
    ) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val chosen = didFinishPicking.firstOrNull() as? PHPickerResult ?: return
        chosen.itemProvider.loadDataRepresentationForTypeIdentifier("public.image") { data, _ ->
            val photo = data?.let { UIImage(data = it) }?.uprightJpeg()
            if (photo != null) dispatch_async(dispatch_get_main_queue()) { onPhoto(photo) }
        }
    }
}

private class CameraShot(
    private val onPhoto: (ByteArray) -> Unit,
) : NSObject(),
    UIImagePickerControllerDelegateProtocol,
    UINavigationControllerDelegateProtocol {
    override fun imagePickerController(
        picker: UIImagePickerController,
        didFinishPickingMediaWithInfo: Map<Any?, *>,
    ) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val taken = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage ?: return
        dispatch_async(dispatch_get_global_queue(QOS_CLASS_USER_INITIATED.toLong(), 0u)) {
            taken.uprightJpeg()?.let(::deliver)
        }
    }

    private fun deliver(photo: ByteArray) = dispatch_async(dispatch_get_main_queue()) { onPhoto(photo) }

    override fun imagePickerControllerDidCancel(picker: UIImagePickerController) =
        picker.dismissViewControllerAnimated(true, completion = null)
}

internal fun UIImage.uprightJpeg(): ByteArray? =
    UIImageJPEGRepresentation(shrunkTo(MAX_SIDE), JPEG_QUALITY)?.toByteArray()

@OptIn(ExperimentalForeignApi::class)
internal fun UIImage.shrunkTo(longSide: Double): UIImage {
    val (width, height) = size.useContents { width * scale to height * scale }
    val shrink = min(1.0, longSide / max(width, height))
    val pixels = CGSizeMake(width * shrink, height * shrink)
    val format = UIGraphicsImageRendererFormat().apply { scale = 1.0 }
    return UIGraphicsImageRenderer(size = pixels, format = format).imageWithActions {
        drawInRect(CGRectMake(0.0, 0.0, width * shrink, height * shrink))
    }
}

private const val MAX_SIDE = 4096.0
private const val JPEG_QUALITY = 0.95
