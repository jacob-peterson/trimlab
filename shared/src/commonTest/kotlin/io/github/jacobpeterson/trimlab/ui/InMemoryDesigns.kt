package io.github.jacobpeterson.trimlab.ui

import io.github.jacobpeterson.trimlab.data.DesignStore
import io.github.jacobpeterson.trimlab.model.WallDesign

class InMemoryDesigns(
    var saved: WallDesign? = null,
) : DesignStore {
    val saves = mutableListOf<WallDesign>()

    override suspend fun latest(): WallDesign? = saved

    override suspend fun save(design: WallDesign) {
        saved = design
        saves += design
    }
}
