package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents

fun WallEditor.setBuiltInStyle(
    layer: LayerId,
    style: BuiltInStyle,
) {
    val design = state.value.design
    val next = design.withBuiltIn(layer) { it.withStyle(style) } ?: return
    if (next != design) edit(next)
}

fun WallEditor.setBayCount(
    layer: LayerId,
    count: Int,
) {
    val design = state.value.design
    val next = design.withBuiltIn(layer) { it.withBays(count) } ?: return
    if (next != design) edit(next)
}

fun WallEditor.setShelfContents(
    layer: LayerId,
    contents: ShelfContents,
) {
    val design = state.value.design
    val next = design.withBuiltIn(layer) { it.copy(contents = contents) } ?: return
    if (next != design) edit(next)
}

internal fun WallDesign.withBuiltIn(
    id: LayerId,
    change: (BuiltIn) -> BuiltIn,
): WallDesign? = withSpec(id) { (it as? BuiltIn)?.let(change) }
