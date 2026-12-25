package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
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
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.newOpening
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.model.withTrim
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.DesignPreview
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.ScreenHeader
import io.github.jacobpeterson.trimlab.ui.bottomInsetPadding
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.photo.RoomPhoto
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.grayPhoto
import io.github.jacobpeterson.trimlab.ui.rememberPreviewPhoto
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun TrimPicker(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    photo: RoomPhoto? = null,
    onAdded: () -> Unit = {},
) = BoxWithConstraints(modifier.padding(contentPadding).fillMaxWidth()) {
    val recent = LocalSavedColors.current.recent.firstOrNull()
    val paint = Finish.Painted(recent ?: TrimLayer.DefaultColor)
    val present = state.design.layers.mapTo(mutableSetOf()) { it.spec.kind }
    val cardsPerRow = (maxWidth / RoomyCardWidth).toInt().coerceIn(FEWEST_PER_ROW, MOST_PER_ROW)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((title, cards) in Groups) {
            Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
            cards.chunked(cardsPerRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { card ->
                        when (card) {
                            is Card.Trim -> {
                                val finish = card.kind.usualWood ?: paint
                                TrimCard(
                                    design = state.design,
                                    kind = card.kind,
                                    finish = finish,
                                    enabled = card.kind !in present,
                                    photo = photo,
                                    onClick = {
                                        onAction(
                                            EditorAction.AddLayer(
                                                card.kind.forWall(state.design.wall),
                                                finish,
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
                                    photo = photo,
                                    onClick = {
                                        onAction(EditorAction.AddOpening(card.kind, color))
                                        onAdded()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    repeat(cardsPerRow - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun TrimCard(
    design: WallDesign,
    kind: TrimKind,
    finish: Finish,
    enabled: Boolean,
    photo: RoomPhoto?,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val spec = remember(design, kind) { kind.forWall(design.wall) }
    val preview =
        remember(design, spec, finish, enabled) {
            val added = listOf(TrimLayer(PreviewLayer, spec, finish)).filter { enabled }
            SceneBuilder().build(added.fold(design, WallDesign::withTrim))
        }
    PreviewCard(
        design,
        kind.displayName,
        preview,
        enabled,
        photo,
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
    photo: RoomPhoto?,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val opening = remember(design, kind, color) { design.newOpening(kind, color) }
    val preview =
        remember(design, opening) { SceneBuilder().build(design.copy(openings = design.openings + opening)) }
    PreviewCard(
        design,
        kind.displayName,
        preview,
        enabled = true,
        photo,
        onClick,
        modifier,
        outlined = opening.id.takeUnless { opening.coversPhoto },
    )
}

@Composable
private fun PreviewCard(
    design: WallDesign,
    name: String,
    preview: Scene,
    enabled: Boolean,
    photo: RoomPhoto?,
    onClick: () -> Unit,
    modifier: Modifier,
    highlight: LayerId? = null,
    outlined: OpeningId? = null,
) {
    OutlinedCard(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { contentDescription = "Add ${name.lowercase()}" },
    ) {
        DesignPreview(
            design,
            preview,
            photo,
            Modifier.fillMaxWidth().alpha(if (enabled) 1f else DISABLED_ALPHA).clearAndSetSemantics {},
            highlight,
            outlined,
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
    photo: RoomPhoto? = null,
    onPhoto: (() -> Unit)? = null,
) {
    Column(modifier.testTag(ADD_TRIM_SHEET)) {
        ScreenHeader("Add", onClose, Modifier.padding(contentPadding))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .bottomInsetPadding()
                .padding(bottom = 12.dp),
        ) {
            if (onPhoto != null) {
                PhotoCard(
                    onClick = {
                        onClose()
                        onPhoto()
                    },
                    modifier = Modifier.padding(contentPadding).padding(top = 8.dp),
                )
            }
            TrimPicker(state, onAction, contentPadding = contentPadding, photo = photo, onAdded = onClose)
        }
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
    IconButton(onClick = onClick, modifier = modifier.testTag(ADD_BUTTON)) {
        AppIcon(AppIcon.ADD, contentDescription = "Add")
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
            listOf(
                TrimKind.PICTURE_FRAME,
                TrimKind.BOARD_AND_BATTEN,
                TrimKind.SHIPLAP,
                TrimKind.BEAD_BOARD,
                TrimKind.SLATS,
                TrimKind.GRID_PANEL,
            ).map(Card::Trim),
        "Fireplace" to listOf(Card.Hole(OpeningKind.FIREPLACE), Card.Trim(TrimKind.MANTEL)),
        "Shelves" to listOf(Card.Trim(TrimKind.SHELVES)),
        "Openings" to (OpeningKind.entries - OpeningKind.FIREPLACE).map(Card::Hole),
    )

private val PreviewLayer = LayerId("preview")
private val RoomyCardWidth = 200.dp
private const val FEWEST_PER_ROW = 2
private const val MOST_PER_ROW = 4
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

@Preview(widthDp = 360, heightDp = 900)
@Composable
private fun TrimPickerOnAPhotoPreview() =
    TrimLabPreview {
        TrimPicker(
            SampleDesigns.state(),
            onAction = {},
            contentPadding = PaddingValues(16.dp),
            photo = rememberPreviewPhoto(grayPhoto(), StartingCorners, foreground = null),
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
