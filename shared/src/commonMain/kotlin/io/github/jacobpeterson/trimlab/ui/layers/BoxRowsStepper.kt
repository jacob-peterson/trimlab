package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.ui.EditorAction
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

@Composable
fun BoxRowsStepper(
    state: EditorState,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val layer = state.selectedLayer ?: return
    val frame = layer.spec as? PictureFrame ?: return
    val span = state.design.spanOf(frame.region) ?: return
    val most = frame.mostRowsIn(span.endInclusive - span.start)
    CountStepper("Rows", frame.rows, most, {
        onAction(EditorAction.SetBoxRows(layer.id, it))
    }, modifier.padding(contentPadding))
}

@Composable
internal fun ShelfCountStepper(
    state: EditorState,
    layer: TrimLayer,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shelves = layer.spec as? Shelves ?: return
    CountStepper(
        "Shelves",
        shelves.count,
        shelves.mostOn(state.design.wall),
        { onAction(EditorAction.SetSpec(layer.id, shelves.withCount(it, state.design.wall))) },
        modifier,
    )
}

@Composable
internal fun BuiltInCountSteppers(
    layer: LayerId,
    builtIn: BuiltIn,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    CountStepper("Sections", builtIn.bays, builtIn.mostBays, {
        onAction(EditorAction.SetSpec(layer, builtIn.withBays(it)))
    })
    if (builtIn.hasShelves) {
        CountStepper("Shelves", builtIn.shelves, builtIn.mostShelves, {
            onAction(EditorAction.SetSpec(layer, builtIn.withShelves(it)))
        })
    }
}

@Composable
internal fun CountStepper(
    name: String,
    count: Int,
    most: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val noun = name.lowercase()
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        OutlinedButton(
            onClick = { onChange(count - 1) },
            enabled = count > 1,
            modifier = Modifier.semantics { contentDescription = "Fewer $noun" },
        ) { Text("−") }
        Text("$count", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { onChange(count + 1) },
            enabled = count < most,
            modifier = Modifier.semantics { contentDescription = "More $noun" },
        ) { Text("+") }
    }
}

@Preview(widthDp = 360)
@Composable
private fun BoxRowsStepperPreview() =
    TrimLabPreview {
        BoxRowsStepper(
            SampleDesigns.state(
                SampleDesigns.fullHeightFrameWall,
                selection = SampleDesigns.pictureFrames,
            ),
            onAction = {
            },
        )
    }

@Preview(widthDp = 360)
@Composable
private fun FullBoxRowsStepperPreview() =
    TrimLabPreview {
        BoxRowsStepper(
            SampleDesigns.state(
                SampleDesigns.stackedFrameWall,
                selection = SampleDesigns.pictureFrames,
            ),
            onAction = {
            },
        )
    }

@Preview(widthDp = 360)
@Composable
private fun ShelfCountStepperPreview() =
    TrimLabPreview {
        val state = SampleDesigns.state(SampleDesigns.shelvesWall, selection = SampleDesigns.shelves)
        ShelfCountStepper(state, state.selectedLayer!!, onAction = {})
    }

@Preview(widthDp = 360)
@Composable
private fun BuiltInCountSteppersPreview() =
    TrimLabPreview {
        BuiltInCountSteppers(SampleDesigns.builtIn, BuiltIn.forWall(SampleDesigns.builtInWall.wall), onAction = {})
    }

@Preview(widthDp = 360)
@Composable
private fun CountStepperPreview() = TrimLabPreview { CountStepper("Shelves", count = 2, most = 6, onChange = {}) }
