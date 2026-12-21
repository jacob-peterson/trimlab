package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.Composable
import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.data.trimLabDesigns

@Composable
internal actual fun rememberDesignStore(): DesignStore = trimLabDesigns
