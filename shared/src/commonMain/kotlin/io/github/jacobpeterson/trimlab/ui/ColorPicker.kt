package io.github.jacobpeterson.trimlab.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.hasRail
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

data class PaintColor(
    val name: String,
    val rgb: Rgb,
)

val BasicColors: List<PaintColor> =
    listOf(
        PaintColor("Warm white", TrimLayer.DefaultColor),
        PaintColor("Greige", WallDesign.DefaultWallColor),
        PaintColor("Cream", Rgb(0xF3E9D2)),
        PaintColor("Pale grey", Rgb(0xD9D9D6)),
        PaintColor("Sage", Rgb(0xB7C4A8)),
        PaintColor("Dusty blue", Rgb(0x9FB3C8)),
        PaintColor("Clay", Rgb(0xC9A38A)),
        PaintColor("Forest", Rgb(0x3E5641)),
        PaintColor("Navy", Rgb(0x2C3A4F)),
        PaintColor("Charcoal", Rgb(0x3B3B3B)),
    )

@Composable
fun WallColorPicker(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val design = state.design
    if (!design.hasRail()) {
        ColorPicker(
            "Wall color",
            design.wallColor,
            { onAction(EditorAction.SetWallColor(it)) },
            modifier,
            contentPadding,
        )
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ColorPicker("Wall above rail", design.wallColor, {
            onAction(EditorAction.SetWallColor(it))
        }, contentPadding = contentPadding)
        ColorPicker(
            "Wall below rail",
            design.lowerWallColor ?: design.wallColor,
            { onAction(EditorAction.SetLowerWallColor(it)) },
            contentPadding = contentPadding,
        )
    }
}

@Composable
fun ColorPicker(
    label: String,
    selected: Rgb,
    onPick: (Rgb) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(contentPadding))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(contentPadding).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicColors.forEach { paint ->
                Swatch(paint, paint.rgb == selected) { if (paint.rgb != selected) onPick(paint.rgb) }
            }
        }
    }
}

@Composable
private fun Swatch(
    paint: PaintColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(SwatchSize)
            .border(2.dp, if (selected) colors.primary else Color.Transparent, CircleShape)
            .padding(4.dp)
            .background(paint.rgb.toColor(), CircleShape)
            .border(1.dp, colors.outline, CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = paint.name },
    )
}

private val SwatchSize = 40.dp

@Preview(widthDp = 400)
@Composable
private fun WallColorPickerPreview() =
    TrimLabPreview {
        WallColorPicker(SampleDesigns.state(SampleDesigns.emptyWall), onAction = {
        }, contentPadding = PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 400)
@Composable
private fun TwoToneWallColorPickerPreview() =
    TrimLabPreview {
        WallColorPicker(
            SampleDesigns.state(SampleDesigns.chairRailWall.copy(lowerWallColor = Rgb(0x2C3A4F))),
            onAction = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 400)
@Composable
private fun ColorPickerPreview() =
    TrimLabPreview {
        ColorPicker("Color", BasicColors[7].rgb, onPick = {}, contentPadding = PaddingValues(horizontal = 16.dp))
    }
