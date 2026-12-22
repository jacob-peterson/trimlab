package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitViewController
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString

@Composable
internal actual fun rememberArSupport(): ArSupport =
    if (LocalWallScannerFactory.current?.isSupported == true) ArSupport.SUPPORTED else ArSupport.UNSUPPORTED

@Composable
internal actual fun ARWallScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier,
) {
    val finish by rememberUpdatedState(onResult)
    val factory = LocalWallScannerFactory.current?.takeIf { it.isSupported }
    if (factory == null) {
        LaunchedEffect(Unit) { finish(ScanResult.Failed(ScanFailure.AR_UNAVAILABLE)) }
        return
    }
    val camera = LocalCameraAccess.current
    var granted by remember { mutableStateOf(camera.permission == CameraPermission.GRANTED) }
    LaunchedEffect(Unit) {
        val answered = { allowed: Boolean ->
            if (allowed) granted = true else finish(ScanResult.Failed(ScanFailure.CAMERA_BLOCKED))
        }
        when (camera.permission) {
            CameraPermission.GRANTED -> {}

            CameraPermission.NOT_ASKED -> {
                camera.ask(answered)
            }

            CameraPermission.BLOCKED -> {
                answered(false)
            }
        }
    }
    if (!granted) {
        Box(modifier.background(Color.Black))
        return
    }
    UIKitViewController(
        factory = { factory.makeScanner { finish(it) } },
        modifier = modifier,
        properties =
            UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.NonCooperative,
                isNativeAccessibilityEnabled = true,
            ),
    )
}

@Composable
internal actual fun rememberOpenAppSettings(): (() -> Unit)? =
    remember {
        {
            NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let {
                UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
            }
        }
    }
