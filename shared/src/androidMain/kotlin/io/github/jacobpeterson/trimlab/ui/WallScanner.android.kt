package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.ar.core.Config
import com.google.ar.core.TrackingFailureReason
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.measure.ScanResult
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import io.github.sceneview.ar.ARSceneView

@Composable
internal actual fun ARWallScanner(
    onResult: (ScanResult) -> Unit,
    modifier: Modifier,
) {
    var trouble by remember { mutableStateOf<TrackingFailureReason?>(null) }

    Box(modifier) {
        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL,
            onTrackingFailureChanged = { trouble = it?.takeIf { reason -> reason != TrackingFailureReason.NONE } },
            onSessionFailed = { onResult(ScanResult.Failed(ScanFailure.AR_UNAVAILABLE)) },
        )
        ScannerControls(
            prompt = trouble?.prompt ?: "Move your phone slowly across the wall",
            onCancel = { onResult(ScanResult.Cancelled) },
        )
    }
}

@Composable
private fun ScannerControls(
    prompt: String,
    onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = PROMPT_ALPHA),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                prompt,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        ) {
            FilledTonalButton(onClick = onCancel) { Text("Cancel") }
        }
    }
}

private val TrackingFailureReason.prompt: String
    get() =
        when (this) {
            TrackingFailureReason.INSUFFICIENT_LIGHT -> "Turn on a light so the camera can see the wall"
            TrackingFailureReason.EXCESSIVE_MOTION -> "Move your phone more slowly"
            TrackingFailureReason.INSUFFICIENT_FEATURES -> "Point at a part of the wall with some detail"
            TrackingFailureReason.CAMERA_UNAVAILABLE -> "Another app is using the camera"
            TrackingFailureReason.NONE, TrackingFailureReason.BAD_STATE -> "Hold still for a moment"
        }

private const val PROMPT_ALPHA = 0.85f

@Preview(widthDp = 400, heightDp = 800)
@Composable
private fun ScannerControlsPreview() =
    TrimLabPreview {
        Box(Modifier.fillMaxSize()) {
            ScannerControls(prompt = "Move your phone slowly across the wall", onCancel = {})
        }
    }
