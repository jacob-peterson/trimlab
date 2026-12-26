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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.hasRail
import io.github.jacobpeterson.trimlab.model.lowerWall
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.toColor
import io.github.jacobpeterson.trimlab.ui.components.AppIcon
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
    val railed = design.hasRail()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (design.wallFinish.ownColor == null) {
            ColorPicker(if (railed) "Wall above rail" else "Wall color", design.wallColor, {
                onAction(EditorAction.SetColor(Surface.Wall, it))
            }, contentPadding = contentPadding)
        }
        WallFinishPicker(if (railed) "Finish above rail" else "Wall finish", design.wallFinish, design.wallColor, {
            onAction(EditorAction.SetWallFinish(it))
        }, contentPadding = contentPadding)
        if (!railed) return@Column
        val lower = design.lowerWall()
        val lowerFinish = lower?.finish ?: design.wallFinish
        if (lowerFinish.ownColor == null) {
            ColorPicker(
                "Wall below rail",
                lower?.color ?: design.wallColor,
                { onAction(EditorAction.SetColor(Surface.LowerWall, it)) },
                contentPadding = contentPadding,
            )
        }
        WallFinishPicker(
            "Finish below rail",
            lowerFinish,
            lower?.color ?: design.wallColor,
            { onAction(EditorAction.SetLowerWallFinish(it)) },
            contentPadding = contentPadding,
        )
    }
}

@Composable
fun ColorPicker(
    label: String,
    selected: Rgb?,
    onPick: (Rgb) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val store = LocalSavedColors.current
    val saved = store.colors
    var editing by remember { mutableStateOf<Editing?>(null) }
    var order by remember { mutableStateOf(store.recent) }
    val paintWith = { rgb: Rgb ->
        if (rgb != selected) {
            store.use(rgb)
            onPick(rgb)
        }
    }
    val custom = selected?.takeIf { (saved + BasicColors).none { paint -> paint.rgb == it } }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SwatchLabel(label, selected?.let { colorName(it, saved) }, Modifier.padding(contentPadding))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(contentPadding).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CustomSwatch(custom, onClick = { editing = Editing(selected ?: TrimLayer.DefaultColor) })
            (saved + BasicColors).byRecentUse(order).forEach { paint ->
                Swatch(
                    name = paint.name,
                    fill = Modifier.background(paint.rgb.toColor(), CircleShape),
                    selected = paint.rgb == selected,
                    clickLabel = "Paint",
                    onClick = { paintWith(paint.rgb) },
                    onEdit = { editing = Editing(paint.rgb, paint.name) }.takeIf { paint in saved },
                )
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
            if (open.name == null || open.rgb == selected) paintWith(rgb)
            order = store.recent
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
internal fun SwatchLabel(
    label: String,
    choice: String?,
    modifier: Modifier = Modifier,
) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    if (choice != null) {
        Text(
            choice,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Swatch(
    name: String,
    fill: Modifier,
    selected: Boolean,
    clickLabel: String,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .size(SwatchSize)
            .border(2.dp, if (selected) colors.primary else Color.Transparent, CircleShape)
            .padding(4.dp)
            .then(fill)
            .border(1.dp, colors.outline, CircleShape)
            .semantics {
                contentDescription = name
                this.selected = selected
            }.combinedClickable(
                role = Role.RadioButton,
                onClickLabel = clickLabel,
                onLongClickLabel = "Edit".takeIf { onEdit != null },
                onClick = onClick,
                onLongClick = onEdit,
            ),
    )
}

private val SwatchSize = 40.dp
private val PlusSize = 18.dp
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

@Preview
@Composable
private fun SwatchLabelPreview() = TrimLabPreview { SwatchLabel("Color", "Sage") }

@Preview
@Composable
private fun SwatchPreview() =
    TrimLabPreview {
        Swatch(
            name = "Sage",
            fill = Modifier.background(Rgb(0xB7C4A8).toColor(), CircleShape),
            selected = true,
            clickLabel = "Paint",
            onClick = {},
        )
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
