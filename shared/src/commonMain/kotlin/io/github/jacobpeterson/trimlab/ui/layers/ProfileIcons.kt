package io.github.jacobpeterson.trimlab.ui.layers

import io.github.jacobpeterson.trimlab.model.trim.Baseboard
import io.github.jacobpeterson.trimlab.model.trim.Casing
import io.github.jacobpeterson.trimlab.model.trim.ChairRail
import io.github.jacobpeterson.trimlab.model.trim.Crown
import io.github.jacobpeterson.trimlab.model.trim.Mantel
import io.github.jacobpeterson.trimlab.model.trim.MoldingSpec
import io.github.jacobpeterson.trimlab.model.trim.Profile
import io.github.jacobpeterson.trimlab.ui.resources.Res
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_baseboard_beveled
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_baseboard_colonial
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_baseboard_cove
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_baseboard_craftsman
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_baseboard_flat
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_baseboard_rounded
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_casing_beveled
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_casing_colonial
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_casing_cove
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_casing_craftsman
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_casing_flat
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_casing_rounded
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_crown_beveled
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_crown_colonial
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_crown_cove
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_crown_craftsman
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_crown_flat
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_crown_rounded
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_rail_beveled
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_rail_colonial
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_rail_cove
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_rail_craftsman
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_rail_flat
import io.github.jacobpeterson.trimlab.ui.resources.ic_profile_rail_rounded
import org.jetbrains.compose.resources.DrawableResource

internal fun MoldingSpec.iconFor(profile: Profile): DrawableResource =
    when (this) {
        is Baseboard -> profile.onABaseboard
        is ChairRail -> profile.onARail
        is Crown -> profile.onACrown
        is Casing, is Mantel -> profile.onACasing
    }

private val Profile.onABaseboard: DrawableResource
    get() =
        when (this) {
            Profile.FLAT -> Res.drawable.ic_profile_baseboard_flat
            Profile.BEVELED -> Res.drawable.ic_profile_baseboard_beveled
            Profile.ROUNDED -> Res.drawable.ic_profile_baseboard_rounded
            Profile.COLONIAL -> Res.drawable.ic_profile_baseboard_colonial
            Profile.CRAFTSMAN -> Res.drawable.ic_profile_baseboard_craftsman
            Profile.COVE -> Res.drawable.ic_profile_baseboard_cove
        }

private val Profile.onARail: DrawableResource
    get() =
        when (this) {
            Profile.FLAT -> Res.drawable.ic_profile_rail_flat
            Profile.BEVELED -> Res.drawable.ic_profile_rail_beveled
            Profile.ROUNDED -> Res.drawable.ic_profile_rail_rounded
            Profile.COLONIAL -> Res.drawable.ic_profile_rail_colonial
            Profile.CRAFTSMAN -> Res.drawable.ic_profile_rail_craftsman
            Profile.COVE -> Res.drawable.ic_profile_rail_cove
        }

private val Profile.onACrown: DrawableResource
    get() =
        when (this) {
            Profile.FLAT -> Res.drawable.ic_profile_crown_flat
            Profile.BEVELED -> Res.drawable.ic_profile_crown_beveled
            Profile.ROUNDED -> Res.drawable.ic_profile_crown_rounded
            Profile.COLONIAL -> Res.drawable.ic_profile_crown_colonial
            Profile.CRAFTSMAN -> Res.drawable.ic_profile_crown_craftsman
            Profile.COVE -> Res.drawable.ic_profile_crown_cove
        }

private val Profile.onACasing: DrawableResource
    get() =
        when (this) {
            Profile.FLAT -> Res.drawable.ic_profile_casing_flat
            Profile.BEVELED -> Res.drawable.ic_profile_casing_beveled
            Profile.ROUNDED -> Res.drawable.ic_profile_casing_rounded
            Profile.COLONIAL -> Res.drawable.ic_profile_casing_colonial
            Profile.CRAFTSMAN -> Res.drawable.ic_profile_casing_craftsman
            Profile.COVE -> Res.drawable.ic_profile_casing_cove
        }
