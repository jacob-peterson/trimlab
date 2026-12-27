package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.hasRail
import io.github.jacobpeterson.trimlab.model.measurementsOf
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.BeadBoard
import io.github.jacobpeterson.trimlab.model.trim.BoardAndBatten
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.GridPanel
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.WainscotSpec
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.toColor
import io.github.jacobpeterson.trimlab.ui.components.AppIcon
import io.github.jacobpeterson.trimlab.ui.components.LayerRow
import io.github.jacobpeterson.trimlab.ui.components.RowInset
import io.github.jacobpeterson.trimlab.ui.components.plusHorizontal
import io.github.jacobpeterson.trimlab.ui.format.displayName
import io.github.jacobpeterson.trimlab.ui.format.nameOf
import io.github.jacobpeterson.trimlab.ui.format.rememberFormat
import io.github.jacobpeterson.trimlab.ui.format.sizeName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun LayerPanel(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    onEditMeasurement: (LayerId, Measurement) -> Unit = { _, _ -> },
    onTouchSetting: (Measurement?) -> Unit = {},
    onDeleted: (String) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(),
    inRoom: Boolean = false,
) {
    val layers = state.design.layers
    val inset = contentPadding.plusHorizontal(RowInset)
    val format = rememberFormat(state.design.units)
    Column(modifier.selectableGroup()) {
        if (layers.isEmpty() && state.design.openings.isEmpty()) {
            Text(
                "No trim or openings yet",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(inset).padding(vertical = 12.dp),
            )
        }
        layers.asReversed().forEach { layer ->
            key(layer.id) {
                val selected = layer.id == state.selection
                val name = layers.nameOf(layer)
                val delete = {
                    onAction(EditorAction.DeleteLayer(layer.id))
                    onDeleted(name)
                }
                DeletableLayer(name, delete, contentPadding) {
                    LayerRow(
                        swatch = listOf(layer.color.toColor()),
                        name = name,
                        summary = layer.summary(state, format),
                        selected = selected,
                        inset = inset,
                        onClick = { onAction(EditorAction.Select(if (selected) null else layer.id)) },
                        overPhoto = layer.overPhoto.takeIf { inRoom },
                        onOverPhoto = { onAction(EditorAction.SetOverPhoto(Surface.Layer(layer.id), it)) },
                    )
                    AnimatedVisibility(visible = selected) {
                        LayerSettings(
                            state,
                            layer,
                            onAction,
                            onEditMeasurement,
                            delete,
                            Modifier.padding(bottom = 12.dp),
                            inset,
                            onTouchSetting,
                        )
                    }
                }
            }
        }
        state.design.openings.forEach { opening ->
            key(opening.id) {
                val selected = opening.id == state.selectedOpening
                val name = state.design.nameOf(opening.id)
                val delete = {
                    onAction(EditorAction.DeleteOpening(opening.id))
                    onDeleted(name)
                }
                DeletableLayer(name, delete, contentPadding) {
                    LayerRow(
                        swatch = listOf(opening.shownColor.toColor()),
                        name = name,
                        summary = "${opening.width.format(format)} × ${opening.height.format(format)}",
                        selected = selected,
                        inset = inset,
                        onClick = { onAction(EditorAction.SelectOpening(if (selected) null else opening.id)) },
                        overPhoto = opening.overPhoto.takeIf { inRoom && opening.kind != OpeningKind.DOORWAY },
                        onOverPhoto = { onAction(EditorAction.SetOverPhoto(Surface.Opening(opening.id), it)) },
                    )
                    AnimatedVisibility(visible = selected) {
                        OpeningSettings(state, opening, onAction, delete, Modifier.padding(bottom = 12.dp), inset)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeletableLayer(
    name: String,
    onDelete: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    SwipeToDismissBox(
        state = rememberSwipeToDismissBoxState(),
        backgroundContent = { DeleteBackground(contentPadding) },
        modifier =
            modifier.padding(vertical = 2.dp).semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction("Delete ${name.lowercase()}") {
                            onDelete()
                            true
                        },
                    )
            },
        enableDismissFromStartToEnd = false,
        onDismiss = { onDelete() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer),
            content = content,
        )
    }
}

@Composable
private fun RowScope.DeleteBackground(contentPadding: PaddingValues) {
    Row(
        Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(12.dp))
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            AppIcon.DELETE,
            contentDescription = null,
            modifier = Modifier,
            tint = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

internal fun TrimLayer.summary(
    state: EditorState,
    format: MeasurementFormat,
): String =
    when (val spec = spec) {
        is Baseboard -> "${spec.height.format(format)} tall"
        is ChairRail -> "${spec.railHeight.format(format)} rail at ${spec.centerHeight.format(format)}"
        is Crown -> "${spec.drop.format(format)} drop"
        is Casing -> "${spec.width.format(format)} wide"
        is Mantel -> "${spec.style.displayName}, ${spec.shelfDepth.format(format)} deep"
        is Shelves -> "${count(spec.count, "shelf", "shelves")}, ${spec.width.format(format)} wide"
        is BuiltIn -> "${spec.style.contents}, ${spec.width.format(format)} wide"
        is Television -> "${spec.sizeName} screen, ${spec.width.format(format)} wide"
        is Speakers -> spec.contents(format)
        is WallArt -> spec.contents(spec.picture.displayName, format)
        is Mirror -> spec.contents(spec.shape.displayName, format)
        is Sconces -> spec.contents(format)
        is Vase -> "${spec.style.displayName}, ${spec.stems.displayName.lowercase()}"
        is PanelSpec -> spec.contents(state, id) + whereabouts(spec, state, format)
    }

private fun HungSpec.contents(
    name: String,
    format: MeasurementFormat,
): String {
    val size = "${frameWidth.format(format)} × ${frameHeight.format(format)}"
    val number = arrangement.columns * arrangement.rows
    return if (number ==
        1
    ) {
        "$name, $size"
    } else {
        "$number × ${name.lowercase()}, $size each"
    }
}

private fun Sconces.contents(format: MeasurementFormat): String =
    if (isPair) "${style.displayName}, ${gap.format(format)} apart" else "${style.displayName}, one"

private fun Speakers.contents(format: MeasurementFormat): String =
    if (isPair) {
        "${style.displayName}, ${gap.format(format)} apart"
    } else {
        "${style.displayName}, ${width.format(format)} wide"
    }

private val BuiltInStyle.contents: String
    get() =
        when (this) {
            BuiltInStyle.SHELVES_OVER_CABINETS -> "Shelves over cabinets"
            BuiltInStyle.CABINETS -> "Cabinets"
            BuiltInStyle.BOOKCASE -> "Shelves"
        }

private fun PanelSpec.contents(
    state: EditorState,
    layer: LayerId,
): String {
    val width = state.design.wall.width
    val pieces = state.scene.pieces.count { it.layer == layer }
    return when (this) {
        is PictureFrame -> countOfBoxes() + if (rows > 1) " in $rows rows" else ""
        is BoardAndBatten -> count(battenCountIn(width), "batten", "battens")
        is Shiplap -> count(pieces, "board", "boards")
        is BeadBoard -> count(pieces - 1, "board", "boards")
        is Slats -> count(slatCountIn(width), "slat", "slats")
        is GridPanel -> "${spacesBetween(battenCountIn(width))} × ${spacesBetween(railCountIn(heightOn(state)))} panels"
    }
}

private fun PictureFrame.countOfBoxes(): String =
    if (innerBoxGap == null) count(boxCount, "box", "boxes") else count(boxCount, "double box", "double boxes")

private fun spacesBetween(pieces: Int): Int = (pieces - 1).coerceAtLeast(0)

private fun PanelSpec.heightOn(state: EditorState): Length =
    state.design.spanOf(this)?.let { it.endInclusive - it.start } ?: Length.Zero

private fun TrimLayer.whereabouts(
    spec: PanelSpec,
    state: EditorState,
    format: MeasurementFormat,
): String {
    val where = if (state.design.hasRail()) " · ${spec.region.displayName}" else ""
    val tall =
        (spec as? WainscotSpec)
            ?.top
            ?.let { state.design.measurementsOf(this)[Measurement.PANEL_HEIGHT] }
            ?.let { " · ${it.format(format)} tall" }
            .orEmpty()
    return where + tall
}

private fun count(
    n: Int,
    one: String,
    many: String,
): String = if (n == 1) "1 $one" else "$n $many"

@Preview(widthDp = 360)
@Composable
private fun LayerPanelPreview() =
    TrimLabPreview {
        LayerPanel(SampleDesigns.state(selection = SampleDesigns.baseboard), onAction = {})
    }

@Preview(widthDp = 360)
@Composable
private fun LayerPanelInRoomPreview() =
    TrimLabPreview {
        LayerPanel(SampleDesigns.state(), onAction = {}, inRoom = true)
    }

@Preview(widthDp = 360)
@Composable
private fun EmptyLayerPanelPreview() =
    TrimLabPreview {
        LayerPanel(SampleDesigns.state(SampleDesigns.emptyWall), onAction = {})
    }
