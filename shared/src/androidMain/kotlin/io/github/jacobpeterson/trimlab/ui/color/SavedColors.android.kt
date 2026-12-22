package io.github.jacobpeterson.trimlab.ui.color

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberSavedColors(): SavedColorStore {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        val preferences = context.getSharedPreferences("colors", Context.MODE_PRIVATE)
        storedColors(
            read = { preferences.getString(it, null) },
            write = { key, text -> preferences.edit().putString(key, text).apply() },
        )
    }
}
