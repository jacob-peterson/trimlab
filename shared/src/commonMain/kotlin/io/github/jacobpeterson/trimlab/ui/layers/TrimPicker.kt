package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.PhotoCorners
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.Wall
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
import io.github.jacobpeterson.trimlab.ui.canvas.WallMarks
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.design.WarpedMarks
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.photo.RoomLight
import io.github.jacobpeterson.trimlab.ui.photo.StartingCorners
import io.github.jacobpeterson.trimlab.ui.photo.drawPhotoWall
import io.github.jacobpeterson.trimlab.ui.photo.grayPhoto
import io.github.jacobpeterson.trimlab.ui.photo.pictureOf
import io.github.jacobpeterson.trimlab.ui.photo.rememberRoomLight
import io.github.jacobpeterson.trimlab.ui.photo.scaledTo
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class PreviewPhoto(
    val image: ImageBitmap,
    val corners: PhotoCorners,
    val foreground: ImageBitmap?,
    val light: RoomLight,
)

@Composable
internal fun rememberPreviewPhoto(
    image: ImageBitmap,
    corners: PhotoCorners,
    foreground: ImageBitmap?,
): PreviewPhoto {
    val small = remember(image) { image.scaledTo(PREVIEW_PHOTO_SIDE) }
    val smallForeground = remember(foreground) { foreground?.scaledTo(PREVIEW_PHOTO_SIDE) }
    val light = rememberRoomLight(small, corners, smallForeground)
    return remember(small, corners, smallForeground, light) { PreviewPhoto(small, corners, smallForeground, light) }
}

@Composable
internal fun TrimPicker(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    photo: PreviewPhoto? = null,
    onAdded: () -> Unit = {},
) = BoxWithConstraints(modifier.padding(contentPadding).fillMaxWidth()) {
    val recent = LocalSavedColors.current.recent.firstOrNull()
    val trimColor = recent ?: TrimLayer.DefaultColor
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
                                TrimCard(
                                    design = state.design,
                                    kind = card.kind,
                                    color = trimColor,
                                    enabled = card.kind !in present,
                                    photo = photo,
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
    color: Rgb,
    enabled: Boolean,
    photo: PreviewPhoto?,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val spec = remember(design, kind) { kind.forWall(design.wall) }
    val preview =
        remember(design, spec, color, enabled) {
            val added = listOf(TrimLayer(PreviewLayer, spec, color)).filter { enabled }
            SceneBuilder().build(design.copy(layers = design.layers + added))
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
    photo: PreviewPhoto?,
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
    photo: PreviewPhoto?,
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
        val shown =
            Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clearAndSetSemantics {}
        if (photo != null) {
            PhotoPreview(preview, photo, highlight, outlined, shown)
        } else {
            WallCanvas(
                scene = preview,
                units = design.units,
                modifier = shown.aspectRatio(design.wall.previewRatio),
                selection = highlight,
                strokeScale = PREVIEW_STROKE_SCALE,
            )
        }
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

private val Wall.previewRatio: Float
    get() =
        (width.ticks.toFloat() / height.ticks.coerceAtLeast(1)).coerceIn(MIN_PREVIEW_RATIO, MAX_PREVIEW_RATIO)

@Composable
private fun PhotoPreview(
    scene: Scene,
    photo: PreviewPhoto,
    highlight: LayerId?,
    outlined: OpeningId?,
    modifier: Modifier = Modifier,
) {
    val ratio = photo.image.width.toFloat() / photo.image.height
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(modifier.aspectRatio(maxOf(ratio, MIN_PHOTO_RATIO)).clipToBounds()) {
        Box(Modifier.wrapContentHeight(unbounded = true).fillMaxWidth().aspectRatio(ratio)) {
            Image(
                rememberPicture(scene, photo, size),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().onSizeChanged { size = it },
                contentScale = ContentScale.FillBounds,
            )
            WarpedMarks(
                scene,
                WallMarks(emptyList(), highlight, emptySet()),
                photo.image,
                photo.corners,
                zoom = 1 / PREVIEW_STROKE_SCALE,
                opening = outlined,
            )
        }
    }
}

@Composable
private fun rememberPicture(
    scene: Scene,
    photo: PreviewPhoto,
    size: IntSize,
): ImageBitmap {
    val density = LocalDensity.current
    val dispatcher = LocalPictureDispatcher.current
    val picture by produceState(photo.image, scene, photo, size, density) {
        if (size.width > 0 && size.height > 0) {
            value =
                withContext(dispatcher) {
                    pictureOf(size, density) {
                        drawPhotoWall(scene, photo.image, photo.corners, photo.light, photo.foreground)
                    }
                }
        }
    }
    return picture
}

internal val LocalPictureDispatcher = staticCompositionLocalOf<CoroutineDispatcher> { Dispatchers.Default }

@Composable
internal fun AddTrimSheet(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    photo: PreviewPhoto? = null,
    onPhoto: (() -> Unit)? = null,
) {
    Column(modifier.testTag(ADD_TRIM_SHEET)) {
        Row(
            Modifier.padding(contentPadding).padding(top = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Add", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Close") }
        }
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
            listOf(TrimKind.PICTURE_FRAME, TrimKind.BOARD_AND_BATTEN, TrimKind.SHIPLAP, TrimKind.BEAD_BOARD)
                .map(Card::Trim),
        "Openings" to OpeningKind.entries.map(Card::Hole),
    )

private val PreviewLayer = LayerId("preview")
private const val PREVIEW_STROKE_SCALE = 0.5f
private const val PREVIEW_PHOTO_SIDE = 800f
private val RoomyCardWidth = 200.dp
private const val FEWEST_PER_ROW = 2
private const val MOST_PER_ROW = 4
private const val MIN_PREVIEW_RATIO = 1f
private const val MAX_PREVIEW_RATIO = 2.5f
private const val MIN_PHOTO_RATIO = 0.75f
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

@Preview(widthDp = 180)
@Composable
private fun PhotoPreviewPreview() =
    TrimLabPreview {
        PhotoPreview(
            SampleDesigns.state().scene,
            rememberPreviewPhoto(grayPhoto(), StartingCorners, foreground = null),
            highlight = SampleDesigns.chairRail,
            outlined = null,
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
