package io.github.jacobpeterson.trimlab.ui.designs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.data.SavedDesign
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.ui.AppIcon
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.bottomInset
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun DesignsScreen(
    designs: List<SavedDesign>,
    open: Long,
    onOpen: (Long) -> Unit,
    onNew: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }
    var naming by rememberSaveable { mutableStateOf(false) }
    Column(modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Designs", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) { Text("Back to design") }
        }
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
            items(designs, key = { it.id }) {
                DesignCard(
                    it,
                    isOpen = it.id == open,
                    onClick = { onOpen(it.id) },
                    onDelete = { deleting = it.id },
                )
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
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { selected = isOpen },
        border = if (isOpen) BorderStroke(2.dp, colors.primary) else CardDefaults.outlinedCardBorder(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WallCanvas(saved.design, Modifier.size(width = 136.dp, height = 96.dp).clearAndSetSemantics {})
            Column(Modifier.weight(1f).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    saved.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    saved.design.sizeText(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                if (isOpen) Text("Open now", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            }
            IconButton(onClick = onDelete) {
                AppIcon(AppIcon.DELETE, "Delete ${saved.name}", tint = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WallDesign.sizeText(): String {
    val format = remember(units) { MeasurementFormat(system = units.toTapeline()) }
    return "${wall.width.format(format)} × ${wall.height.format(format)}"
}

private val MinCardWidth = 320.dp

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
