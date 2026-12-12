package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme

/**
 * The root of TrimLab's UI, shared by Android, iOS and the desktop window.
 *
 * A placeholder until the wall canvas lands.
 */
@Composable
fun App() {
    TrimLabTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "TrimLab",
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
        }
    }
}
