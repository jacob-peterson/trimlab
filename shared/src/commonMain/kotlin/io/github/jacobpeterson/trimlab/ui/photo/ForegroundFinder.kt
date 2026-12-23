package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable

fun interface ForegroundFinder {
    suspend fun find(photo: ByteArray): ByteArray?
}

@Composable
internal expect fun rememberForegroundFinder(): ForegroundFinder?
