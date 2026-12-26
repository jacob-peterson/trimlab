package io.github.jacobpeterson.trimlab.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun LayerRow(
    swatch: List<Color>,
    name: String,
    summary: String,
    selected: Boolean,
    inset: PaddingValues,
    onClick: () -> Unit,
    overPhoto: Boolean? = null,
    onOverPhoto: (Boolean) -> Unit = {},
    picture: ImageBitmap? = null,
) {
    val colors = MaterialTheme.colorScheme
    val turn by animateFloatAsState(if (selected) 180f else 0f)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(inset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(4.dp)),
        ) {
            swatch.forEach { Box(Modifier.fillMaxWidth().weight(1f).background(it)) }
            if (picture != null) {
                Image(picture, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) colors.onSecondaryContainer else colors.onSurface,
            )
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (overPhoto != null) {
            Switch(
                checked = overPhoto,
                onCheckedChange = onOverPhoto,
                modifier = Modifier.semantics { contentDescription = "$name on the photo" },
            )
        }
        AppIcon(AppIcon.EXPAND, contentDescription = null, modifier = Modifier.rotate(turn))
    }
}

@Composable
internal fun PaddingValues.plusHorizontal(extra: Dp): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(start = calculateStartPadding(direction) + extra, end = calculateEndPadding(direction) + extra)
}

internal val RowInset = 12.dp

@Preview(widthDp = 360)
@Composable
private fun LayerRowPreview() =
    TrimLabPreview {
        LayerRow(
            swatch = listOf(Color.White),
            name = "Baseboard",
            summary = "5 1/4\" tall",
            selected = true,
            inset = PaddingValues(horizontal = 16.dp),
            onClick = {},
        )
    }
