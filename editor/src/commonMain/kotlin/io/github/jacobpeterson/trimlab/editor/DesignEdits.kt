package io.github.jacobpeterson.trimlab.editor

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.Precision
import io.github.jacobpeterson.trimlab.layout.frameCornerOf
import io.github.jacobpeterson.trimlab.layout.layout
import io.github.jacobpeterson.trimlab.layout.wideColumnOf
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.Opening
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.ceiling
import io.github.jacobpeterson.trimlab.model.framesPlaced
import io.github.jacobpeterson.trimlab.model.spanOf
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.FurnishingSpec
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.PanelSpec
import io.github.jacobpeterson.trimlab.model.trim.PictureFrame
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trim.WainscotSpec
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.scene.handles.snapGrid

internal fun WallDesign.withLowerWall(
    color: Rgb = lowerWallColor ?: wallColor,
    finish: WallFinish = if (lowerWallColor == null) wallFinish else lowerWallFinish,
) = copy(lowerWallColor = color, lowerWallFinish = finish)

internal fun WallDesign.moved(
    handle: HandleId,
    from: Length,
    to: Length,
): WallDesign =
    when (handle) {
        HandleId.WallWidth -> copy(wall = wall.copy(width = to))
        HandleId.WallHeight -> copy(wall = wall.copy(height = to))
        is HandleId.Of -> withMeasurement(handle.layer, handle.measurement, to)
        is HandleId.TopMargin -> withFrame(handle.layer) { it.copy(topMargin = it.topMargin - (to - from)) }
        is HandleId.CrownDrop -> withMeasurement(handle.layer, Measurement.CROWN_DROP, wall.height - to)
        is HandleId.MantelShelf -> withSpec(handle.layer) { (it as? Mantel)?.run { copy(rise = rise + (to - from)) } }
        is HandleId.ShelvesPosition -> withShelves(handle.layer) { it.copy(left = to - it.width / 2) }
        is HandleId.ShelfWidth -> withShelves(handle.layer) { it.copy(width = to - it.left) }
        is HandleId.ShelfGap -> withShelves(handle.layer) { it.withLowestAt(to).evenlySpaced(units.snapGrid) }
        is HandleId.BuiltInPosition -> withBuiltIn(handle.layer) { it.copy(left = to - it.width / 2) }
        is HandleId.BuiltInWidth -> withBuiltIn(handle.layer) { it.withWidth(to - it.left) }
        is HandleId.FurnishingPosition -> withFurnishing(handle.layer) { it.movedTo(left = it.left + (to - from)) }
        is HandleId.FurnishingHeight -> withFurnishing(handle.layer) { it.movedTo(bottom = to) }
        is HandleId.FurnishingCorner -> withFurnishing(handle.layer) { it.withCornerAt(handle, to) }
        is HandleId.FurnishingEdge -> withFurnishing(handle.layer) { it.withEdgeAt(handle, to) }
        is HandleId.BoxCount -> withFrame(handle.layer) { it.widenedBy(to - from, wall.width) }
        is HandleId.FrameCorner -> withFrameCornerMoved(handle, to - from)
        is HandleId.WideColumn -> withWideColumnMoved(handle.layer, to - from)
        is HandleId.RowSplit -> withFrame(handle.layer) { it.withSplitMoved(handle.split, to - from) }
        is HandleId.OpeningPosition -> withOpening(handle.opening) { it.copy(left = to - it.width / 2) }
        is HandleId.OpeningSill -> withOpening(handle.opening) { it.copy(bottom = to) }
        is HandleId.OpeningWidth -> withOpening(handle.opening) { it.copy(width = to - it.left) }
        is HandleId.OpeningHeight -> withOpening(handle.opening) { it.copy(height = to - it.bottom) }
        is HandleId.TileWidth -> withOpening(handle.opening) { it.copy(tileWidth = to - it.left) }
    } ?: this

private fun WallDesign.withShelves(
    id: LayerId,
    change: (Shelves) -> Shelves,
): WallDesign? = withSpec(id) { (it as? Shelves)?.let(change) }

private fun Shelves.evenlySpaced(grid: Precision): Shelves = copy(gap = gap.roundTo(grid))

internal fun WallDesign.withLayer(
    id: LayerId,
    change: (TrimLayer) -> TrimLayer,
): WallDesign? {
    if (layer(id) == null) return null
    return copy(layers = layers.map { if (it.id == id) change(it) else it })
}

internal fun WallDesign.withOpening(
    id: OpeningId,
    change: (Opening) -> Opening,
): WallDesign? {
    if (opening(id) == null) return null
    return copy(openings = openings.map { if (it.id == id) change(it) else it })
}

private fun WallDesign.withFrame(
    layer: LayerId,
    change: (PictureFrame) -> PictureFrame?,
): WallDesign? = withSpec(layer) { (it as? PictureFrame)?.let(change) }

internal fun WallDesign.withFramesRefittedFrom(before: WallDesign): WallDesign =
    copy(
        layers =
            layers.map { layer ->
                val spec = layer.spec as? PictureFrame ?: return@map layer
                val earlier = before.layer(layer.id)?.spec as? PictureFrame ?: return@map layer
                val frame = spec.withWideColumnRefitted(earlier, before.wall.width, wall.width, units.snapGrid)
                val region = earlier.region
                val from = before.spanOf(region) ?: return@map layer.copy(spec = frame)
                val to = spanOf(frame.region) ?: return@map layer.copy(spec = frame)
                val refitted =
                    frame.withRowsRefitted(
                        from.endInclusive - from.start,
                        to.endInclusive - to.start,
                        units.snapGrid,
                    )
                layer.copy(spec = refitted)
            },
    ).withWideColumnsAsDrawn()

private fun WallDesign.withWideColumnsAsDrawn(): WallDesign {
    if (layers.none { (it.spec as? PictureFrame)?.wideColumn != null }) return this
    val layout = layout()
    return copy(
        layers =
            layers.map { layer ->
                val frame = layer.spec as? PictureFrame ?: return@map layer
                val drawn = layout.wideColumnOf(layer.id, frame)?.width ?: return@map layer
                layer.copy(spec = frame.withWideColumnOf(drawn))
            },
    )
}

private fun WallDesign.withFrameCornerMoved(
    corner: HandleId.FrameCorner,
    by: Length,
): WallDesign? =
    withFrame(corner.layer) { frame ->
        val place = layout().frameCornerOf(corner.layer, frame, corner.onLeft, corner.onTop) ?: return@withFrame null
        val inwards = if (corner.onLeft) by else -by
        val offsets = frame.offsets
        when {
            place.isBesideOpening -> frame.copy(offsets = offsets.copy(opening = offsets.opening + inwards))
            corner.onLeft -> frame.withMargins(frame.leftMargin + inwards, frame.rightMargin)
            else -> frame.withMargins(frame.leftMargin, frame.rightMargin + inwards)
        }
    }

private fun WallDesign.withWideColumnMoved(
    layer: LayerId,
    by: Length,
): WallDesign? =
    withFrame(layer) { frame ->
        layout().wideColumnOf(layer, frame)?.let {
            frame.withWideColumnOf(it.widthWithEdgeMoved(by).roundTo(units.snapGrid))
        }
    }

private fun PictureFrame.withWideColumnOf(width: Length): PictureFrame =
    copy(wideColumn = wideColumn?.copy(width = width))

internal fun WallDesign.withMeasurement(
    layer: LayerId,
    measurement: Measurement,
    value: Length,
): WallDesign? =
    withSpec(layer) {
        val fillsTheWall = measurement == Measurement.PANEL_HEIGHT && value >= ceiling()
        when {
            fillsTheWall && it is WainscotSpec -> it.withTop(null)
            it is PictureFrame -> framesPlaced(it, measurement, value) ?: it.withMeasurement(measurement, value)
            else -> it.withMeasurement(measurement, value)
        }
    }

internal fun WallDesign.withSpec(
    layer: LayerId,
    change: (TrimSpec) -> TrimSpec?,
): WallDesign? {
    val spec = layer(layer)?.spec?.let(change) ?: return null
    return copy(layers = layers.map { if (it.id == layer) it.copy(spec = spec) else it })
}

private fun WallDesign.withBuiltIn(
    id: LayerId,
    change: (BuiltIn) -> BuiltIn,
): WallDesign? = withSpec(id) { (it as? BuiltIn)?.let(change) }

private fun WallDesign.withFurnishing(
    id: LayerId,
    change: (FurnishingSpec) -> FurnishingSpec,
): WallDesign? = withSpec(id) { (it as? FurnishingSpec)?.let(change) }
