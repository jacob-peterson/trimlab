package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.arranged
import io.github.jacobpeterson.trimlab.model.inPlaceOf
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers

fun WallEditor.setSpeakerStyle(
    layer: LayerId,
    style: SpeakerStyle,
) {
    val design = state.value.design
    val next =
        design.withSpec(layer) { (it as? Speakers)?.let { speakers -> design.arranged(speakers.copy(style = style)) } }
    if (next != null && next != design) edit(next)
}

fun WallEditor.setFurnishing(
    layer: LayerId,
    furnishing: FurnishingSpec,
) {
    val design = state.value.design
    val next = design.withFurnishing(layer) { design.inPlaceOf(it, furnishing) }
    if (next != null && next != design) edit(next)
}

internal fun WallDesign.withFurnishing(
    id: LayerId,
    change: (FurnishingSpec) -> FurnishingSpec,
): WallDesign? = withSpec(id) { (it as? FurnishingSpec)?.let(change) }
