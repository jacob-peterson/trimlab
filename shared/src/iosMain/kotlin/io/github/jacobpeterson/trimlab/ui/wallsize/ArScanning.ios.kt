package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitViewController
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult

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
    UIKitViewController(
        factory = { factory.makeScanner { finish(it) } },
        modifier = modifier,
        properties = UIKitInteropProperties(interactionMode = UIKitInteropInteractionMode.NonCooperative),
    )
}

@Composable
internal actual fun rememberOpenAppSettings(): (() -> Unit)? = null
