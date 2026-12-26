package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.model.Finish
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.PhotoLight
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.allows
import io.github.jacobpeterson.trimlab.model.repainted
import io.github.jacobpeterson.trimlab.model.settled
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.style.WallStyle
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.scene.handles.snapGrid
import io.github.jacobpeterson.trimlab.scene.view.WallHole

fun WallEditor.addOpeningsAt(holes: List<WallHole>) {
    val design = state.value.design
    val next = design.withOpeningsAt(holes)
    if (next != design) edit(next)
}

fun WallEditor.setWall(
    width: Length,
    height: Length,
    openingsStretch: Boolean = false,
) {
    val design = state.value.design
    val wall = Wall(width, height)
    edit(if (openingsStretch) design.stretchedTo(wall) else design.copy(wall = wall))
}

fun WallEditor.setColor(
    surface: Surface,
    color: Rgb,
) {
    val design = state.value.design
    val next =
        when (surface) {
            Surface.Wall -> design.copy(wallColor = color)
            Surface.LowerWall -> design.withLowerWall(color = color)
            is Surface.Layer -> design.withLayer(surface.id) { it.copy(finish = it.finish.repainted(color)) }
            is Surface.Opening -> design.withOpening(surface.id) { it.copy(color = color) }
        } ?: return
    edit(next)
}

fun WallEditor.setOverPhoto(
    surface: Surface,
    shown: Boolean,
) {
    val design = state.value.design
    val next =
        when (surface) {
            Surface.Wall, Surface.LowerWall -> design.copy(wallOverPhoto = shown)
            is Surface.Layer -> design.withLayer(surface.id) { it.copy(overPhoto = shown) }
            is Surface.Opening -> design.withOpening(surface.id) { it.copy(overPhoto = shown) }
        } ?: return
    edit(next)
}

fun WallEditor.setMeasurement(
    layer: LayerId,
    measurement: Measurement,
    value: Length,
) {
    val design = state.value.design
    if (!design.allows(layer, measurement, value)) return
    edit(design.withMeasurement(layer, measurement, value) ?: return)
}

fun WallEditor.setSpec(
    layer: LayerId,
    spec: TrimSpec,
) {
    val design = state.value.design
    val next =
        design.withSpec(layer) { before ->
            spec.takeIf { it.kind == before.kind }?.let { design.settled(before, it) }
        }
    if (next != null && next != design) edit(next)
}

fun WallEditor.setBoxRows(
    layer: LayerId,
    rows: Int,
) {
    val design = state.value.design
    val frame = design.layer(layer)?.spec as? PictureFrame ?: return
    val span = design.spanOf(frame.region) ?: return
    val height = span.endInclusive - span.start
    if (rows > frame.rows && rows > frame.mostRowsIn(height)) return
    val stacked = frame.withRows(rows, height)
    val next = stacked.copy(upperRowHeights = stacked.upperRowHeights.map { it.roundTo(design.units.snapGrid) })
    if (next == frame) return
    edit(design.withSpec(layer) { next } ?: return)
}

fun WallEditor.applyStyle(style: WallStyle) {
    select(null)
    edit(style.on(state.value.design))
}

fun WallEditor.setUnits(units: UnitSystem) {
    val design = state.value.design
    edit(design.copy(units = units))
}

fun WallEditor.setFinish(
    layer: LayerId,
    finish: Finish,
) {
    edit(state.value.design.withLayer(layer) { it.copy(finish = finish) } ?: return)
}

fun WallEditor.setWallFinish(finish: WallFinish) = edit(state.value.design.copy(wallFinish = finish))

fun WallEditor.setBorderFinish(
    opening: OpeningId,
    finish: WallFinish?,
) {
    edit(state.value.design.withOpening(opening) { it.copy(borderFinish = finish) } ?: return)
}

fun WallEditor.setLowerWallFinish(finish: WallFinish) = edit(state.value.design.withLowerWall(finish = finish))

fun WallEditor.setPhotoLight(light: PhotoLight) = edit(state.value.design.copy(photoLight = light))
