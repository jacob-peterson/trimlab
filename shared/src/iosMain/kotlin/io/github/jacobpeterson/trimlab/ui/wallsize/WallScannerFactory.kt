package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.jacobpeterson.trimlab.measure.ScanResult
import platform.UIKit.UIViewController

interface WallScannerFactory {
    val isSupported: Boolean

    fun makeScanner(onResult: (ScanResult) -> Unit): UIViewController
}

internal val LocalWallScannerFactory = staticCompositionLocalOf<WallScannerFactory?> { null }
