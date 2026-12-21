package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.jacobpeterson.trimlab.measure.ScanResult

enum class ArSupport {
    SUPPORTED,
    NEEDS_INSTALL,
    UNSUPPORTED,
}

class ArScanning(
    val support: ArSupport,
    val openSettings: (() -> Unit)? = null,
    val scanner: @Composable (onResult: (ScanResult) -> Unit, modifier: Modifier) -> Unit,
) {
    val canMeasure: Boolean get() = support != ArSupport.UNSUPPORTED
}

val NoArScanning = ArScanning(ArSupport.UNSUPPORTED) { _, _ -> }

@Composable
internal fun rememberArScanning(): ArScanning {
    val support = rememberArSupport()
    val openSettings = rememberOpenAppSettings()
    return remember(support, openSettings) {
        ArScanning(support, openSettings) { onResult, modifier -> ARWallScanner(onResult, modifier) }
    }
}

@Composable
internal expect fun rememberOpenAppSettings(): (() -> Unit)?

@Composable
internal expect fun rememberArSupport(): ArSupport

@Composable
internal expect fun ARWallScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier = Modifier,
)
