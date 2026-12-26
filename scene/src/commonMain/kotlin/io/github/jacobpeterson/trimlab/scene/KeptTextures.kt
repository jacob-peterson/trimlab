package io.github.jacobpeterson.trimlab.scene

import io.github.jacobpeterson.trimlab.scene.SceneElement.Around
import io.github.jacobpeterson.trimlab.scene.SceneElement.Inside
import io.github.jacobpeterson.trimlab.scene.SceneElement.Texture

fun Scene.keepingTexturesOf(before: Scene): Scene {
    val known = (before.elements + before.overPhoto).textures().associateBy { it }
    if (known.isEmpty()) return this
    return copy(elements = elements.keeping(known), overPhoto = overPhoto.keeping(known))
}

private fun List<SceneElement>.textures(): List<Texture> =
    flatMap {
        when (it) {
            is Texture -> listOf(it)
            is Around -> it.paint.textures()
            is Inside -> it.paint.textures()
            else -> emptyList()
        }
    }

private fun List<SceneElement>.keeping(known: Map<Texture, Texture>): List<SceneElement> =
    map {
        when (it) {
            is Texture -> known[it] ?: it
            is Around -> it.copy(paint = it.paint.keeping(known))
            is Inside -> it.copy(paint = it.paint.keeping(known))
            else -> it
        }
    }
