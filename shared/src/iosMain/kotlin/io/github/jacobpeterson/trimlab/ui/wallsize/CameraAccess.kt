package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.runtime.staticCompositionLocalOf
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

internal enum class CameraPermission {
    GRANTED,
    NOT_ASKED,
    BLOCKED,
}

internal interface CameraAccess {
    val permission: CameraPermission

    fun ask(onAnswer: (granted: Boolean) -> Unit)
}

internal object DeviceCameraAccess : CameraAccess {
    override val permission: CameraPermission
        get() =
            when (AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)) {
                AVAuthorizationStatusAuthorized -> CameraPermission.GRANTED
                AVAuthorizationStatusNotDetermined -> CameraPermission.NOT_ASKED
                else -> CameraPermission.BLOCKED
            }

    override fun ask(onAnswer: (granted: Boolean) -> Unit) =
        AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) { granted ->
            dispatch_async(dispatch_get_main_queue()) { onAnswer(granted) }
        }
}

internal val LocalCameraAccess = staticCompositionLocalOf<CameraAccess> { DeviceCameraAccess }
