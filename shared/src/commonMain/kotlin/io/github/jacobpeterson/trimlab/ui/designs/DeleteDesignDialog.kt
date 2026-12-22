package io.github.jacobpeterson.trimlab.ui.designs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun DeleteDesignDialog(
    name: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete $name?") },
        text = { Text("This can't be undone.") },
        confirmButton = {
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Preview(widthDp = 400, heightDp = 400)
@Composable
private fun DeleteDesignDialogPreview() =
    TrimLabPreview { DeleteDesignDialog("Dining room", onDismiss = {}, onDelete = {}) }
