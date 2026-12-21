package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult

@Composable
internal actual fun rememberArSupport(): ArSupport = ArSupport.UNSUPPORTED

@Composable
internal actual fun ARWallScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier,
) {
    LaunchedEffect(Unit) { onResult(ScanResult.Failed(ScanFailure.AR_UNAVAILABLE)) }
}

@Composable
internal actual fun rememberOpenAppSettings(): (() -> Unit)? = null
