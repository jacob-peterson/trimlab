package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.newOpening
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.bottomInsetPadding
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun TrimPicker(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onAdded: () -> Unit = {},
) {
    val recent = LocalSavedColors.current.recent.firstOrNull()
    val trimColor = recent ?: TrimLayer.DefaultColor
    val present = state.design.layers.mapTo(mutableSetOf()) { it.spec.kind }
    Column(modifier.padding(contentPadding).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((title, cards) in Groups) {
            Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
            cards.chunked(CARDS_PER_ROW).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { card ->
                        when (card) {
                            is Card.Trim -> {
                                TrimCard(
                                    design = state.design,
                                    kind = card.kind,
                                    color = trimColor,
                                    enabled = card.kind !in present,
                                    onClick = {
                                        onAction(
                                            EditorAction.AddLayer(
                                                card.kind.forWall(state.design.wall),
                                                trimColor,
                                            ),
                                        )
                                        onAdded()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            is Card.Hole -> {
                                val color = recent?.takeIf { card.kind.painted } ?: card.kind.defaultColor
                                OpeningCard(
                                    design = state.design,
                                    kind = card.kind,
                                    color = color,
                                    onClick = {
                                        onAction(EditorAction.AddOpening(card.kind, color))
                                        onAdded()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    repeat(CARDS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun TrimCard(
    design: WallDesign,
    kind: TrimKind,
    color: Rgb,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val spec = remember(design, kind) { kind.forWall(design.wall) }
    val preview =
        remember(design, spec, color) {
            val layer = TrimLayer(PreviewLayer, spec, color)
            SceneBuilder().build(design.copy(layers = design.layers + layer))
        }
    PreviewCard(
        design,
        kind.displayName,
        preview,
        enabled,
        onClick,
        modifier,
        highlight = PreviewLayer.takeIf { enabled && spec !is PanelSpec },
    )
}

@Composable
private fun OpeningCard(
    design: WallDesign,
    kind: OpeningKind,
    color: Rgb,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val preview =
        remember(
            design,
            kind,
            color,
        ) { SceneBuilder().build(design.copy(openings = design.openings + design.newOpening(kind, color))) }
    PreviewCard(design, kind.displayName, preview, enabled = true, onClick, modifier)
}

@Composable
private fun PreviewCard(
    design: WallDesign,
    name: String,
    preview: Scene,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    highlight: LayerId? = null,
) {
    val ratio =
        remember(design.wall) {
            (
                design.wall.width.ticks
                    .toFloat() /
                    design.wall.height.ticks.coerceAtLeast(
                        1,
                    )
            ).coerceIn(MIN_PREVIEW_RATIO, MAX_PREVIEW_RATIO)
        }
    OutlinedCard(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { contentDescription = "Add ${name.lowercase()}" },
    ) {
        WallCanvas(
            scene = preview,
            units = design.units,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        ratio,
                    ).alpha(if (enabled) 1f else DISABLED_ALPHA)
                    .clearAndSetSemantics {
                    },
            selection = highlight,
            strokeScale = PREVIEW_STROKE_SCALE,
        )
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
internal fun AddTrimSheet(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onPhoto: (() -> Unit)? = null,
) {
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .bottomInsetPadding()
            .padding(vertical = 12.dp)
            .testTag(ADD_TRIM_SHEET),
    ) {
        Row(Modifier.padding(contentPadding).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Add", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Close") }
        }
        if (onPhoto != null) {
            PhotoCard(
                onClick = {
                    onClose()
                    onPhoto()
                },
                modifier = Modifier.padding(contentPadding).padding(top = 8.dp),
            )
        }
        TrimPicker(state, onAction, contentPadding = contentPadding, onAdded = onClose)
    }
}

@Composable
private fun PhotoCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
    Row(
        Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(AppIcon.PHOTO, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
            Text(ADD_PHOTO, style = MaterialTheme.typography.labelLarge)
            Text(
                "Design the trim right on your own wall",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun AddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.testTag(ADD_BUTTON),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        AppIcon(AppIcon.ADD, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text("Add")
    }
}

internal const val ADD_PHOTO = "Photo of your wall"
internal const val ADD_BUTTON = "add"
internal const val ADD_TRIM_SHEET = "add-trim-sheet"

private sealed interface Card {
    data class Trim(
        val kind: TrimKind,
    ) : Card

    data class Hole(
        val kind: OpeningKind,
    ) : Card
}

private val Groups: List<Pair<String, List<Card>>> =
    listOf(
        "Runs" to listOf(TrimKind.BASEBOARD, TrimKind.CHAIR_RAIL, TrimKind.CROWN, TrimKind.CASING).map(Card::Trim),
        "Panels" to
            listOf(TrimKind.PICTURE_FRAME, TrimKind.BOARD_AND_BATTEN, TrimKind.SHIPLAP, TrimKind.BEAD_BOARD)
                .map(Card::Trim),
        "Openings" to OpeningKind.entries.map(Card::Hole),
    )

private val PreviewLayer = LayerId("preview")
private const val PREVIEW_STROKE_SCALE = 0.5f
private const val CARDS_PER_ROW = 2
private const val MIN_PREVIEW_RATIO = 1f
private const val MAX_PREVIEW_RATIO = 2.5f
private const val DISABLED_ALPHA = 0.4f

@Preview(widthDp = 360, heightDp = 900)
@Composable
private fun TrimPickerPreview() =
    TrimLabPreview {
        TrimPicker(SampleDesigns.state(), onAction = {}, contentPadding = PaddingValues(16.dp))
    }

@Preview(widthDp = 360, heightDp = 900)
@Composable
private fun AddTrimSheetPreview() =
    TrimLabPreview {
        AddTrimSheet(
            SampleDesigns.state(SampleDesigns.emptyWall),
            onAction = {
            },
            onClose = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    horizontal = 16.dp,
                ),
            onPhoto = {},
        )
    }

@Preview(widthDp = 360)
@Composable
private fun AddButtonPreview() =
    TrimLabPreview {
        AddButton(onClick = {}, modifier = Modifier.padding(16.dp))
    }

@Preview(widthDp = 360)
@Composable
private fun PhotoCardPreview() = TrimLabPreview { PhotoCard(onClick = {}) }
