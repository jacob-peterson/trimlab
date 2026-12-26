package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.scene.SceneElement
import io.github.jacobpeterson.trimlab.scene.sampleOf
import io.github.jacobpeterson.trimlab.scene.view.Viewport
import io.github.jacobpeterson.trimlab.ui.canvas.drawElements
import io.github.jacobpeterson.trimlab.ui.format.displayName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun WoodPicker(
    selected: Finish,
    onPick: (Wood) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SwatchLabel("Wood", (selected as? Wood)?.displayName, Modifier.padding(contentPadding))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(contentPadding).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Wood.entries.forEach { wood ->
                Swatch(
                    name = wood.displayName,
                    fill = Modifier.sampleOf(wood.sampleOf(Sample), Sample),
                    selected = wood == selected,
                    clickLabel = "Use",
                    onClick = { if (wood != selected) onPick(wood) },
                )
            }
        }
    }
}

internal fun Modifier.sampleOf(
    sample: List<SceneElement>,
    bounds: Rect,
): Modifier = clip(CircleShape).drawBehind { drawElements(sample, Viewport(bounds, size.width, size.height)) }

private val Sample = Rect(Length.Zero, Length.Zero, Length.inches(3), Length.inches(3))

@Preview(widthDp = 400)
@Composable
private fun WoodPickerPreview() =
    TrimLabPreview {
        WoodPicker(Wood.WALNUT, onPick = {}, contentPadding = PaddingValues(horizontal = 16.dp))
    }
