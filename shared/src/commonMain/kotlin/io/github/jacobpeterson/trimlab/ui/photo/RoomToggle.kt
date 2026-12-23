package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
            TextButton(onClick = onCorners) { Text(ADJUST_CORNERS) }
            Spacer(Modifier.weight(1f))
            if (onShare != null) IconButton(onClick = onShare) { AppIcon(AppIcon.SHARE, SHARE_PHOTO) }
        }
    }
}

internal const val SEE_IN_ROOM = "See it in my room"
internal const val ADJUST_CORNERS = "Adjust corners"
internal const val SHARE_PHOTO = "Share the photo"
internal val RoomToggleHeight = 48.dp

@Preview(widthDp = 400)
@Composable
private fun RoomToggleOffPreview() = TrimLabPreview { RoomToggle(false, onToggle = {}, onCorners = {}, onShare = {}) }

@Preview(widthDp = 400)
@Composable
private fun RoomToggleOnPreview() = TrimLabPreview { RoomToggle(true, onToggle = {}, onCorners = {}, onShare = {}) }
