package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun RoomToggle(
    inRoom: Boolean,
    onToggle: (Boolean) -> Unit,
    onCorners: () -> Unit,
    onForeground: () -> Unit,
    onShare: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().height(RoomToggleHeight),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(selected = inRoom, onClick = { onToggle(!inRoom) }, label = { Text(SEE_IN_ROOM) })
        if (inRoom) {
            AdjustMenu(onCorners, onForeground)
            Spacer(Modifier.weight(1f))
            if (onShare != null) IconButton(onClick = onShare) { AppIcon(AppIcon.SHARE, SHARE_PHOTO) }
        }
    }
}

@Composable
private fun AdjustMenu(
    onCorners: () -> Unit,
    onForeground: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }

    @Composable
    fun item(
        label: String,
        onClick: () -> Unit,
    ) = DropdownMenuItem(
        text = { Text(label) },
        onClick = {
            open = false
            onClick()
        },
    )
    Box {
        TextButton(onClick = { open = true }) { Text(ADJUST) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            item(WALL_CORNERS, onCorners)
            item(IN_FRONT, onForeground)
        }
    }
}

internal const val SEE_IN_ROOM = "See it in my room"
internal const val ADJUST = "Adjust"
internal const val WALL_CORNERS = "The wall's corners"
internal const val IN_FRONT = "What stands in front"
internal const val SHARE_PHOTO = "Share the photo"
internal val RoomToggleHeight = 48.dp

@Preview(widthDp = 400)
@Composable
private fun RoomToggleOffPreview() =
    TrimLabPreview {
        RoomToggle(false, onToggle = {}, onCorners = {}, onForeground = {}, onShare = {})
    }

@Preview(widthDp = 400)
@Composable
private fun RoomToggleOnPreview() =
    TrimLabPreview {
        RoomToggle(true, onToggle = {}, onCorners = {}, onForeground = {}, onShare = {})
    }
