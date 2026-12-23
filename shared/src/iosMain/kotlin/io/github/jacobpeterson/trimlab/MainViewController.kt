package io.github.jacobpeterson.trimlab

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.window.ComposeUIViewController
import io.github.jacobpeterson.trimlab.ui.App
import io.github.jacobpeterson.trimlab.ui.photo.LocalPhotoHost
import io.github.jacobpeterson.trimlab.ui.wallsize.LocalWallScannerFactory
import io.github.jacobpeterson.trimlab.ui.wallsize.WallScannerFactory
import platform.UIKit.UIViewController

@Suppress("FunctionName")
fun MainViewController(scannerFactory: WallScannerFactory?): UIViewController =
    ComposeUIViewController {
        CompositionLocalProvider(
            LocalWallScannerFactory provides scannerFactory,
            LocalPhotoHost provides LocalUIViewController.current,
        ) { App() }
    }
