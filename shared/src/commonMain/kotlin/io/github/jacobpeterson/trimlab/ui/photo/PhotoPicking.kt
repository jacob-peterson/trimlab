package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.Preview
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
    take: () -> Unit,
    choose: () -> Unit,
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
        text = { Text("Stand back so the whole wall is in the photo, down to the floor and up to the ceiling.") },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = closing(take)) { Text("Take a photo") }
                TextButton(onClick = closing(choose)) { Text("Choose a photo") }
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

@Preview(widthDp = 400, heightDp = 400)
@Composable
private fun PhotoPickingDialogPreview() = TrimLabPreview { PhotoPickingDialog(take = {}, choose = {}, onDismiss = {}) }

@Preview(widthDp = 400, heightDp = 400)
@Composable
private fun CameraBlockedDialogPreview() = TrimLabPreview { CameraBlockedDialog(openSettings = {}, onDismiss = {}) }
