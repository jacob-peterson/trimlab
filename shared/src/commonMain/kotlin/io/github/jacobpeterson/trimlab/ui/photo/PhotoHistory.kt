package io.github.jacobpeterson.trimlab.ui.photo

import io.github.jacobpeterson.trimlab.model.WallPhoto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal class PhotoHistory(
    initial: WallPhoto?,
) {
    private val _current = MutableStateFlow(initial)
    val current: StateFlow<WallPhoto?> = _current.asStateFlow()

    private var version = 0
    private val others = mutableMapOf<Int, WallPhoto?>()

    val versions: Set<Int> get() = others.keys + version

    fun add(
        version: Int,
        photo: WallPhoto,
    ) {
        others[version] = photo
    }

    fun moveTo(next: Int): Boolean {
        if (next == version) return false
        others[version] = _current.value
        version = next
        _current.value = others.remove(next)
        return true
    }

    fun keepOnly(reachable: Set<Int>) {
        others.keys.retainAll(reachable)
    }

    fun change(edit: (WallPhoto) -> WallPhoto) = _current.update { it?.let(edit) }

    fun startOver(photo: WallPhoto?) {
        version = 0
        others.clear()
        _current.value = photo
    }
}
