package io.github.jacobpeterson.trimlab.ui.layers

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.layout.Rect
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.HungSpec
import io.github.jacobpeterson.trimlab.model.trim.Mirror
import io.github.jacobpeterson.trimlab.model.trim.MirrorShape
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.model.trim.Vase
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.model.trim.WallArt
import io.github.jacobpeterson.trimlab.scene.SceneBuilder
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.format.displayName
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview

internal val FurnishingSpec.hasLooks: Boolean get() = this is HungSpec || this is Sconces || this is Vase

@Composable
internal fun FurnishingLooks(
    spec: FurnishingSpec,
    finish: Finish,
    onPick: (FurnishingSpec) -> Unit,
) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    when (spec) {
        is WallArt -> {
            LookPicker("Picture", ArtPicture.entries, spec.picture, { it.displayName }, finish, {
                WallArt.of(it)
            }) { onPick(spec.withPicture(it)) }
            ArrangementPicker(spec, onPick)
        }

        is Mirror -> {
            LookPicker("Shape", MirrorShape.entries, spec.shape, { it.displayName }, finish, {
                Mirror.of(it)
            }) { onPick(spec.withShape(it)) }
            ArrangementPicker(spec, onPick)
        }

        is Sconces -> {
            LookPicker("Style", SconceStyle.entries, spec.style, { it.displayName }, finish, {
                Sconces.of(it).copy(isPair = false)
            }) { onPick(spec.withStyle(it)) }
            Section("How many") {
                Segmented(listOf(true, false), spec.isPair, { if (it) "Pair" else "One" }) {
                    onPick(spec.copy(isPair = it))
                }
            }
        }

        is Vase -> {
            LookPicker("Shape", VaseStyle.entries, spec.style, { it.displayName }, finish, {
                Vase.of(it)
            }) { onPick(spec.withStyle(it)) }
            LookPicker("Stems", VaseStems.entries, spec.stems, { it.displayName }, finish, {
                Vase.of(spec.style, it)
            }) { onPick(spec.copy(stems = it)) }
        }

        else -> {}
    }
}

@Composable
private fun ArrangementPicker(
    spec: HungSpec,
    onPick: (FurnishingSpec) -> Unit,
) = Section("Arrangement") {
    Segmented(ArtArrangement.entries, spec.arrangement, { it.displayName }) { onPick(spec.withArrangement(it)) }
}

@Composable
private fun <T> LookPicker(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    finish: Finish,
    sample: (T) -> FurnishingSpec,
    onPick: (T) -> Unit,
) = Section(title) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            Look(label(option), sample(option), finish, option == selected) { if (option != selected) onPick(option) }
        }
    }
}

@Composable
private fun Look(
    name: String,
    sample: FurnishingSpec,
    finish: Finish,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scene = remember(sample, finish) { SceneBuilder().build(sample.alone(finish)) }
    Column(
        Modifier
            .clip(LookShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .border(2.dp, if (selected) colors.primary else Color.Transparent, LookShape)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        WallCanvas(
            scene,
            UnitSystem.IMPERIAL,
            Modifier.size(LookSize).clip(LookShape).clearAndSetSemantics {},
            frame = sample.closeUp,
        )
        Text(name, style = MaterialTheme.typography.bodySmall)
    }
}

private val LookShape = RoundedCornerShape(10.dp)
private val LookSize = 84.dp

private fun FurnishingSpec.alone(finish: Finish): WallDesign {
    val wall = Wall(longSide * 2, longSide * 2)
    val hung = movedTo(left = longSide - width / 2, bottom = longSide - height / 2)
    return WallDesign(wall, listOf(TrimLayer(LayerId("sample"), hung, finish)), UnitSystem.IMPERIAL)
}

private val FurnishingSpec.closeUp: Rect
    get() = Rect(longSide / 2, longSide / 2, longSide * 3 / 2, longSide * 3 / 2)

private val FurnishingSpec.longSide: Length get() = maxOf(width, height)

@Preview(widthDp = 560)
@Composable
private fun WallArtLooksPreview() =
    TrimLabPreview { FurnishingLooks(WallArt.of(ArtPicture.ABSTRACT), TrimKind.WALL_ART.usualFinish!!) {} }

@Preview(widthDp = 400)
@Composable
private fun MirrorLooksPreview() =
    TrimLabPreview { FurnishingLooks(Mirror.of(MirrorShape.ARCHED), TrimKind.MIRROR.usualFinish!!) {} }

@Preview
@Composable
private fun ArrangementPickerPreview() =
    TrimLabPreview { ArrangementPicker(Mirror.of(MirrorShape.ROUND, ArtArrangement.PAIR)) {} }

@Preview(widthDp = 400)
@Composable
private fun SconceLooksPreview() =
    TrimLabPreview { FurnishingLooks(Sconces.of(SconceStyle.SHADED), TrimKind.SCONCES.usualFinish!!) {} }

@Preview(widthDp = 400)
@Composable
private fun VaseLooksPreview() =
    TrimLabPreview { FurnishingLooks(Vase.of(VaseStyle.URN), TrimKind.VASE.usualFinish!!) {} }

@Preview
@Composable
private fun LookPickerPreview() =
    TrimLabPreview {
        LookPicker("Shape", VaseStyle.entries, VaseStyle.URN, { it.displayName }, StoneBlue, { Vase.of(it) }) {}
    }

@Preview
@Composable
private fun LookPreview() =
    TrimLabPreview { Look("Olive", Vase.of(VaseStyle.ROUND, VaseStems.OLIVE), StoneBlue, selected = true) {} }

private val StoneBlue = Finish.Painted(Rgb(0x7F93A0))
