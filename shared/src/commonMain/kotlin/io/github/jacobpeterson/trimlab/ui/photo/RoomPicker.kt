package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.canvas.LocalPictureDispatcher
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlinx.coroutines.withContext

@Composable
internal fun RoomPicker(
    onRoom: (Room) -> Unit,
    modifier: Modifier = Modifier,
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Room.entries.chunked(ROOMS_ACROSS).forEach { rooms ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            rooms.forEach { RoomCard(it, onClick = { onRoom(it) }, Modifier.weight(1f)) }
            repeat(ROOMS_ACROSS - rooms.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun RoomCard(
    room: Room,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = Column(modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick)) {
    val dispatcher = LocalPictureDispatcher.current
    val thumbnail by produceState<ImageBitmap?>(null, room) { value = withContext(dispatcher) { room.thumbnail() } }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(THUMBNAIL_SHAPE)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        thumbnail?.let {
            Image(it, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
    Text(
        room.label,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
    )
}

private const val ROOMS_ACROSS = 3
private const val THUMBNAIL_SHAPE = 1.5f

@Preview(widthDp = 360)
@Composable
private fun RoomPickerPreview() = TrimLabPreview { RoomPicker(onRoom = {}) }

@Preview(widthDp = 120)
@Composable
private fun RoomCardPreview() = TrimLabPreview { RoomCard(Room.STUDIO, onClick = {}) }
