package io.github.jacobpeterson.trimlab.model.trim

sealed interface TrimSpec {
    val profile: Profile

    val standards: List<Standard> get() = emptyList()
}
