package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences

@Composable
internal actual fun rememberSavedColors(): SavedColorStore =
    remember {
        val preferences = Preferences.userRoot().node("io/github/jacobpeterson/trimlab")
        storedColors(
            read = { preferences.get(it, null) },
            write = { key, text -> preferences.put(key, text) },
        )
    }
