package io.github.jacobpeterson.trimlab.ui.designs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.data.ListedDesign
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.data.UnreadableDesign
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.DesignPreview
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.ScreenHeader
import io.github.jacobpeterson.trimlab.ui.bottomInset
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.forPreview
import io.github.jacobpeterson.trimlab.ui.photo.LocalPictureDispatcher
import io.github.jacobpeterson.trimlab.ui.photo.RoomPhoto
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Composable
fun DesignsScreen(
    designs: List<ListedDesign>,
    open: Long,
    onOpen: (Long) -> Unit,
    onNew: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    photoOf: suspend (Long) -> WallPhoto? = { null },
) {
    val dispatcher = LocalPictureDispatcher.current
    val oneAtATime = remember { Mutex() }
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }
    var naming by rememberSaveable { mutableStateOf(false) }
    Column(modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader("Designs", onClose = onClose)
        Button(onClick = { naming = true }, modifier = Modifier.fillMaxWidth()) {
            AppIcon(AppIcon.ADD, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("New design")
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(MinCardWidth),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp + bottomInset),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(designs, key = { it.id }) { listed ->
                when (listed) {
                    is SavedDesign -> {
                        DesignCard(
                            listed,
                            isOpen = listed.id == open,
                            findPhoto = {
                                withContext(dispatcher) { oneAtATime.withLock { photoOf(listed.id)?.forPreview() } }
                            },
                            onClick = { onOpen(listed.id) },
                            onDelete = { deleting = listed.id },
                        )
                    }

                    is UnreadableDesign -> {
                        UnreadableCard(listed, onDelete = { deleting = listed.id })
                    }
                }
            }
        }
    }
    designs.firstOrNull { it.id == deleting }?.let {
        DeleteDesignDialog(
            name = it.name,
            onDismiss = { deleting = null },
            onDelete = {
                deleting = null
                onDelete(it.id)
            },
        )
    }
    if (naming) {
        NewDesignDialog(
            onDismiss = { naming = false },
            onName = {
                naming = false
                onNew(it)
            },
        )
    }
}

@Composable
private fun DesignCard(
    saved: SavedDesign,
    isOpen: Boolean,
    findPhoto: suspend () -> RoomPhoto?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scene = remember(saved.design) { SceneBuilder().build(saved.design) }
    val photo by produceState<RoomPhoto?>(null, saved.id) { value = findPhoto() }
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { selected = isOpen },
        border = if (isOpen) BorderStroke(2.dp, colors.primary) else CardDefaults.outlinedCardBorder(),
    ) {
        Box {
            DesignPreview(
                saved.design,
                scene,
                photo,
                Modifier.fillMaxWidth().clearAndSetSemantics {},
                ratio = CARD_PICTURE_RATIO,
            )
            if (isOpen) OpenBadge(Modifier.align(Alignment.TopStart).padding(8.dp))
        }
        CardCaption(saved.name, saved.design.sizeText(), onDelete)
    }
}

@Composable
private fun UnreadableCard(
    unreadable: UnreadableDesign,
    onDelete: () -> Unit,
) = OutlinedCard(Modifier.fillMaxWidth()) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(CARD_PICTURE_RATIO)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "This version of TrimLab can't open this design",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
    CardCaption(unreadable.name, "Can't be opened", onDelete)
}

@Composable
private fun CardCaption(
    name: String,
    detail: String,
    onDelete: () -> Unit,
) {
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        name,
        Modifier.padding(start = 12.dp, top = 8.dp, end = 12.dp),
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            detail,
            Modifier.weight(1f).padding(start = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = quiet,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onDelete) {
            AppIcon(AppIcon.DELETE, "Delete $name", tint = quiet)
        }
    }
}

@Composable
private fun OpenBadge(modifier: Modifier = Modifier) =
    Text(
        "Open now",
        modifier
            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onPrimary,
    )

@Composable
private fun WallDesign.sizeText(): String {
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    return "${wall.width.format(format)} × ${wall.height.format(format)}"
}

private val MinCardWidth = 160.dp
private const val CARD_PICTURE_RATIO = 4f / 3

@Preview(widthDp = 400, heightDp = 600)
@Composable
private fun DesignsScreenPreview() =
    TrimLabPreview {
        DesignsScreen(
            designs =
                listOf(
                    SavedDesign(1, "Dining room", SampleDesigns.pictureFrameWall),
                    SavedDesign(2, "Hallway", SampleDesigns.boardAndBattenWall),
                    SavedDesign(3, "Bedroom", SampleDesigns.shiplapWall.copy(units = UnitSystem.METRIC)),
                ),
            open = 1,
            onOpen = {},
            onNew = {},
            onDelete = {},
            onClose = {},
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

@Preview
@Composable
private fun OpenBadgePreview() = TrimLabPreview { OpenBadge() }

@Preview(widthDp = 180)
@Composable
private fun UnreadableCardPreview() =
    TrimLabPreview { UnreadableCard(UnreadableDesign(1, "From a newer version"), onDelete = {}) }
