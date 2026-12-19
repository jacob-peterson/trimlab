package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.trim.Standard
import io.github.jacobpeterson.trimlab.model.trim.TrimKind
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.scene.Guide

internal val Measurement.displayName: String
    get() = when (this) {
        Measurement.BASEBOARD_HEIGHT -> "Baseboard height"
        Measurement.RAIL_CENTER_HEIGHT -> "Chair rail height"
        Measurement.RAIL_HEIGHT -> "Chair rail size"
    }

internal val TrimKind.displayName: String
    get() = when (this) {
        TrimKind.BASEBOARD -> "Baseboard"
        TrimKind.CHAIR_RAIL -> "Chair rail"
    }

internal val Dimension.displayName: String
    get() = when (this) {
        Dimension.WallWidth -> "Wall width"
        Dimension.WallHeight -> "Wall height"
        is Dimension.Of -> measurement.displayName
    }

internal val Guide.displayName: String
    get() = when (val rule = standard) {
        is Standard.WallHeightFraction -> "${rule.numerator}/${rule.denominator} height"
        is Standard.StockSizes -> "stock size"
    }
