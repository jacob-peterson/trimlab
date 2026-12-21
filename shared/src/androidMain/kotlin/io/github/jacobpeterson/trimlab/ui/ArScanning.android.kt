package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.google.ar.core.ArCoreApk
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult

@Composable
internal actual fun rememberArSupport(): ArSupport {
    val context = LocalContext.current.applicationContext
    var support by remember { mutableStateOf(ArSupport.UNSUPPORTED) }
    DisposableEffect(context) {
        var listening = true
        ArCoreApk.getInstance().checkAvailabilityAsync(context) { availability ->
            if (listening) support = availability.toArSupport()
        }
        onDispose { listening = false }
    }
    return support
}

private fun ArCoreApk.Availability.toArSupport(): ArSupport =
    when (this) {
        ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArSupport.SUPPORTED

        ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
        ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED,
        -> ArSupport.NEEDS_INSTALL

        else -> ArSupport.UNSUPPORTED
    }

@Composable
internal actual fun ARWallScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier,
) {
    LaunchedEffect(Unit) { onResult(ScanResult.Failed(ScanFailure.AR_UNAVAILABLE)) }
}
