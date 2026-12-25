package io.github.jacobpeterson.trimlab.ui.color

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.scene.covering
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.layers.shownFirst
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun WallFinishPicker(
    label: String,
    selected: WallFinish,
    color: Rgb,
    onPick: (WallFinish) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scroll = rememberScrollState()
    val shownFirst = scroll.shownFirst()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SwatchLabel(label, selected.displayName, Modifier.padding(contentPadding))
        Row(
            Modifier.horizontalScroll(scroll).padding(contentPadding).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WallFinish.entries.forEach { finish ->
                val sample = remember(finish, color) { finish.covering(Sample, color) }
                Box(if (finish == selected) shownFirst else Modifier) {
                    Swatch(
                        name = finish.displayName,
                        fill = Modifier.sampleOf(sample, Sample),
                        selected = finish == selected,
                        clickLabel = "Use",
                        onClick = { if (finish != selected) onPick(finish) },
                    )
                }
            }
        }
    }
}

private val Sample = Rect(Length.Zero, Length.Zero, Length.inches(18), Length.inches(18))

@Preview(widthDp = 400)
@Composable
private fun WallFinishPickerPreview() =
    TrimLabPreview {
        WallFinishPicker(
            "Wall finish",
            WallFinish.LIMEWASH,
            Rgb(0xC9A38A),
            onPick = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
