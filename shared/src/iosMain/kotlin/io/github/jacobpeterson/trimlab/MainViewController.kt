package io.github.jacobpeterson.trimlab

import androidx.compose.ui.window.ComposeUIViewController
import io.github.jacobpeterson.trimlab.ui.App
import platform.UIKit.UIViewController

/**
 * iOS's entry point, called from Swift as `MainViewControllerKt.MainViewController()`.
 * Everything on screen is the shared [App].
 */
@Suppress("FunctionName")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
