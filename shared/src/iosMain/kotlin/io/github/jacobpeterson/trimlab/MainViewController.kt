package io.github.jacobpeterson.trimlab

import androidx.compose.ui.window.ComposeUIViewController
import io.github.jacobpeterson.trimlab.ui.App
import platform.UIKit.UIViewController

@Suppress("FunctionName")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
