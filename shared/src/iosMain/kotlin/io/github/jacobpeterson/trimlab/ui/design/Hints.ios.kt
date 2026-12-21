package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

@Composable
internal actual fun rememberSavedHints(): HintStore =
    remember {
        val defaults = NSUserDefaults.standardUserDefaults
        SavedHints(load = defaults::boolForKey, save = { defaults.setBool(true, it) })
    }
