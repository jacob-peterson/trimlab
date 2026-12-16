package io.github.jacobpeterson.trimlab.model.trim

import io.github.jacobpeterson.tapeline.Length

data class Baseboard(val height: Length, override val profile: Profile = Profile.FLAT) : TrimSpec {
    override val standards: List<Standard> get() = emptyList()
}
