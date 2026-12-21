package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun DragHint(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier
            .testTag(DRAG_HINT)
            .shadow(4.dp, shape)
            .background(MaterialTheme.colorScheme.inverseSurface, shape)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Drag a dot on the wall to resize",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.inverseOnSurface,
        )
        TextButton(onClick = onDismiss) {
            Text("Got it", color = MaterialTheme.colorScheme.inversePrimary)
        }
    }
}

internal const val DRAG_HINT = "drag-hint"

@Preview(widthDp = 360)
@Composable
private fun DragHintPreview() =
    TrimLabPreview {
        DragHint(onDismiss = {}, modifier = Modifier.padding(16.dp))
    }
