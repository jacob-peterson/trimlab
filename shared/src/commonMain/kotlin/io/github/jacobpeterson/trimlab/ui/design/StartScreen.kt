package io.github.jacobpeterson.trimlab.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.components.AppIcon
import io.github.jacobpeterson.trimlab.ui.components.bottomInsetPadding
import io.github.jacobpeterson.trimlab.ui.photo.PICK_A_ROOM
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.Room
import io.github.jacobpeterson.trimlab.ui.photo.RoomPicker
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun StartScreen(
    picking: PhotoPicking,
    onRoom: (Room) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.verticalScroll(rememberScrollState()).bottomInsetPadding().padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        AppIcon(AppIcon.PHOTO, contentDescription = null, modifier = Modifier.size(72.dp), tint = colors.primary)
        Text(START, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            "Take a photo and design the trim right on it. " +
                "Stand back so the whole wall is in view, down to the floor and up to the ceiling.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = ButtonWidth),
        )
        Spacer(Modifier.height(8.dp))
        val wide = Modifier.widthIn(max = ButtonWidth).fillMaxWidth()
        if (picking.take == null) {
            Button(onClick = picking.choose, modifier = wide) { Text("Choose a photo") }
        } else {
            Button(onClick = picking.take, modifier = wide) {
                AppIcon(AppIcon.PHOTO, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Take a photo")
            }
            OutlinedButton(onClick = picking.choose, modifier = wide) { Text("Choose a photo") }
        }
        Text(
            PICK_A_ROOM,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 12.dp),
        )
        RoomPicker(onRoom, wide)
    }
}

internal const val START = "Start with your wall"

private val ButtonWidth = 360.dp

@Preview(widthDp = 400, heightDp = 760)
@Composable
private fun StartScreenPreview() =
    TrimLabPreview {
        StartScreen(
            PhotoPicking(take = {}, choose = {}),
            onRoom = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
