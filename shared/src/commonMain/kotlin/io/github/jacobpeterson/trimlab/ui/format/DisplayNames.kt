package io.github.jacobpeterson.trimlab.ui.format

import io.github.jacobpeterson.tapeline.ImperialStyle
import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.model.DesignProblem
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.model.Wood
import io.github.jacobpeterson.trimlab.model.style.WallStyle
import io.github.jacobpeterson.trimlab.model.trim.ArtArrangement
import io.github.jacobpeterson.trimlab.model.trim.ArtPicture
import io.github.jacobpeterson.trimlab.model.trim.BuiltIn
import io.github.jacobpeterson.trimlab.model.trim.BuiltInStyle
import io.github.jacobpeterson.trimlab.model.trim.MantelStyle
import io.github.jacobpeterson.trimlab.model.trim.MirrorShape
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.SconceStyle
import io.github.jacobpeterson.trimlab.model.trim.Sconces
import io.github.jacobpeterson.trimlab.model.trim.ShelfContents
import io.github.jacobpeterson.trimlab.model.trim.Shelves
import io.github.jacobpeterson.trimlab.model.trim.Slats
import io.github.jacobpeterson.trimlab.model.trim.SpeakerStyle
import io.github.jacobpeterson.trimlab.model.trim.Speakers
import io.github.jacobpeterson.trimlab.model.trim.Standard
import io.github.jacobpeterson.trimlab.model.trim.Television
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.model.trim.TrimSpec
import io.github.jacobpeterson.trimlab.model.trim.VaseStems
import io.github.jacobpeterson.trimlab.model.trim.VaseStyle
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId

internal val Measurement.displayName: String
    get() =
        when (this) {
            Measurement.BASEBOARD_HEIGHT -> "Baseboard height"
            Measurement.RAIL_CENTER_HEIGHT -> "Chair rail height"
            Measurement.RAIL_HEIGHT -> "Chair rail size"
            Measurement.CROWN_DROP -> "Crown drop"
            Measurement.SIDE_MARGIN -> "Side margin"
            Measurement.BOX_GAP -> "Gap between boxes"
            Measurement.INNER_BOX_GAP -> "Gap to inner box"
            Measurement.WIDE_COLUMN_WIDTH -> "Wide column width"
            Measurement.FRAMES_WIDTH -> "Width"
            Measurement.FRAME_HEIGHT -> "Height"
            Measurement.FRAMES_FROM_LEFT -> "From left"
            Measurement.FRAMES_FROM_FLOOR -> "From floor"
            Measurement.TOP_MARGIN -> "Top margin"
            Measurement.BOTTOM_MARGIN -> "Bottom margin"
            Measurement.MOLDING_WIDTH -> "Molding width"
            Measurement.PANEL_HEIGHT -> "Panel height"
            Measurement.BATTEN_WIDTH -> "Batten width"
            Measurement.BATTEN_SPACING -> "Batten spacing"
            Measurement.TOP_RAIL_HEIGHT -> "Top rail height"
            Measurement.CAP_HEIGHT -> "Cap height"
            Measurement.BOARD_FACE -> "Board face"
            Measurement.BOARD_GAP -> "Gap between boards"
            Measurement.BEAD_SPACING -> "Bead spacing"
            Measurement.BOARD_WIDTH -> "Board width"
            Measurement.SLAT_WIDTH -> "Slat width"
            Measurement.SLAT_GAP -> "Gap between slats"
            Measurement.ROW_SPACING -> "Row spacing"
            Measurement.CASING_WIDTH -> "Casing width"
            Measurement.MANTEL_LEG_WIDTH -> "Leg width"
            Measurement.MANTEL_RISE -> "Shelf above border"
            Measurement.SHELF_THICKNESS -> "Shelf thickness"
            Measurement.SHELF_OVERHANG -> "Shelf overhang"
            Measurement.SHELF_DEPTH -> "Shelf depth"
            Measurement.SHELF_WIDTH -> "Shelf width"
            Measurement.SHELF_GAP -> "Space between shelves"
            Measurement.SHELVES_FROM_LEFT -> "From left"
            Measurement.SHELVES_FROM_FLOOR -> "From floor"
            Measurement.BUILT_IN_WIDTH -> "Width"
            Measurement.BUILT_IN_HEIGHT -> "Height"
            Measurement.CABINET_HEIGHT -> "Cabinet height"
            Measurement.CABINET_DEPTH -> "Cabinet depth"
            Measurement.BUILT_IN_FROM_LEFT -> "From left"
            Measurement.SCREEN_SIZE -> "Screen size"
            Measurement.FURNISHING_GAP -> "Space between"
            Measurement.FURNISHING_WIDTH -> "Width"
            Measurement.FURNISHING_HEIGHT -> "Height"
            Measurement.FURNISHING_FROM_LEFT -> "From left"
            Measurement.FURNISHING_FROM_FLOOR -> "From floor"
        }

internal val TrimKind.displayName: String
    get() =
        when (this) {
            TrimKind.BASEBOARD -> "Baseboard"
            TrimKind.CHAIR_RAIL -> "Chair rail"
            TrimKind.CROWN -> "Crown"
            TrimKind.PICTURE_FRAME -> "Picture frames"
            TrimKind.BOARD_AND_BATTEN -> "Board and batten"
            TrimKind.SHIPLAP -> "Shiplap"
            TrimKind.BEAD_BOARD -> "Bead board"
            TrimKind.SLATS -> "Vertical slats"
            TrimKind.GRID_PANEL -> "Grid panels"
            TrimKind.CASING -> "Casing"
            TrimKind.MANTEL -> "Mantel"
            TrimKind.SHELVES -> "Floating shelves"
            TrimKind.BUILT_IN -> "Built-in cabinets"
            TrimKind.TELEVISION -> "TV"
            TrimKind.SPEAKERS -> "Speakers"
            TrimKind.WALL_ART -> "Wall art"
            TrimKind.MIRROR -> "Mirror"
            TrimKind.SCONCES -> "Sconces"
            TrimKind.VASE -> "Vase"
        }

internal val WallStyle.displayName: String
    get() =
        when (this) {
            WallStyle.MODERN_FARMHOUSE -> "Modern farmhouse"
            WallStyle.PARISIAN -> "Parisian apartment"
            WallStyle.JAPANDI -> "Japandi media wall"
            WallStyle.MOODY_LIBRARY -> "Moody library"
            WallStyle.CLASSIC_COLONIAL -> "Classic colonial"
            WallStyle.CRAFTSMAN -> "Craftsman"
            WallStyle.WARM_MINIMAL -> "Warm minimal"
            WallStyle.ENGLISH_COTTAGE -> "English cottage"
            WallStyle.INDUSTRIAL_LOFT -> "Industrial loft"
            WallStyle.COASTAL -> "Coastal"
            WallStyle.COLOR_DRENCHED -> "Color drenched"
        }

internal val Profile.displayName: String
    get() =
        when (this) {
            Profile.COLONIAL -> "Colonial"
            Profile.CRAFTSMAN -> "Craftsman"
            Profile.FLAT -> "Flat"
            Profile.ROUNDED -> "Rounded"
            Profile.BEVELED -> "Beveled"
            Profile.COVE -> "Cove"
        }

internal val MantelStyle.displayName: String
    get() =
        when (this) {
            MantelStyle.SURROUND -> "Surround"
            MantelStyle.BEAM -> "Beam"
        }

internal val BuiltInStyle.displayName: String
    get() =
        when (this) {
            BuiltInStyle.SHELVES_OVER_CABINETS -> "Both"
            BuiltInStyle.CABINETS -> "Cabinets"
            BuiltInStyle.BOOKCASE -> "Shelves"
        }

internal val ShelfContents.displayName: String
    get() =
        when (this) {
            ShelfContents.EMPTY -> "Empty"
            ShelfContents.BOOKS -> "Books"
            ShelfContents.STYLED -> "Styled"
        }

internal val SpeakerStyle.displayName: String
    get() =
        when (this) {
            SpeakerStyle.SOUNDBAR -> "Soundbar"
            SpeakerStyle.BOOKSHELF -> "Bookshelf"
            SpeakerStyle.TOWERS -> "Towers"
        }

internal val ArtPicture.displayName: String
    get() =
        when (this) {
            ArtPicture.ABSTRACT -> "Abstract"
            ArtPicture.LANDSCAPE -> "Landscape"
            ArtPicture.BOTANICAL -> "Botanical"
            ArtPicture.LINES -> "Arches"
        }

internal val MirrorShape.displayName: String
    get() =
        when (this) {
            MirrorShape.ARCHED -> "Arched"
            MirrorShape.ROUND -> "Round"
            MirrorShape.RECTANGLE -> "Rectangle"
        }

internal val ArtArrangement.displayName: String
    get() =
        when (this) {
            ArtArrangement.SINGLE -> "One"
            ArtArrangement.PAIR -> "Pair"
            ArtArrangement.TRIO -> "Three"
            ArtArrangement.GRID -> "Grid"
        }

internal val SconceStyle.displayName: String
    get() =
        when (this) {
            SconceStyle.SHADED -> "Shaded"
            SconceStyle.GLOBE -> "Globe"
            SconceStyle.LINEAR -> "Slim bar"
            SconceStyle.DOME -> "Dome"
        }

internal val VaseStyle.displayName: String
    get() =
        when (this) {
            VaseStyle.ROUND -> "Round"
            VaseStyle.URN -> "Urn"
            VaseStyle.BOTTLE -> "Bottle"
            VaseStyle.CYLINDER -> "Cylinder"
        }

internal val VaseStems.displayName: String
    get() =
        when (this) {
            VaseStems.NONE -> "Empty"
            VaseStems.BRANCHES -> "Branches"
            VaseStems.OLIVE -> "Olive"
            VaseStems.PAMPAS -> "Pampas"
        }

internal val Television.sizeName: String get() = screenSize.inInches

internal val Length.inInches: String
    get() = format(MeasurementFormat(imperialStyle = ImperialStyle.DecimalInches))

internal val Wood.displayName: String
    get() =
        when (this) {
            Wood.NATURAL_OAK -> "Natural oak"
            Wood.WALNUT -> "Walnut"
            Wood.BLACK_STAINED -> "Black-stained"
        }

internal val WallFinish.displayName: String
    get() =
        when (this) {
            WallFinish.PAINT -> "Paint"
            WallFinish.LIMEWASH -> "Limewash"
            WallFinish.STRIPES -> "Striped wallpaper"
            WallFinish.TRELLIS -> "Trellis wallpaper"
            WallFinish.LEAVES -> "Leaf wallpaper"
            WallFinish.GRASSCLOTH -> "Grasscloth wallpaper"
            WallFinish.HERRINGBONE -> "Herringbone wallpaper"
            WallFinish.SCALLOPS -> "Scalloped wallpaper"
            WallFinish.POLKA_DOTS -> "Polka dot wallpaper"
            WallFinish.FLORAL -> "Floral wallpaper"
            WallFinish.DAMASK -> "Damask wallpaper"
            WallFinish.PALM -> "Palm leaf wallpaper"
            WallFinish.PAINTED_BRICK -> "Painted brick"
            WallFinish.WHITEWASHED_BRICK -> "Whitewashed brick"
            WallFinish.RED_BRICK -> "Red brick"
            WallFinish.STACKED_STONE -> "Stacked stone"
            WallFinish.FIELDSTONE -> "Fieldstone"
            WallFinish.LIMESTONE -> "Limestone"
        }

internal val Sheen.displayName: String
    get() =
        when (this) {
            Sheen.FLAT -> "Flat"
            Sheen.EGGSHELL -> "Eggshell"
            Sheen.SATIN -> "Satin"
            Sheen.SEMI_GLOSS -> "Semi-gloss"
        }

internal val Region.displayName: String
    get() =
        when (this) {
            Region.BELOW_RAIL -> "below the rail"
            Region.ABOVE_RAIL -> "above the rail"
            Region.FULL_HEIGHT -> "full height"
        }

internal val Dimension.displayName: String
    get() =
        when (this) {
            Dimension.WallWidth -> "Wall width"
            Dimension.WallHeight -> "Wall height"
            is Dimension.Of -> measurement.displayName
        }

internal val HandleId.displayName: String
    get() =
        when (this) {
            HandleId.WallWidth -> Dimension.WallWidth.displayName
            HandleId.WallHeight -> Dimension.WallHeight.displayName
            is HandleId.Of -> handleName
            is HandleId.CrownDrop -> measurement.displayName
            is HandleId.Corner -> "${if (onTop) "Top" else "Bottom"} ${if (onLeft) "left" else "right"} corner"
            is HandleId.WideColumn -> measurement.displayName
            is HandleId.TopMargin -> measurement.displayName
            is HandleId.ShelfWidth -> measurement.displayName
            is HandleId.ShelfGap -> measurement.displayName
            is HandleId.MantelShelf -> measurement.displayName
            is HandleId.BoxCount -> "Box count"
            is HandleId.RowSplit -> "Split between rows ${split + 1} and ${split + 2}"
            is HandleId.OpeningPosition -> "Opening position"
            is HandleId.OpeningSill -> "Opening sill height"
            is HandleId.OpeningWidth -> "Opening width"
            is HandleId.OpeningHeight -> "Opening height"
            is HandleId.ShelvesPosition -> "Shelf position"
            is HandleId.BuiltInPosition -> "Cabinet position"
            is HandleId.BuiltInWidth -> "Cabinet width"
            is HandleId.FurnishingPosition -> "Position"
            is HandleId.FurnishingHeight -> "Height on the wall"
            is HandleId.FurnishingEdge -> if (onTop) "Top edge" else "Bottom edge"
            is HandleId.TileWidth -> "Border width"
        }

private val HandleId.Of.handleName: String
    get() =
        when (measurement) {
            Measurement.SHELVES_FROM_FLOOR -> "Shelf height"
            Measurement.BUILT_IN_HEIGHT -> "Shelves height"
            Measurement.FRAMES_FROM_LEFT -> "Position"
            else -> measurement.displayName
        }

internal val Guide.displayName: String
    get() =
        when (this) {
            is Guide.FromStandard -> {
                when (val rule = standard) {
                    is Standard.WallHeightFraction -> "${rule.numerator}/${rule.denominator} height"
                    is Standard.StockSizes -> "stock size"
                }
            }

            is Guide.FromGeometry -> {
                when (geometry) {
                    Geometry.EQUAL_MARGIN_AND_GAP -> "equal margins and gaps"
                    Geometry.STUD_MARK -> "16\" stud mark"
                    Geometry.STUD_SPACING -> "16\" on centre"
                    Geometry.CENTRED -> "centred"
                    Geometry.EQUAL_ROWS -> "equal rows"
                    Geometry.EQUAL_COLUMNS -> "equal columns"
                    Geometry.UPPER_THIRD -> "upper box 1/3"
                    Geometry.CEILING -> "to the ceiling"
                    Geometry.CEILING_HEIGHT -> "standard ceiling"
                    Geometry.CENTRE_BEAD -> "centre bead"
                    Geometry.FLOOR -> "floor"
                    Geometry.EYE_LEVEL -> "eye level"
                    Geometry.STANDING -> "standing on it"
                    Geometry.WALL_EDGE -> "edge of the wall"
                    Geometry.IN_LINE -> "in line"
                    Geometry.SQUARE -> "squares"
                    Geometry.FIRE_CLEARANCE -> "12\" above the firebox"
                }
            }
        }

internal fun List<TrimLayer>.nameOf(layer: TrimLayer): String {
    val sameKind = filter { it.spec.kind == layer.spec.kind }
    val kind = layer.spec.kind.displayName
    return if (sameKind.size == 1) kind else "$kind ${sameKind.indexOf(layer) + 1}"
}

internal fun WallDesign.nameOf(id: LayerId): String = layer(id)?.let { layers.nameOf(it) } ?: id.value

internal fun WallDesign.nameOf(id: OpeningId): String {
    val opening = opening(id) ?: return id.value
    val sameKind = openings.filter { it.kind == opening.kind }
    val kind = opening.kind.displayName
    return if (sameKind.size == 1) kind else "$kind ${sameKind.indexOf(opening) + 1}"
}

internal val OpeningKind.displayName: String
    get() =
        when (this) {
            OpeningKind.DOOR -> "Door"
            OpeningKind.DOORWAY -> "Doorway"
            OpeningKind.WINDOW -> "Window"
            OpeningKind.FIREPLACE -> "Fireplace"
            OpeningKind.OUTLET -> "Outlet"
        }

private val DesignProblem.Side.beyond: String
    get() =
        when (this) {
            DesignProblem.Side.TOP -> "above the ceiling"
            DesignProblem.Side.BOTTOM -> "below the floor"
            DesignProblem.Side.RIGHT -> "past the end of the wall"
        }

private fun DesignProblem.OfOpening.openingMessage(design: WallDesign): String {
    val name = design.nameOf(openingId)
    return when (this) {
        is DesignProblem.OpeningSizeNotPositive -> "$name needs a width and a height"
        is DesignProblem.OpeningOutsideWall -> "$name goes past the edge of the wall"
        is DesignProblem.OpeningsOverlap -> "$name overlaps the ${design.nameOf(otherId).lowercase()}"
    }
}

private val TrimSpec?.isPlural: Boolean get() =
    this is Shelves || this is BuiltIn || this is Speakers ||
        this is Sconces

private fun DesignProblem.LayerOutOfBounds.overshootMessage(
    design: WallDesign,
    format: MeasurementFormat,
): String {
    val verb = if (design.layer(layerId)?.spec.isPlural) "run" else "runs"
    return "${design.nameOf(layerId)} $verb ${overshoot.format(format)} ${side.beyond}"
}

internal fun DesignProblem.message(
    design: WallDesign,
    format: MeasurementFormat,
): String =
    when (this) {
        is DesignProblem.WallSizeNotPositive -> {
            "The wall needs a width and a height"
        }

        is DesignProblem.DuplicateLayerId -> {
            "Two layers are both called ${layerId.value}"
        }

        is DesignProblem.MeasurementNotPositive -> {
            "${measurement.displayName} must be more than zero"
        }

        is DesignProblem.LayerOutOfBounds -> {
            overshootMessage(design, format)
        }

        is DesignProblem.RailOverlapsBaseboard -> {
            "${design.nameOf(layerId)} overlaps the ${design.nameOf(baseboardId).lowercase()}"
        }

        is DesignProblem.CrownOverlaps -> {
            "${design.nameOf(layerId)} overlaps the ${design.nameOf(otherId).lowercase()}"
        }

        is DesignProblem.BattensDoNotFit -> {
            val name = design.nameOf(layerId)
            val slats = design.layer(layerId)?.spec is Slats
            if (slats) "$name have no room for a slat at each end" else "$name has no room for a batten at each end"
        }

        is DesignProblem.BoxTooSmall -> {
            "${design.nameOf(layerId)} are too small for ${moldingWidth.format(format)} molding"
        }

        is DesignProblem.ShelfTooCloseToFire -> {
            "${design.nameOf(layerId)} shelf should sit at least ${clearance.format(format)} above the firebox"
        }

        is DesignProblem.LayerCrossesOpening -> {
            "${design.nameOf(layerId)} and ${design.nameOf(openingId)} overlap"
        }

        is DesignProblem.OfOpening -> {
            openingMessage(design)
        }
    }
