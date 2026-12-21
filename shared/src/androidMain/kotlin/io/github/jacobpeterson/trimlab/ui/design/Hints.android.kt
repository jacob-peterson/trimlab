package io.github.jacobpeterson.trimlab.ui.design

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberSavedHints(): HintStore {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val preferences = context.getSharedPreferences("hints", Context.MODE_PRIVATE)
        SavedHints(
            load = { preferences.getBoolean(it, false) },
            save = { preferences.edit().putBoolean(it, true).apply() },
        )
    }
}
