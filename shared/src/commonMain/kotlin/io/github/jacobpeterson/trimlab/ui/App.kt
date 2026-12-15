package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.jacobpeterson.trimlab.editor.WallEditorViewModel
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabTheme

@Composable
fun App() {
    val viewModel = viewModel { WallEditorViewModel(SampleDesigns.chairRailWall) }
    val state by viewModel.editor.state.collectAsStateWithLifecycle()

    TrimLabTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "TrimLab",
                    style = MaterialTheme.typography.headlineLarge,
                )
                WallCanvas(
                    design = state.design,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
    }
}
