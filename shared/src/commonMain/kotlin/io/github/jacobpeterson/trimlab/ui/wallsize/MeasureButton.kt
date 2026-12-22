package io.github.jacobpeterson.trimlab.ui.wallsize

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

internal const val MEASURE_WITH_CAMERA = "Measure with the camera"

@Composable
internal fun MeasureButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(onClick = onClick, modifier = modifier) {
        AppIcon(AppIcon.MEASURE, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(MEASURE_WITH_CAMERA)
    }
}

@Preview
@Composable
private fun MeasureButtonPreview() = TrimLabPreview { MeasureButton(onClick = {}, Modifier.padding(16.dp)) }
