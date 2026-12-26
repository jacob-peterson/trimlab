package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.ui.canvas.toColor
import io.github.jacobpeterson.trimlab.ui.format.cleanName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun ColorPickerDialog(
    initial: Rgb,
    onDismiss: () -> Unit,
    initialName: String = "",
    onDelete: (() -> Unit)? = null,
    onPick: (Rgb, String) -> Unit,
) {
    var hsv by remember { mutableStateOf(initial.toHsv()) }
    var hexInput by remember { mutableStateOf(initial.hexText) }
    var name by remember { mutableStateOf(initialName) }
    val choose = { picked: Hsv ->
        hsv = picked
        hexInput = picked.toRgb().hexText
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (onDelete == null) "Custom color" else "Edit color") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SaturationValueSquare(hsv, choose)
                HueStrip(hsv, choose)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OldAndNew(initial, hsv.toRgb())
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { typed ->
                            hexInput = typed
                            parseHex(typed)?.let { hsv = it.toHsv() }
                        },
                        label = { Text("Hex") },
                        isError = parseHex(hexInput) == null,
                        singleLine = true,
                        keyboardOptions = HexKeyboard,
                        modifier = Modifier.weight(1f).testTag(HEX_FIELD),
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = cleanName(it) },
                    label = { Text("Name") },
                    supportingText = { if (name.isBlank()) Text("Name a color to save it") },
                    singleLine = true,
                    keyboardOptions = NameKeyboard,
                    modifier = Modifier.fillMaxWidth().testTag(NAME_FIELD),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(hsv.toRgb(), name) }) { Text(if (name.isBlank()) "Use" else "Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Delete") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@Composable
private fun SaturationValueSquare(
    hsv: Hsv,
    onChange: (Hsv) -> Unit,
) {
    val current by rememberUpdatedState(hsv)
    val change by rememberUpdatedState(onChange)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(SQUARE_ASPECT)
            .clip(PickerShape)
            .semantics { contentDescription = "Saturation and brightness" }
            .pointerInput(Unit) {
                dragAcross { position ->
                    change(
                        current.copy(
                            saturation = (position.x / size.width).coerceIn(0f, 1f),
                            value = 1 - (position.y / size.height).coerceIn(0f, 1f),
                        ),
                    )
                }
            }.drawWithContent {
                drawRect(Hsv(hsv.hue, 1f, 1f).toRgb().toColor())
                drawRect(Brush.horizontalGradient(listOf(Color.White, Color.Transparent)))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                drawThumb(Offset(hsv.saturation * size.width, (1 - hsv.value) * size.height), hsv.toRgb().toColor())
            },
    )
}

@Composable
private fun HueStrip(
    hsv: Hsv,
    onChange: (Hsv) -> Unit,
) {
    val current by rememberUpdatedState(hsv)
    val change by rememberUpdatedState(onChange)
    Box(
        Modifier
            .fillMaxWidth()
            .height(HueStripHeight)
            .clip(PickerShape)
            .semantics {
                contentDescription = "Hue"
                progressBarRangeInfo = ProgressBarRangeInfo(hsv.hue, 0f..FULL_TURN)
                setProgress { hue ->
                    change(current.copy(hue = hue.coerceIn(0f, FULL_TURN)))
                    true
                }
            }.pointerInput(Unit) {
                dragAcross { position ->
                    change(current.copy(hue = (position.x / size.width).coerceIn(0f, 1f) * FULL_TURN))
                }
            }.drawWithContent {
                drawRect(Brush.horizontalGradient(HueStops))
                val pure = Hsv(hsv.hue, 1f, 1f).toRgb().toColor()
                drawThumb(Offset(hsv.hue / FULL_TURN * size.width, size.height / 2), pure)
            },
    )
}

@Composable
private fun OldAndNew(
    old: Rgb,
    new: Rgb,
) {
    Row(
        Modifier
            .size(width = OldAndNewWidth, height = OldAndNewHeight)
            .clip(PickerShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, PickerShape),
    ) {
        Box(Modifier.weight(1f).height(OldAndNewHeight).background(old.toColor()))
        Box(Modifier.weight(1f).height(OldAndNewHeight).background(new.toColor()))
    }
}

private suspend fun PointerInputScope.dragAcross(onMove: (Offset) -> Unit) =
    awaitEachGesture {
        val down = awaitFirstDown()
        onMove(down.position)
        down.consume()
        drag(down.id) { change ->
            onMove(change.position)
            change.consume()
        }
    }

private fun DrawScope.drawThumb(
    center: Offset,
    fill: Color,
) {
    val radius = ThumbRadius.toPx()
    drawCircle(fill, radius, center)
    drawCircle(Color.White, radius, center, style = Stroke(ThumbStroke.toPx()))
    drawCircle(ThumbShadow, radius + ThumbStroke.toPx(), center, style = Stroke(1.dp.toPx()))
}

internal const val HEX_FIELD = "hex"
internal const val NAME_FIELD = "name"

private const val FULL_TURN = 360f
private const val SQUARE_ASPECT = 1.4f
private val HueStops = (0..6).map { Hsv(it * FULL_TURN / 6, 1f, 1f).toRgb().toColor() }
private val PickerShape = RoundedCornerShape(8.dp)
private val HueStripHeight = 28.dp
private val ThumbRadius = 10.dp
private val ThumbStroke = 3.dp
private val ThumbShadow = Color.Black.copy(alpha = 0.3f)
private val NameKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
private val HexKeyboard =
    KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii)
private val OldAndNewWidth = 72.dp
private val OldAndNewHeight = 48.dp

@Preview(widthDp = 400, heightDp = 640)
@Composable
private fun ColorPickerDialogPreview() =
    TrimLabPreview {
        ColorPickerDialog(Rgb(0xB7C4A8), onDismiss = {}, onPick = { _, _ -> })
    }

@Preview(widthDp = 400, heightDp = 720)
@Composable
private fun EditColorDialogPreview() =
    TrimLabPreview {
        ColorPickerDialog(Rgb(0x8A9A7B), onDismiss = {}, initialName = "Hallway", onDelete = {}, onPick = { _, _ -> })
    }
