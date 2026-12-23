package io.github.jacobpeterson.trimlab

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.uikit.LocalUIViewController
import androidx.compose.ui.window.ComposeUIViewController
import io.github.jacobpeterson.trimlab.ui.App
import io.github.jacobpeterson.trimlab.ui.photo.LocalPhotoHost
import platform.UIKit.UIViewController

@Suppress("FunctionName")
fun MainViewController(): UIViewController =
    ComposeUIViewController {
        CompositionLocalProvider(LocalPhotoHost provides LocalUIViewController.current) { App() }
    }
