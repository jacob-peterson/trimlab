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
import io.github.jacobpeterson.trimlab.scene.SceneElement
import io.github.jacobpeterson.trimlab.scene.covering
import io.github.jacobpeterson.trimlab.scene.tiled
import io.github.jacobpeterson.trimlab.ui.canvas.rememberTexturesLoaded
import io.github.jacobpeterson.trimlab.ui.components.shownFirst
import io.github.jacobpeterson.trimlab.ui.format.displayName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
internal fun WallFinishPicker(
    label: String,
    selected: WallFinish,
    color: Rgb,
    onPick: (WallFinish) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) = FinishPicker(
    label,
    WallFinish.entries,
    selected,
    onPick,
    nameOf = { it.displayName },
    sampleOf = { it.covering(Sample, color) },
    color,
    modifier,
    contentPadding,
)

@Composable
internal fun BorderFinishPicker(
    selected: WallFinish?,
    color: Rgb,
    onPick: (WallFinish?) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) = FinishPicker(
    "Border finish",
    listOf(null) + WallFinish.entries.filter { it.masonry },
    selected,
    onPick,
    nameOf = { it?.displayName ?: "Tile" },
    sampleOf = { it?.covering(Sample, color) ?: Sample.tiled(color) },
    color,
    modifier,
    contentPadding,
)

@Composable
private fun <T> FinishPicker(
    label: String,
    finishes: List<T>,
    selected: T,
    onPick: (T) -> Unit,
    nameOf: (T) -> String,
    sampleOf: (T) -> List<SceneElement>,
    color: Rgb,
    modifier: Modifier,
    contentPadding: PaddingValues,
) {
    val scroll = rememberScrollState()
    val shownFirst = scroll.shownFirst()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SwatchLabel(label, nameOf(selected), Modifier.padding(contentPadding))
        Row(
            Modifier.horizontalScroll(scroll).padding(contentPadding).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            finishes.forEach { finish ->
                val sample = remember(finish, color) { sampleOf(finish) }
                val loaded = rememberTexturesLoaded(sample, detailed = false)
                Box(if (finish == selected) shownFirst else Modifier) {
                    Swatch(
                        name = nameOf(finish),
                        fill = Modifier.sampleOf(if (loaded) sample else emptyList(), Sample),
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

@Preview(widthDp = 400)
@Composable
private fun BorderFinishPickerPreview() =
    TrimLabPreview {
        BorderFinishPicker(
            WallFinish.STACKED_STONE,
            Rgb(0xD5CFC4),
            onPick = {},
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 400)
@Composable
private fun FinishPickerPreview() =
    TrimLabPreview {
        FinishPicker(
            "Finish",
            listOf(WallFinish.RED_BRICK, WallFinish.LIMESTONE),
            WallFinish.LIMESTONE,
            onPick = {},
            nameOf = { it.displayName },
            sampleOf = { it.covering(Sample, Rgb(0xD5CFC4)) },
            Rgb(0xD5CFC4),
            Modifier,
            PaddingValues(horizontal = 16.dp),
        )
    }
