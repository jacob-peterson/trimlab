package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.tapeline.MeasurementFormat
import io.github.jacobpeterson.tapeline.format
import io.github.jacobpeterson.trimlab.measure.ScanFailure
import io.github.jacobpeterson.trimlab.model.DesignProblem
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.OpeningId
import io.github.jacobpeterson.trimlab.model.OpeningKind
import io.github.jacobpeterson.trimlab.model.Sheen
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.model.trim.Region
import io.github.jacobpeterson.trimlab.model.trim.Standard
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.handles.Geometry
import io.github.jacobpeterson.trimlab.scene.handles.Guide
import io.github.jacobpeterson.trimlab.scene.handles.HandleId
import io.github.jacobpeterson.trimlab.ui.cutlist.displayName
import io.github.jacobpeterson.trimlab.ui.cutlist.nameOf
import io.github.jacobpeterson.trimlab.ui.design.displayName

internal val Measurement.displayName: String
    get() =
        when (this) {
            Measurement.BASEBOARD_HEIGHT -> "Baseboard height"
            Measurement.RAIL_CENTER_HEIGHT -> "Chair rail height"
            Measurement.RAIL_HEIGHT -> "Chair rail size"
            Measurement.CROWN_DROP -> "Crown drop"
            Measurement.SIDE_MARGIN -> "Side margin"
            Measurement.BOX_GAP -> "Gap between boxes"
            Measurement.TOP_MARGIN -> "Top margin"
            Measurement.BOTTOM_MARGIN -> "Bottom margin"
            Measurement.MOLDING_WIDTH -> "Molding width"
            Measurement.BATTEN_WIDTH -> "Batten width"
            Measurement.BATTEN_SPACING -> "Batten spacing"
            Measurement.TOP_RAIL_HEIGHT -> "Top rail height"
            Measurement.CAP_HEIGHT -> "Cap height"
            Measurement.BOARD_FACE -> "Board face"
            Measurement.BOARD_GAP -> "Gap between boards"
            Measurement.BEAD_SPACING -> "Bead spacing"
            Measurement.BOARD_WIDTH -> "Board width"
            Measurement.CASING_WIDTH -> "Casing width"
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
            TrimKind.CASING -> "Casing"
        }

internal val Profile.displayName: String
    get() =
        when (this) {
            Profile.FLAT -> "Flat"
            Profile.BEVELED -> "Beveled"
            Profile.ROUNDED -> "Rounded"
            Profile.COLONIAL -> "Colonial"
        }

internal val Sheen.displayName: String
    get() =
        when (this) {
            Sheen.FLAT -> "Flat"
            Sheen.EGGSHELL -> "Eggshell"
            Sheen.SATIN -> "Satin"
            Sheen.SEMI_GLOSS -> "Semi-gloss"
        }

internal val ScanFailure.displayName: String
    get() =
        when (this) {
            ScanFailure.CAMERA_DENIED -> {
                "TrimLab needs the camera to measure. Tap Measure to allow it, or type the size."
            }

            ScanFailure.CAMERA_BLOCKED -> {
                "Camera access is off for TrimLab. Turn it on in Settings, or type the size."
            }

            ScanFailure.AR_UNAVAILABLE -> {
                "This phone can't measure with AR. Type the size instead."
            }

            ScanFailure.NO_WALL -> {
                "Couldn't find the wall. Try again in brighter light, or type the size."
            }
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
            is HandleId.BaseboardHeight -> Measurement.BASEBOARD_HEIGHT.displayName
            is HandleId.ChairRailHeight -> Measurement.RAIL_CENTER_HEIGHT.displayName
            is HandleId.CrownDrop -> Measurement.CROWN_DROP.displayName
            is HandleId.TopMargin -> Measurement.TOP_MARGIN.displayName
            is HandleId.BottomMargin -> Measurement.BOTTOM_MARGIN.displayName
            is HandleId.BoxCount -> "Box count"
            is HandleId.SideMargin -> Measurement.SIDE_MARGIN.displayName
            is HandleId.BoxGap -> Measurement.BOX_GAP.displayName
            is HandleId.RowSplit -> "Split between rows ${split + 1} and ${split + 2}"
            is HandleId.BattenSpacing -> Measurement.BATTEN_SPACING.displayName
            is HandleId.BoardFace -> Measurement.BOARD_FACE.displayName
            is HandleId.BeadSpacing -> Measurement.BEAD_SPACING.displayName
            is HandleId.OpeningPosition -> "Opening position"
            is HandleId.OpeningSill -> "Opening sill height"
            is HandleId.OpeningWidth -> "Opening width"
            is HandleId.OpeningHeight -> "Opening height"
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
                    Geometry.UPPER_THIRD -> "upper box 1/3"
                    Geometry.CEILING_HEIGHT -> "standard ceiling"
                    Geometry.CENTRE_BEAD -> "centre bead"
                    Geometry.FLOOR -> "floor"
                    Geometry.IN_LINE -> "in line"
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
            OpeningKind.WINDOW -> "Window"
            OpeningKind.OUTLET -> "Outlet"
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
            when (side) {
                DesignProblem.Side.TOP -> "${design.nameOf(layerId)} runs ${overshoot.format(format)} above the ceiling"

                DesignProblem.Side.BOTTOM -> "${design.nameOf(
                    layerId,
                )} runs ${overshoot.format(format)} below the floor"
            }
        }

        is DesignProblem.RailOverlapsBaseboard -> {
            "${design.nameOf(layerId)} overlaps the ${design.nameOf(baseboardId).lowercase()}"
        }

        is DesignProblem.CrownOverlaps -> {
            "${design.nameOf(layerId)} overlaps the ${design.nameOf(otherId).lowercase()}"
        }

        is DesignProblem.BattensDoNotFit -> {
            "${design.nameOf(layerId)} has no room for a batten at each end"
        }

        is DesignProblem.BoxTooSmall -> {
            "${design.nameOf(layerId)} are too small for ${moldingWidth.format(format)} molding"
        }

        is DesignProblem.OpeningSizeNotPositive -> {
            "${design.nameOf(openingId)} needs a width and a height"
        }

        is DesignProblem.OpeningOutsideWall -> {
            "${design.nameOf(openingId)} goes past the edge of the wall"
        }

        is DesignProblem.OpeningsOverlap -> {
            "${design.nameOf(openingId)} overlaps the ${design.nameOf(otherId).lowercase()}"
        }
    }
