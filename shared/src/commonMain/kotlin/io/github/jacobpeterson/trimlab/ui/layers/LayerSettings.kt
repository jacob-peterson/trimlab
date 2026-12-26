package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.hasRail
import io.github.jacobpeterson.trimlab.model.measurementsOf
import io.github.jacobpeterson.trimlab.model.rangeOf
import io.github.jacobpeterson.trimlab.model.trim.Balance
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.Shiplap
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.color.ColorPicker
import io.github.jacobpeterson.trimlab.ui.color.WoodPicker
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun LayerSettings(
    state: EditorState,
    layer: TrimLayer,
    onAction: (EditorAction) -> Unit,
    onEditMeasurement: (LayerId, Measurement) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onTouchSetting: (Measurement?) -> Unit = {},
) {
    val format = remember(state.design.units) { MeasurementFormat(system = state.design.units.toTapeline()) }
    val spec = layer.spec
    val stocks = layer.stockSizes
    Column(modifier.fillMaxWidth().testTag(LAYER_SETTINGS), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (spec is Mantel) {
                Section("Style") {
                    Segmented(
                        MantelStyle.entries,
                        spec.style,
                        { it.displayName },
                    ) { onAction(EditorAction.SetSpec(layer.id, spec.withStyle(it))) }
                }
            }
            if (spec is BuiltIn) {
                Section("Style") {
                    Segmented(
                        BuiltInStyle.entries,
                        spec.style,
                        { it.displayName },
                    ) { onAction(EditorAction.SetSpec(layer.id, spec.withStyle(it))) }
                }
                BuiltInCountSteppers(layer.id, spec, onAction)
                if (spec.hasShelves) {
                    Section("On the shelves") {
                        Segmented(
                            ShelfContents.entries,
                            spec.contents,
                            { it.displayName },
                        ) { onAction(EditorAction.SetSpec(layer.id, spec.copy(contents = it))) }
                    }
                }
            }
            if (spec is Speakers) {
                Section("Style") {
                    Segmented(
                        SpeakerStyle.entries,
                        spec.style,
                        { it.displayName },
                    ) { onAction(EditorAction.SetSpec(layer.id, spec.copy(style = it))) }
                }
            }
            if (spec is FurnishingSpec && spec.hasLooks) {
                FurnishingLooks(spec, layer.finish) { onAction(EditorAction.SetSpec(layer.id, it)) }
            }
            ShelfCountStepper(state, layer, onAction)
            val values =
                state.design.measurementsOf(layer).filterKeys { measurement ->
                    stocks.none { it.measurement == measurement }
                }
            if (values.isNotEmpty()) {
                Section("Layout") {
                    val step = state.design.units.nudge
                    values.forEach { (measurement, value) ->
                        ValueRow(
                            name = measurement.displayName,
                            value = value,
                            format = format,
                            units = state.design.units,
                            range =
                                state.design
                                    .rangeOf(layer.id, measurement)
                                    ?.let {
                                        (
                                            if (measurement.isPosition) {
                                                it.start
                                            } else {
                                                maxOf(
                                                    step,
                                                    it.start,
                                                )
                                            }
                                        )..it.endInclusive
                                    }?.takeUnless { it.isEmpty() },
                            onEdit = { onEditMeasurement(layer.id, measurement) },
                            onChange = { onAction(EditorAction.SetMeasurement(layer.id, measurement, it)) },
                            onScrubStart = { onAction(EditorAction.BeginScrub(layer.id, measurement)) },
                            onScrub = { onAction(EditorAction.ScrubTo(it)) },
                            onScrubEnd = { onAction(EditorAction.EndScrub) },
                            modifier = Modifier.touching(measurement, onTouchSetting),
                        )
                    }
                }
            }
            BoxRowsStepper(state, onAction)
            if (spec is PanelSpec && state.design.hasRail()) {
                Section("Covers") {
                    Segmented(
                        Region.entries,
                        spec.region,
                        { it.label },
                    ) { onAction(EditorAction.SetSpec(layer.id, spec.withRegion(it))) }
                }
            }
            if (spec is Shiplap) {
                Section("Ripped board") {
                    Segmented(
                        Balance.entries,
                        spec.balance,
                        { it.label },
                    ) { onAction(EditorAction.SetSpec(layer.id, spec.copy(balance = it))) }
                }
            }
            if (stocks.isNotEmpty()) {
                Section("Size") {
                    stocks.forEach { stock ->
                        if (stocks.size > 1) {
                            Text(
                                stock.measurement.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StockSizeSelector(
                            state,
                            onAction,
                            onEditMeasurement,
                            Modifier.touching(stock.measurement, onTouchSetting),
                            stock = stock,
                        )
                    }
                }
            }
        }
        ProfilePicker(layer, onAction, contentPadding = contentPadding)
        ColorPicker("Color", (layer.finish as? Finish.Painted)?.color, {
            onAction(EditorAction.SetColor(Surface.Layer(layer.id), it))
        }, contentPadding = contentPadding)
        WoodPicker(layer.finish, {
            onAction(EditorAction.SetLayerFinish(layer.id, it))
        }, contentPadding = contentPadding)
        DeleteButton(onDelete, Modifier.align(Alignment.End).padding(contentPadding))
    }
}

@Composable
internal fun DeleteButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = TextButton(onClick = onClick, modifier = modifier) {
    AppIcon(AppIcon.DELETE, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Delete")
}

@Composable
internal fun Section(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        content()
    }
}

@Composable
internal fun <T> Segmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { if (option != selected) onPick(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                label = { Text(label(option), maxLines = 1) },
            )
        }
    }
}

private val Region.label: String
    get() =
        when (this) {
            Region.BELOW_RAIL -> "Below rail"
            Region.ABOVE_RAIL -> "Above rail"
            Region.FULL_HEIGHT -> "Full height"
        }

private val Balance.label: String
    get() =
        when (this) {
            Balance.TOP -> "At top"
            Balance.BOTTOM -> "At bottom"
            Balance.SPLIT -> "Split"
        }

internal const val LAYER_SETTINGS = "layer-settings"

@Preview(widthDp = 360, heightDp = 640)
@Composable
private fun PictureFrameSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.pictureFrameWall, selection = SampleDesigns.pictureFrames)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 640)
@Composable
private fun ShiplapSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.shiplapWall, selection = SampleDesigns.shiplap)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun BoardAndBattenSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.boardAndBattenWall, selection = SampleDesigns.boardAndBatten)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun BoardAndBattenAloneSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.boardAndBattenAloneWall, selection = SampleDesigns.boardAndBatten)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 480)
@Composable
private fun BaseboardSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(selection = SampleDesigns.baseboard)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 640)
@Composable
private fun SlatsSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.slatsWall, selection = SampleDesigns.slats)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 860)
@Composable
private fun ShelvesSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.shelvesWall, selection = SampleDesigns.shelves)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 1000)
@Composable
private fun BuiltInSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.builtInWall, selection = SampleDesigns.builtIn)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun TelevisionSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.televisionWall, selection = SampleDesigns.television)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 860)
@Composable
private fun SpeakersSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.televisionWall, selection = SampleDesigns.speakers)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 900)
@Composable
private fun WallArtSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.decoratedWall, selection = SampleDesigns.art)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview(widthDp = 360, heightDp = 720)
@Composable
private fun MantelSettingsPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.fireplaceWall, selection = SampleDesigns.mantel)
        LayerSettings(state, state.selectedLayer!!, {
        }, { _, _ -> }, {}, Modifier.padding(vertical = 16.dp), PaddingValues(horizontal = 16.dp))
    }

@Preview
@Composable
private fun DeleteButtonPreview() = TrimLabPreview { DeleteButton(onClick = {}) }
