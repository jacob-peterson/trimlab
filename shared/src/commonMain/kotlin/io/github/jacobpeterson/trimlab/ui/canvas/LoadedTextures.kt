package io.github.jacobpeterson.trimlab.ui.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.jacobpeterson.trimlab.model.WallFinish
import io.github.jacobpeterson.trimlab.scene.Scene
import io.github.jacobpeterson.trimlab.scene.SceneElement
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal val LocalPictureDispatcher = staticCompositionLocalOf<CoroutineDispatcher> { Dispatchers.Default }

@Composable
internal fun rememberTexturesLoaded(
    elements: List<SceneElement>,
    detailed: Boolean,
): Boolean {
    val finishes = remember(elements) { elements.masonryFinishes() }
    val dispatcher = LocalPictureDispatcher.current
    var loaded by remember(finishes, detailed) { mutableStateOf(finishes.all { it.texture.isLoaded(detailed) }) }
    LaunchedEffect(finishes, detailed) {
        if (!loaded) {
            withContext(dispatcher) { finishes.forEach { it.texture.load(detailed) } }
            loaded = true
        }
    }
    return loaded
}

@Composable
internal fun rememberDrawableScene(scene: Scene): Scene? {
    val loaded = rememberTexturesLoaded(scene.elements, detailed = true)
    val latest = remember { LatestDrawable() }
    if (loaded) latest.scene = scene
    return latest.scene
}

internal fun Scene.loadTextures() = elements.masonryFinishes().forEach { it.texture.load(detailed = true) }

private class LatestDrawable {
    var scene: Scene? = null
}

private fun List<SceneElement>.masonryFinishes(): Set<WallFinish> =
    flatMapTo(mutableSetOf()) { element ->
        when (element) {
            is SceneElement.Masonry -> setOf(element.material)
            is SceneElement.Inside -> element.paint.masonryFinishes()
            is SceneElement.Around -> element.paint.masonryFinishes()
            else -> emptySet()
        }
    }
