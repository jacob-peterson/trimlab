package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.hasRail
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

data class PaintColor(
    val name: String,
    val rgb: Rgb,
)

private val Neutrals =
    listOf(
        PaintColor("Warm white", TrimLayer.DefaultColor),
        PaintColor("Greige", WallDesign.DefaultWallColor),
        PaintColor("Pale grey", Rgb(0xD9D9D6)),
        PaintColor("Charcoal", Rgb(0x3B3B3B)),
    )

private val WarmColors =
    listOf(
        PaintColor("Cream", Rgb(0xF3E9D2)),
        PaintColor("Blush", Rgb(0xF6E8E2)),
        PaintColor("Clay", Rgb(0xC9A38A)),
    )

private val Greens =
    listOf(
        PaintColor("Sage", Rgb(0xB7C4A8)),
        PaintColor("Forest", Rgb(0x3E5641)),
    )

private val Blues =
    listOf(
        PaintColor("Dusty blue", Rgb(0x9FB3C8)),
        PaintColor("Navy", Rgb(0x2C3A4F)),
    )

private val MoodyColors =
    listOf(
        PaintColor("Burgundy", Rgb(0x5F3D3F)),
        PaintColor("Chocolate", Rgb(0x3C2D2B)),
        PaintColor("Stormy", Rgb(0x444C57)),
    )

val BasicColors: List<PaintColor> = Neutrals + WarmColors + Greens + Blues + MoodyColors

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
    val store = LocalSavedColors.current
    val saved = store.colors
    var editing by remember { mutableStateOf<Editing?>(null) }
    val custom = (saved + BasicColors).none { it.rgb == selected }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.padding(contentPadding), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                colorName(selected, saved),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(contentPadding).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CustomSwatch(selected.takeIf { custom }, onClick = { editing = Editing(selected) })
            saved.forEach { paint ->
                SavedSwatch(
                    paint,
                    paint.rgb == selected,
                    onClick = { if (paint.rgb != selected) onPick(paint.rgb) },
                    onLongClick = { editing = Editing(paint.rgb, paint.name) },
                )
            }
            BasicColors.forEach { paint ->
                Swatch(paint, paint.rgb == selected) { if (paint.rgb != selected) onPick(paint.rgb) }
            }
        }
    }
    editing?.let { open ->
        ColorPickerDialog(
            initial = open.rgb,
            initialName = open.name.orEmpty(),
            onDismiss = { editing = null },
            onDelete =
                open.name?.let { name ->
                    {
                        store.delete(name)
                        editing = null
                    }
                },
        ) { rgb, name ->
            editing = null
            if (name.isNotBlank()) store.save(PaintColor(name.trim(), rgb), replacing = open.name)
            if (rgb != selected && (open.name == null || open.rgb == selected)) onPick(rgb)
        }
    }
}

private data class Editing(
    val rgb: Rgb,
    val name: String? = null,
)

internal fun colorName(
    rgb: Rgb,
    saved: List<PaintColor>,
): String = (saved + BasicColors).firstOrNull { it.rgb == rgb }?.name ?: rgb.hexText

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedSwatch(
    paint: PaintColor,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        Modifier
            .widthIn(min = MinSavedSwatchWidth, max = MaxSavedSwatchWidth)
            .semantics(mergeDescendants = true) { this.selected = selected }
            .combinedClickable(
                role = Role.RadioButton,
                onClickLabel = "Paint",
                onLongClickLabel = "Edit",
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SwatchCircle(paint.rgb, selected)
        Text(
            paint.name,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CustomSwatch(
    custom: Rgb?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(SwatchSize)
            .border(2.dp, if (custom != null) colors.primary else Color.Transparent, CircleShape)
            .padding(4.dp)
            .background(Brush.sweepGradient(ColorWheel), CircleShape)
            .padding(5.dp)
            .background(custom?.toColor() ?: colors.surface, CircleShape)
            .selectable(selected = custom != null, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "Custom color" },
        contentAlignment = Alignment.Center,
    ) {
        if (custom == null) AppIcon(AppIcon.ADD, contentDescription = null, Modifier.size(PlusSize), colors.onSurface)
    }
}

@Composable
private fun Swatch(
    paint: PaintColor,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SwatchCircle(
        paint.rgb,
        selected,
        Modifier
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = paint.name },
    )
}

@Composable
private fun SwatchCircle(
    rgb: Rgb,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(SwatchSize)
            .border(2.dp, if (selected) colors.primary else Color.Transparent, CircleShape)
            .padding(4.dp)
            .background(rgb.toColor(), CircleShape)
            .border(1.dp, colors.outline, CircleShape)
            .then(modifier),
    )
}

private val SwatchSize = 40.dp
private val PlusSize = 18.dp
private val MinSavedSwatchWidth = 64.dp
private val MaxSavedSwatchWidth = 120.dp
private val ColorWheel = (0..6).map { Hsv(it * 60f, 0.8f, 0.95f).toRgb().toColor() }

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

@Preview(widthDp = 400)
@Composable
private fun SavedColorPickerPreview() =
    TrimLabPreview {
        val saved = SavedColors(listOf(PaintColor("Hallway", Rgb(0x8A9A7B)), PaintColor("Front door", Rgb(0x7A2E2E))))
        CompositionLocalProvider(LocalSavedColors provides saved) {
            ColorPicker("Color", Rgb(0x8A9A7B), onPick = {}, contentPadding = PaddingValues(horizontal = 16.dp))
        }
    }
