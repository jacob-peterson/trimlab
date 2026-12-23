package io.github.jacobpeterson.trimlab.ui.photo

import androidx.compose.runtime.Composable
import java.awt.FileDialog
import java.awt.Frame

@Composable
internal actual fun rememberPhotoPicking(
    onPhoto: (ByteArray) -> Unit,
    onCameraBlocked: () -> Unit,
): PhotoPicking =
    PhotoPicking(
        take = null,
        choose = {
            val dialog = FileDialog(null as Frame?, "Photo of the wall", FileDialog.LOAD).apply { isVisible = true }
            dialog.files.firstOrNull()?.let { onPhoto(it.readBytes()) }
        },
    )
