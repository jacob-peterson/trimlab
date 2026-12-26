package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.style.WallStyle
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.format.displayName
import io.github.jacobpeterson.trimlab.ui.photo.DesignPreview
import io.github.jacobpeterson.trimlab.ui.photo.RoomPhoto
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun StylePicker(
    design: WallDesign,
    photo: RoomPhoto?,
    onStyle: (WallStyle) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Column(Modifier.padding(contentPadding).padding(top = 8.dp)) {
        Text("Styles", style = MaterialTheme.typography.labelLarge)
        Text(
            if (design.isBlank) "A finished wall in one tap" else "Replaces the trim and wall color",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    LazyRow(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag(STYLES),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(WallStyle.entries) { StyleCard(it, design, photo, onClick = { onStyle(it) }) }
    }
}

@Composable
private fun StyleCard(
    style: WallStyle,
    design: WallDesign,
    photo: RoomPhoto?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val styled = remember(style, design) { style.on(design) }
    val scene = remember(styled) { SceneBuilder().build(styled) }
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.width(CardWidth).semantics { contentDescription = "Use ${style.displayName}" },
    ) {
        DesignPreview(styled, scene, photo, Modifier.fillMaxWidth().clearAndSetSemantics {}, ratio = CARD_RATIO)
        Text(
            style.displayName,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

internal const val STYLES = "styles"
private val CardWidth = 240.dp
private const val CARD_RATIO = 1.4f

@Preview(widthDp = 360)
@Composable
private fun StylePickerPreview() = TrimLabPreview { StylePicker(SampleDesigns.emptyWall, photo = null, onStyle = {}) }

@Preview
@Composable
private fun StyleCardPreview() =
    TrimLabPreview { StyleCard(WallStyle.MOODY_LIBRARY, SampleDesigns.emptyWall, photo = null, onClick = {}) }
