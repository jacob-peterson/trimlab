package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.components.AppIcon
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun EmptyWallInvite(
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 3.dp,
    ) {
        Column(
            Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("A blank wall", style = MaterialTheme.typography.titleMedium)
            Text(
                "Pick a style, or add trim, a door, a window or an outlet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onAdd) { AddLabel() }
        }
    }
}

@Composable
private fun AddLabel() {
    AppIcon(AppIcon.ADD, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Add trim or an opening")
}

@Preview
@Composable
private fun AddLabelPreview() = TrimLabPreview { Button(onClick = {}) { AddLabel() } }

@Preview(widthDp = 360)
@Composable
private fun EmptyWallInvitePreview() =
    TrimLabPreview {
        EmptyWallInvite(onAdd = {}, modifier = Modifier.padding(24.dp))
    }
