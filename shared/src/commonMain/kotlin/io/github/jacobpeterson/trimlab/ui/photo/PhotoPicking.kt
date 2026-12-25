package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

class PhotoPicking(
    val take: (() -> Unit)?,
    val choose: () -> Unit,
)

@Composable
internal expect fun rememberPhotoPicking(
    onPhoto: (ByteArray) -> Unit,
    onCameraBlocked: () -> Unit,
): PhotoPicking

@Composable
internal fun PhotoPickingDialog(
    picking: PhotoPicking,
    onRoom: (Room) -> Unit,
    onDismiss: () -> Unit,
) {
    fun closing(action: () -> Unit) =
        {
            onDismiss()
            action()
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Photo of the wall") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Stand back so the whole wall is in the photo, down to the floor and up to the ceiling.")
                Text(PICK_A_ROOM, style = MaterialTheme.typography.titleSmall)
                RoomPicker(onRoom = { closing { onRoom(it) }() })
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                picking.take?.let { TextButton(onClick = closing(it)) { Text("Take a photo") } }
                TextButton(onClick = closing(picking.choose)) { Text("Choose a photo") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
internal fun CameraBlockedDialog(
    openSettings: (() -> Unit)?,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Camera access is off") },
    text = { Text("Turn it on in Settings to take a photo, or choose one you already have.") },
    confirmButton = {
        if (openSettings != null) {
            TextButton(onClick = {
                onDismiss()
                openSettings()
            }) { Text("Open settings") }
        }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
)

internal const val PICK_A_ROOM = "Or pick a room"

@Preview(widthDp = 400, heightDp = 600)
@Composable
private fun PhotoPickingDialogPreview() =
    TrimLabPreview { PhotoPickingDialog(PhotoPicking(take = {}, choose = {}), onRoom = {}, onDismiss = {}) }

@Preview(widthDp = 400, heightDp = 400)
@Composable
private fun CameraBlockedDialogPreview() = TrimLabPreview { CameraBlockedDialog(openSettings = {}, onDismiss = {}) }
