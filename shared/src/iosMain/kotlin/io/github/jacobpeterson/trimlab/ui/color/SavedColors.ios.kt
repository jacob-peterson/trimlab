package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

@Composable
internal actual fun rememberSavedColors(): SavedColorStore =
    remember {
        val defaults = NSUserDefaults.standardUserDefaults
        storedColors(
            read = { defaults.stringForKey(it) },
            write = { key, text -> defaults.setObject(text, key) },
        )
    }
