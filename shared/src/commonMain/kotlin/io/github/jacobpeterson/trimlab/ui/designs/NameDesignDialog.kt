package io.github.jacobpeterson.trimlab.ui.designs

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import io.github.jacobpeterson.trimlab.ui.format.cleanName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun NameDesignDialog(
    title: String,
    confirm: String,
    onDismiss: () -> Unit,
    initialName: String = "",
    onName: (String) -> Unit,
) {
    var typed by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialName, TextRange(0, initialName.length)))
    }
    val name = typed.text.trim()
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it.copy(text = cleanName(it.text)) },
                label = { Text("Name") },
                singleLine = true,
                keyboardOptions = NameKeyboard,
                keyboardActions = KeyboardActions(onDone = { if (name.isNotEmpty()) onName(name) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag(DESIGN_NAME_FIELD),
            )
        },
        confirmButton = {
            TextButton(onClick = { onName(name) }, enabled = name.isNotEmpty()) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun NewDesignDialog(
    onDismiss: () -> Unit,
    onName: (String) -> Unit,
) = NameDesignDialog("New design", "Create", onDismiss, onName = onName)

internal const val DESIGN_NAME_FIELD = "design-name"

private val NameKeyboard =
    KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done)

@Preview(widthDp = 400, heightDp = 400)
@Composable
private fun NameDesignDialogPreview() =
    TrimLabPreview {
        NameDesignDialog("Name this design", "Save", onDismiss = {}, initialName = "Dining room", onName = {})
    }

@Preview(widthDp = 400, heightDp = 400)
@Composable
private fun NewDesignDialogPreview() = TrimLabPreview { NewDesignDialog(onDismiss = {}, onName = {}) }
