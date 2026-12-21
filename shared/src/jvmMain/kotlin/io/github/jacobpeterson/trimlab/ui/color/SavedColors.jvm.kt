package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences

@Composable
internal actual fun rememberSavedColors(): SavedColorStore =
    remember {
        val preferences = Preferences.userRoot().node("io/github/jacobpeterson/trimlab")
        SavedColors(decodeSavedColors(preferences.get(SAVED_COLORS_KEY, null))) {
            preferences.put(SAVED_COLORS_KEY, it)
        }
    }
