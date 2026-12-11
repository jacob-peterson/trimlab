package io.github.jacobpeterson.trimlab

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.jacobpeterson.trimlab.ui.App

/**
 * A desktop window for building the UI with Compose Hot Reload.
 * It is a development tool, not a shipped app.
 */
fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "TrimLab",
        state = rememberWindowState(width = 420.dp, height = 860.dp),
    ) {
        App()
    }
}
