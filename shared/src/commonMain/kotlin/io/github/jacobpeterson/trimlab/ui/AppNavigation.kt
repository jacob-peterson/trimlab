package io.github.jacobpeterson.trimlab.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.jacobpeterson.trimlab.model.Measurement
import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.Dimension
import io.github.jacobpeterson.trimlab.ui.licences.LICENCES

internal enum class Screen {
    DESIGN,
    WALL_SIZE,
    CORNERS,
    FOREGROUND,
    CUT_LIST,
    DESIGNS,
    LICENCES,
}

@Stable
internal class AppNavigation(
    screen: MutableState<Screen>,
    typing: MutableState<Measurement?>,
) {
    var screen by screen
        private set
    var modal by mutableStateOf(screen.value)
        private set
    var typing by typing
    var placing by mutableStateOf<WallPhoto?>(null)
        private set
    var wallFocus by mutableStateOf<Dimension?>(null)
        private set

    fun show(next: Screen) {
        if (next != Screen.DESIGN) modal = next
        screen = next
    }

    fun close() = show(Screen.DESIGN)

    fun showWallSize(focus: Dimension? = null) {
        wallFocus = focus
        show(Screen.WALL_SIZE)
    }

    fun showCorners(photo: WallPhoto?) {
        placing = photo
        show(Screen.CORNERS)
    }
}

@Composable
internal fun rememberAppNavigation(): AppNavigation {
    val screen = rememberSaveable { mutableStateOf(Screen.DESIGN) }
    val typing = rememberSaveable { mutableStateOf<Measurement?>(null) }
    return remember { AppNavigation(screen, typing) }
}
