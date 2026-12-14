package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.tapeline.Length
import io.github.jacobpeterson.trimlab.model.LayerId
import io.github.jacobpeterson.trimlab.model.Rgb
import io.github.jacobpeterson.trimlab.model.TrimLayer
import io.github.jacobpeterson.trimlab.model.UnitSystem
import io.github.jacobpeterson.trimlab.model.Wall
import io.github.jacobpeterson.trimlab.model.WallDesign
import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Profile

/** Designs to show until the editor owns one: an empty 12' by 8' wall, and the same wall with a baseboard and chair rail. */
internal object SampleDesigns {
    private val wall = Wall(width = Length.feetAndInches(12), height = Length.feetAndInches(8))
    private val trimWhite = Rgb(0xFAF8F4)

    val emptyWall = WallDesign(wall, emptyList(), UnitSystem.IMPERIAL)

    val chairRailWall = emptyWall.copy(
        layers = listOf(
            TrimLayer(LayerId("baseboard"), Baseboard(Length.inches(5), Profile.BEVELED), trimWhite),
            TrimLayer(LayerId("chair-rail"), ChairRail.forWall(wall, Length.inches(3), Profile.ROUNDED), trimWhite),
        ),
    )
}
