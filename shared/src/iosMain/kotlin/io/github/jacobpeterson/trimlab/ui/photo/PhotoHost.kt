package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.staticCompositionLocalOf
import platform.UIKit.UIViewController

internal val LocalPhotoHost = staticCompositionLocalOf<UIViewController?> { null }
