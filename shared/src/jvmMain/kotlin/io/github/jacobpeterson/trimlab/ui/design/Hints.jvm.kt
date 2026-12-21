package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences

@Composable
internal actual fun rememberSavedHints(): HintStore =
    remember {
        val preferences = Preferences.userRoot().node("io/github/jacobpeterson/trimlab")
        SavedHints(load = { preferences.getBoolean(it, false) }, save = { preferences.putBoolean(it, true) })
    }
