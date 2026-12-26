package io.github.jacobpeterson.trimlab.ui.cutlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.cutlist.Cut
import io.github.jacobpeterson.trimlab.cutlist.EndCut
import io.github.jacobpeterson.trimlab.cutlist.Limewash
import io.github.jacobpeterson.trimlab.cutlist.Masonry
import io.github.jacobpeterson.trimlab.cutlist.Material
import io.github.jacobpeterson.trimlab.cutlist.Notch
import io.github.jacobpeterson.trimlab.cutlist.Paint
import io.github.jacobpeterson.trimlab.cutlist.Purchase
import io.github.jacobpeterson.trimlab.cutlist.Surface
import io.github.jacobpeterson.trimlab.cutlist.Wallpaper
import io.github.jacobpeterson.trimlab.cutlist.WallpaperRollLength
import io.github.jacobpeterson.trimlab.cutlist.WallpaperRollWidth
import io.github.jacobpeterson.trimlab.cutlist.WoodFinish
import io.github.jacobpeterson.trimlab.cutlist.buyList
import io.github.jacobpeterson.trimlab.cutlist.limewashes
import io.github.jacobpeterson.trimlab.cutlist.masonry
import io.github.jacobpeterson.trimlab.cutlist.paints
import io.github.jacobpeterson.trimlab.cutlist.wallpapers
import io.github.jacobpeterson.trimlab.cutlist.woodFinishes
import io.github.jacobpeterson.trimlab.editor.EditorState
import io.github.jacobpeterson.trimlab.layout.Part
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.ui.EditingScreen
import io.github.jacobpeterson.trimlab.ui.SampleDesigns
import io.github.jacobpeterson.trimlab.ui.canvas.WallCanvas
import io.github.jacobpeterson.trimlab.ui.canvas.toTapeline
import io.github.jacobpeterson.trimlab.ui.color.LocalSavedColors
import io.github.jacobpeterson.trimlab.ui.color.PaintColor
import io.github.jacobpeterson.trimlab.ui.color.colorName
import io.github.jacobpeterson.trimlab.ui.design.displayName
import io.github.jacobpeterson.trimlab.ui.displayName
import io.github.jacobpeterson.trimlab.ui.nameOf
import io.github.jacobpeterson.trimlab.ui.theme.TrimLabPreview
import kotlin.math.ceil

@Composable
fun CutListScreen(
    state: EditorState,
    onClose: () -> Unit,
    wallHeight: Dp,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val design = state.design
    val format = remember(design.units) { MeasurementFormat(system = design.units.toTapeline()) }
    val buyList = remember(state.cutList) { state.cutList.buyList() }
    val paints = remember(design) { design.paints() }
    val limewashes = remember(design) { design.limewashes() }
    val wallpapers = remember(design) { design.wallpapers() }
    val masonry = remember(design) { design.masonry() }
    val woodFinishes = remember(design) { design.woodFinishes() }
    val saved = LocalSavedColors.current.colors
    val sides = Modifier.padding(contentPadding)

    EditingScreen(
        title = "Cut list",
        onClose = onClose,
        wallHeight = wallHeight,
        wall = { WallCanvas(scene = state.scene, units = design.units, modifier = it) },
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        if (state.cutList.cuts.isEmpty()) {
            Text(
                "Add trim to see what to cut",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = sides,
            )
            WallpaperSection(wallpapers, design, saved, format, sides)
            MasonrySection(masonry, design, saved, sides)
            return@EditingScreen
        }
        state.cutList.byLayer.forEach { (layer, cuts) ->
            Section(design.nameOf(layer), sides) {
                cuts.forEach { CutRow(it, design, format) }
            }
        }
        HorizontalDivider(sides)
        Section("Buy", sides) {
            buyList.purchases.forEach { PurchaseRow(it, design, format) }
        }
        Section("Paint", sides) {
            paints.forEach { PaintRow(it, design, saved) }
            limewashes.forEach { LimewashRow(it, design, saved) }
        }
        WallpaperSection(wallpapers, design, saved, format, sides)
        MasonrySection(masonry, design, saved, sides)
        if (woodFinishes.isNotEmpty()) {
            Section("Wood", sides) {
                woodFinishes.forEach { WoodRow(it, design) }
            }
        }
        if (buyList.leftovers.isNotEmpty()) {
            Section("Offcuts", sides) {
                buyList.leftovers.groupBy { it.material }.forEach { (material, offcuts) ->
                    Line(
                        offcuts.joinToString(", ") { it.length.format(format) },
                        design.nameOf(material, format),
                        tag = OFFCUT,
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(
    title: String,
    modifier: Modifier,
    rows: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        rows()
    }
}

@Composable
private fun CutRow(
    cut: Cut,
    design: WallDesign,
    format: MeasurementFormat,
) {
    Line(
        "${cut.quantity} × ${cut.length.format(format)}",
        design.nameOf(cut.material, format),
        (listOf(cut.ends.displayName) + cut.notches.map { it.displayName(format) }).joinToString(" · "),
        tag = CUT,
    )
}

@Composable
private fun PurchaseRow(
    purchase: Purchase,
    design: WallDesign,
    format: MeasurementFormat,
) {
    Line(
        "${purchase.count} × ${purchase.stock.stockName(design.units, format)}",
        design.nameOf(purchase.material, format),
        if (purchase.spare > 0) "${purchase.spare} spare" else "",
        tag = PURCHASE,
    )
}

@Composable
private fun PaintRow(
    paint: Paint,
    design: WallDesign,
    saved: List<PaintColor>,
) {
    Line(
        colorName(paint.color, saved),
        paint.sheen.displayName,
        paint.surfaces.joinToString(", ") { design.nameOf(it) },
        tag = PAINT,
    )
}

@Composable
private fun LimewashRow(
    limewash: Limewash,
    design: WallDesign,
    saved: List<PaintColor>,
) {
    Line(
        colorName(limewash.color, saved),
        WallFinish.LIMEWASH.displayName,
        limewash.surfaces.joinToString(", ") { design.nameOf(it) },
        tag = PAINT,
    )
}

@Composable
private fun WallpaperSection(
    wallpapers: List<Wallpaper>,
    design: WallDesign,
    saved: List<PaintColor>,
    format: MeasurementFormat,
    modifier: Modifier,
) {
    if (wallpapers.isEmpty()) return
    Section("Wallpaper", modifier) {
        wallpapers.forEach { paper ->
            Line(
                if (paper.rolls == 1) "1 roll" else "${paper.rolls} rolls",
                "${paper.pattern.displayName}, ${colorName(paper.color, saved)}",
                paper.surfaces.joinToString(", ") { design.nameOf(it) },
                tag = WALLPAPER,
            )
        }
        Text(
            "For rolls ${WallpaperRollWidth.format(format)} × ${WallpaperRollLength.format(format)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MasonrySection(
    masonry: List<Masonry>,
    design: WallDesign,
    saved: List<PaintColor>,
    modifier: Modifier,
) {
    if (masonry.isEmpty()) return
    Section("Brick and stone", modifier) {
        masonry.forEach { material ->
            val color = if (material.material.ownColor == null) ", ${colorName(material.color, saved)}" else ""
            Line(
                material.squareInches.areaIn(design.units),
                material.material.displayName + color,
                material.surfaces.joinToString(", ") { design.nameOf(it) },
                tag = MASONRY,
            )
        }
        Text(
            "Not counting doors, windows and other openings. Buy about 10% extra for cuts.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Double.areaIn(units: UnitSystem): String =
    when (units) {
        UnitSystem.IMPERIAL -> "${ceil(this / SQUARE_INCHES_PER_FOOT).toInt()} sq ft"
        UnitSystem.METRIC -> "${ceil(this * SQUARE_METERS_PER_INCH * TENTHS) / TENTHS} m²"
    }

@Composable
private fun WoodRow(
    finish: WoodFinish,
    design: WallDesign,
) {
    Line(
        finish.wood.displayName,
        finish.wood.sheen.displayName,
        finish.surfaces.joinToString(", ") { design.nameOf(it) },
        tag = WOOD,
    )
}

@Composable
private fun Line(
    amount: String,
    material: String,
    detail: String = "",
    tag: String,
) {
    Row(
        Modifier.fillMaxWidth().testTag(tag).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(amount, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(material, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
        Text(
            detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

internal fun Notch.displayName(format: MeasurementFormat): String =
    "notch ${width.format(format)} × ${depth.format(format)} at ${at.format(format)}"

internal val EndCut.displayName: String
    get() =
        when (this) {
            EndCut.SQUARE -> "Square"
            EndCut.MITER -> "$degrees° miters"
            EndCut.MITER_AND_SQUARE -> "$degrees° miter, square"
        }

internal fun WallDesign.nameOf(
    material: Material,
    format: MeasurementFormat,
): String {
    val piece =
        when (material.part) {
            Part.RUN -> {
                nameOfRun(material.layer)
            }

            Part.BOX -> {
                "molding"
            }

            Part.BEADED_BOARD -> {
                "bead board"
            }

            Part.CASING_LEG, Part.CASING_SIDE, Part.CASING_HEAD, Part.CASING_SILL -> {
                "casing"
            }

            Part.SHELF -> {
                nameOfShelf(material.layer, format)
            }

            Part.BATTEN, Part.SLAT, Part.RAIL, Part.BOARD, Part.BEAD, Part.CAP, Part.BACKING,
            Part.CABINET_BACK, Part.CABINET_SIDE, Part.CABINET_SHELF, Part.CABINET_STILE, Part.CABINET_RAIL,
            Part.COUNTERTOP, Part.DOOR_PANEL, Part.DOOR_STILE, Part.DOOR_RAIL, Part.DOOR_PULL,
            Part.SHELF_CONTENTS, Part.TELEVISION, Part.SPEAKER, Part.SOUNDBAR, Part.ART, Part.SCONCE, Part.VASE,
            -> {
                material.part.name
                    .lowercase()
                    .replace('_', ' ')
            }

            Part.MANTEL_LEG, Part.MANTEL_HEADER, Part.MANTEL_SHELF -> {
                nameOfMantelPiece(material, format)
            }
        }
    return "${material.face.format(format)} $piece"
}

private fun WallDesign.nameOfRun(layer: LayerId): String =
    layer(layer)
        ?.spec
        ?.kind
        ?.displayName
        ?.lowercase() ?: "trim"

private fun WallDesign.nameOfShelf(
    layer: LayerId,
    format: MeasurementFormat,
): String =
    (layer(layer)?.spec as? Shelves)?.let { "× ${it.thickness.format(format)} floating shelf" } ?: "floating shelf"

private fun WallDesign.nameOfMantelPiece(
    material: Material,
    format: MeasurementFormat,
): String {
    val mantel = layer(material.layer)?.spec as? Mantel
    return when (material.part) {
        Part.MANTEL_LEG -> "mantel leg"
        Part.MANTEL_HEADER -> "mantel header"
        else -> mantel?.let { "× ${it.shelfThickness.format(format)} mantel shelf" } ?: "mantel shelf"
    }
}

private fun WallDesign.nameOf(surface: Surface): String =
    when (surface) {
        Surface.Wall -> "Wall"
        Surface.LowerWall -> "Lower wall"
        is Surface.Layer -> nameOf(surface.id)
        is Surface.Opening -> nameOf(surface.id)
    }

private fun Length.stockName(
    units: UnitSystem,
    format: MeasurementFormat,
): String =
    when (units) {
        UnitSystem.IMPERIAL -> "${ticks / Length.feetAndInches(1).ticks} ft"
        UnitSystem.METRIC -> format(format)
    }

internal const val CUT = "cut"
internal const val PURCHASE = "purchase"
internal const val OFFCUT = "offcut"
internal const val PAINT = "paint"
internal const val WOOD = "wood"
internal const val WALLPAPER = "wallpaper"
internal const val MASONRY = "masonry"
private const val SQUARE_INCHES_PER_FOOT = 144
private const val SQUARE_METERS_PER_INCH = 0.00064516
private const val TENTHS = 10

@Preview(widthDp = 400, heightDp = 900)
@Composable
private fun CutListScreenPreview() =
    TrimLabPreview {
        CutListScreen(
            SampleDesigns.state(SampleDesigns.pictureFrameWall),
            onClose = {},
            wallHeight = 200.dp,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }

@Preview(widthDp = 400, heightDp = 600)
@Composable
private fun EmptyCutListScreenPreview() =
    TrimLabPreview {
        CutListScreen(
            SampleDesigns.state(SampleDesigns.emptyWall),
            onClose = {},
            wallHeight = 200.dp,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
