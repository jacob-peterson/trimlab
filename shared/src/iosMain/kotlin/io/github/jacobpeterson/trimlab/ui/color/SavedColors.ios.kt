package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

@Composable
internal actual fun rememberSavedColors(): SavedColorStore =
    remember {
        val defaults = NSUserDefaults.standardUserDefaults
        SavedColors(decodeSavedColors(defaults.stringForKey(SAVED_COLORS_KEY))) {
            defaults.setObject(it, SAVED_COLORS_KEY)
        }
    }
