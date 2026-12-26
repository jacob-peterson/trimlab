package io.github.jacobpeterson.trimlab.ui.design

import io.github.jacobpeterson.trimlab.model.WallPhoto
import io.github.jacobpeterson.trimlab.scene.view.WallHole
import io.github.jacobpeterson.trimlab.ui.photo.PhotoPicking
import io.github.jacobpeterson.trimlab.ui.photo.Room

class DesignPhoto(
    val wall: WallPhoto? = null,
    val picking: PhotoPicking? = null,
    val open: Boolean = false,
    val onOpen: (Boolean) -> Unit = {},
    val onRoom: (Room) -> Unit = {},
    val onCorners: () -> Unit = {},
    val onForeground: () -> Unit = {},
    val onShare: (suspend (jpeg: ByteArray) -> Unit)? = null,
    val findOpenings: (suspend () -> List<WallHole>)? = null,
)
