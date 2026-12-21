package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.trimLabDesigns

@Composable
internal actual fun rememberDesignStore(): DesignStore = trimLabDesigns(LocalContext.current)
